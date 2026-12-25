import assert from "node:assert/strict";
import { test } from "node:test";
import {
  TOTAL_BLOCK_REASON,
  canApproveExceptionRequest,
  canGrantException,
  isTotallyBlocked,
} from "./exception-controls.ts";

const blocked = ["com.block.one", "com.block.two", "com.block.three"];

test("tiga paket blokir total tidak punya kontrol izinkan yang dapat dipakai", () => {
  assert.equal(blocked.length, 3);
  for (const pkg of blocked) {
    assert.equal(isTotallyBlocked(pkg, blocked), true);
    assert.equal(canGrantException(pkg, blocked), false);
    assert.equal(
      canApproveExceptionRequest({ package: pkg, reason: "time_limit_exceeded" }, blocked),
      false,
    );
    assert.equal(
      canApproveExceptionRequest({ package: pkg, reason: "downtime" }, blocked),
      false,
    );
  }
});

test("permintaan batas waktu dan downtime untuk paket biasa tetap dapat disetujui", () => {
  for (const reason of ["time_limit_exceeded", "downtime"]) {
    assert.equal(canApproveExceptionRequest({ package: "com.game", reason }, blocked), true);
  }
  assert.equal(canGrantException("com.game", blocked), true);
  assert.equal(isTotallyBlocked("com.game", blocked), false);
});

test("daftar kosong tidak pernah memblokir pengecualian", () => {
  assert.equal(canGrantException("com.game", []), true);
  assert.equal(canApproveExceptionRequest({ package: "com.game", reason: "downtime" }, []), true);
});

test("alasan blokir total adalah teks sumber Indonesia", () => {
  assert.equal(TOTAL_BLOCK_REASON, "Aplikasi ini diblokir total dan tidak dapat dikecualikan.");
});
