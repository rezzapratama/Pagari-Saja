package tsnetshim

import (
	"crypto/sha256"
	"encoding/hex"
	"testing"
)

func TestPinMatchesDER(t *testing.T) {
	der := []byte("self-signed-dashboard-cert")
	sum := sha256.Sum256(der)
	pin := hex.EncodeToString(sum[:])
	if !pinMatchesDER(der, pin) {
		t.Fatal("matching pin was rejected")
	}
	if pinMatchesDER(der, "0000000000000000000000000000000000000000000000000000000000000000") {
		t.Fatal("wrong pin was accepted")
	}
	if pinMatchesDER([]byte("other"), pin) {
		t.Fatal("pin for another certificate was accepted")
	}
}
