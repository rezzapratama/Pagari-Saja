import { test } from "node:test";
import assert from "node:assert/strict";
import { remoteFailureMessage } from "./remote-reason.ts";

test("alasan dari telepon dijelaskan dalam bahasa orang tua", () => {
  assert.match(remoteFailureMessage("notifications_off"), /notifikasi/i);
  assert.match(remoteFailureMessage("camera_permission_denied"), /izin kamera/i);
  assert.match(remoteFailureMessage("no_pending_request"), /permintaan/i);
});

test("telepon lama tanpa alasan tetap mendapat pesan umum", () => {
  assert.equal(remoteFailureMessage(null), "Perangkat menolak atau gagal menangkap.");
  assert.equal(remoteFailureMessage(undefined), "Perangkat menolak atau gagal menangkap.");
});

test("alasan yang tidak dikenal tidak membuat tampilan rusak", () => {
  assert.equal(remoteFailureMessage("alasan_baru"), "Perangkat menolak atau gagal menangkap.");
});
