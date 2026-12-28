import assert from "node:assert/strict";
import { test } from "node:test";
import { ageLabel, alertLine, healthLine, sortRows, type PermissionAlert, type PermissionHealth, type PermissionState } from "./permission-health.ts";

function health(overall: PermissionHealth["overall"]): PermissionHealth {
  return {
    schema_version: 1,
    child_id: "child-1",
    overall,
    app_version: "1.0",
    generated_at_ms: 1,
    states: [
      { capability_id: "accessibility", status: "active", checked_at_ms: 1 },
      { capability_id: "app_limit", status: "inactive", checked_at_ms: 1 },
      { capability_id: "usage_access", status: "active", checked_at_ms: 1 },
      { capability_id: "notification_access", status: "active", checked_at_ms: 1 },
      { capability_id: "location", status: "unsupported", checked_at_ms: 1 },
      { capability_id: "social_detection", status: "inactive", checked_at_ms: 1 },
      { capability_id: "website_restriction", status: "active", checked_at_ms: 1 },
      { capability_id: "battery_optimization", status: "active", checked_at_ms: 1 },
    ],
  };
}

test("sortRows puts problems first and keeps every row", () => {
  const rows = sortRows(health("partial").states);
  assert.equal(rows.length, 8);
  assert.deepEqual(
    rows.slice(0, 2).map((r) => r.status),
    ["inactive", "inactive"],
  );
  assert.equal(rows.at(-1)?.status, "active");
});

test("healthLine lists every capability and marks problems", () => {
  const line = healthLine(health("partial"));
  assert.match(line, /izin \(partial\)/);
  assert.doesNotMatch(line, /[\u26a0\u2b1b\u2705\u2713\u2717]/);
  assert.match(line, /batas aplikasi: nonaktif/);
  assert.match(line, /lokasi: tidak didukung/);
  assert.match(line, /aksesibilitas: aktif/);
});

test("alertLine names revoked capabilities and stays empty otherwise", () => {
  assert.equal(alertLine(null), "");
  const line = alertLine({
    child_id: "child-1",
    changes: [{ capability_id: "accessibility", from: "active", to: "inactive" }],
    window_start_ms: 1,
    dedupe_key: "sha256:x",
  });
  assert.match(line, /aksesibilitas/);
});

test("ageLabel is empty for fresh data and names older data", () => {
  const now = 1_800_000_000_000;
  assert.equal(ageLabel(now - 5_000, now), "");
  assert.equal(ageLabel(now - 30_000, now), "30 detik lalu");
  assert.equal(ageLabel(now - 5 * 60_000, now), "5 menit lalu");
  assert.equal(ageLabel(now - 3 * 3_600_000, now), "3 jam lalu");
  assert.equal(ageLabel(now - 2 * 86_400_000, now), "2 hari lalu");
  assert.equal(ageLabel(Number.NaN, now), "");
});

test("healthLine adds the age label for old data", () => {
  const old = { ...health("partial"), generated_at_ms: Date.now() - 120_000 };
  assert.match(healthLine(old), /menit lalu/);
});

test("malformed payloads render nothing instead of throwing", () => {
  assert.equal(healthLine(null), "");
  assert.equal(healthLine({} as unknown as PermissionHealth), "");
  assert.equal(alertLine({ changes: null } as unknown as PermissionAlert), "");
  assert.deepEqual(sortRows(null as unknown as PermissionState[]), []);
});
