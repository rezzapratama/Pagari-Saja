import assert from "node:assert/strict";
import { test } from "node:test";
import { formatCountdown, manualInvite, pairingQrText, pairingRefreshDue, parseInviteUri, policyConflictVersion, policyVersionOf } from "./pairing.ts";

test("pairingQrText returns the Rust-composed URI unchanged", () => {
  const uri = "pagari://pair/1?host=192.168.1.20&port=47653&code=042317&purpose=child";
  assert.equal(pairingQrText({ qr_uri: uri }), uri);
});

test("parseInviteUri reads a parent invite", () => {
  assert.deepEqual(
    parseInviteUri("pagari://pair/1?host=192.168.1.20&port=47653&code=042317&purpose=parent"),
    { ok: true, fields: { host: "192.168.1.20", port: 47653, code: "042317" } },
  );
});

test("parseInviteUri refuses a child QR and a broken URI", () => {
  assert.deepEqual(
    parseInviteUri("pagari://pair/1?host=192.168.1.20&port=47653&code=042317&purpose=child"),
    { ok: false, error: "QR ini bukan undangan perangkat orang tua." },
  );
  assert.equal(parseInviteUri("bukan uri").ok, false);
  assert.equal(parseInviteUri("pagari://lain/1?host=a&port=1&code=000000&purpose=parent").ok, false);
});

test("manualInvite checks host, port and code", () => {
  assert.deepEqual(manualInvite(" 10.0.0.2 ", "48219", " 000000 "), {
    ok: true,
    fields: { host: "10.0.0.2", port: 48219, code: "000000" },
  });
  assert.equal(manualInvite("", "48219", "000000").ok, false);
  assert.equal(manualInvite("10.0.0.2", "0", "000000").ok, false);
  assert.equal(manualInvite("10.0.0.2", "70000", "000000").ok, false);
  assert.equal(manualInvite("10.0.0.2", "48219", "12345").ok, false);
  assert.equal(manualInvite("10.0.0.2", "48219", "abcdef").ok, false);
});

test("formatCountdown shows minutes, seconds and expiry", () => {
  assert.deepEqual(formatCountdown(600), { text: "Kedaluwarsa dalam 10:00", expired: false });
  assert.deepEqual(formatCountdown(61), { text: "Kedaluwarsa dalam 01:01", expired: false });
  assert.deepEqual(formatCountdown(0), { text: "Kode kedaluwarsa. Tekan Kode baru.", expired: true });
  assert.deepEqual(formatCountdown(-5), { text: "Kode kedaluwarsa. Tekan Kode baru.", expired: true });
});

test("pairingRefreshDue only while the panel is open and the dashboard is shown", () => {
  assert.equal(pairingRefreshDue(true, true), true);
  assert.equal(pairingRefreshDue(true, false), false);
  assert.equal(pairingRefreshDue(false, true), false);
});

test("policyVersionOf reads a safe version or null", () => {
  assert.equal(policyVersionOf('{"policy_version":3}'), 3);
  assert.equal(policyVersionOf('{"policy_version":-1}'), null);
  assert.equal(policyVersionOf('{"policy_version":1.5}'), null);
  assert.equal(policyVersionOf("{}"), null);
  assert.equal(policyVersionOf("bukan json"), null);
});

test("policyConflictVersion reports the latest version only on a mismatch", () => {
  assert.equal(policyConflictVersion('{"policy_version":2}', 5), 5);
  assert.equal(policyConflictVersion('{"policy_version":5}', 5), null);
  assert.equal(policyConflictVersion("{}", 5), null);
});
