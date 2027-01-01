package tsnetshim

import (
	"go/ast"
	"go/parser"
	"go/token"
	"os"
	"testing"

	"tailscale.com/envknob"
)

// Client logs must not leave the device (Prinsip II). logpolicy reads this
// switch when it builds the log upload transport, so it has to be set before
// srv.Up. Under go test logpolicy is already a no-op (testenv.InTest), so the
// test checks the switch that tailscale reads, not whether bytes are sent.
func TestDisableClientLogUploadSetsSwitch(t *testing.T) {
	t.Setenv("TS_NO_LOGS_NO_SUPPORT", "")
	os.Unsetenv("TS_NO_LOGS_NO_SUPPORT")

	if err := disableClientLogUpload(); err != nil {
		t.Fatalf("disableClientLogUpload: %v", err)
	}
	if got := os.Getenv("TS_NO_LOGS_NO_SUPPORT"); got != "true" {
		t.Fatalf("TS_NO_LOGS_NO_SUPPORT = %q, want \"true\"", got)
	}
	if !envknob.NoLogsNoSupport() {
		t.Fatal("envknob.NoLogsNoSupport() = false; logpolicy would still upload")
	}
}

// Start must switch the upload off before srv.Up. Starting a real node needs
// the network, so this checks the order of the calls in Start's own body.
func TestStartDisablesLogUploadBeforeUp(t *testing.T) {
	fset := token.NewFileSet()
	file, err := parser.ParseFile(fset, "tsnetshim.go", nil, 0)
	if err != nil {
		t.Fatalf("parse tsnetshim.go: %v", err)
	}
	var body *ast.BlockStmt
	for _, decl := range file.Decls {
		if fn, ok := decl.(*ast.FuncDecl); ok && fn.Name.Name == "Start" {
			body = fn.Body
		}
	}
	if body == nil {
		t.Fatal("func Start not found")
	}
	disableAt, upAt := -1, -1
	// anyUpAt is the first statement that calls srv.Up at any depth, including
	// go and defer. An asynchronous Up that runs before setup would also break
	// the switch, so every Up must come after the disable call.
	anyUpAt := -1
	for i, stmt := range body.List {
		ast.Inspect(stmt, func(n ast.Node) bool {
			if call, ok := n.(*ast.CallExpr); ok {
				if sel, ok := call.Fun.(*ast.SelectorExpr); ok {
					if sel.Sel.Name == "Up" && anyUpAt < 0 {
						anyUpAt = i
					}
				}
			}
			return true
		})
	}
	for i, stmt := range body.List {
		// Only synchronous setup counts: defer, go, and function literals run
		// at another time, at any depth, so the walk does not enter them.
		ast.Inspect(stmt, func(n ast.Node) bool {
			switch n.(type) {
			case *ast.FuncLit, *ast.DeferStmt, *ast.GoStmt:
				return false
			}
			call, ok := n.(*ast.CallExpr)
			if !ok {
				return true
			}
			switch fun := call.Fun.(type) {
			case *ast.Ident:
				if fun.Name == "disableClientLogUpload" && disableAt < 0 {
					disableAt = i
				}
			case *ast.SelectorExpr:
				if x, ok := fun.X.(*ast.Ident); ok && x.Name == "srv" && fun.Sel.Name == "Up" && upAt < 0 {
					upAt = i
				}
			}
			return true
		})
	}
	if disableAt < 0 {
		t.Fatal("Start does not call disableClientLogUpload")
	}
	if upAt < 0 {
		t.Fatal("Start does not call srv.Up")
	}
	if disableAt >= upAt {
		t.Fatalf("disableClientLogUpload at statement %d runs after srv.Up at %d", disableAt, upAt)
	}
	if anyUpAt >= 0 && disableAt > anyUpAt {
		t.Fatalf("an srv.Up call (possibly asynchronous) at statement %d runs before disableClientLogUpload at %d", anyUpAt, disableAt)
	}
}
