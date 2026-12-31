package tsnetshim

import (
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
