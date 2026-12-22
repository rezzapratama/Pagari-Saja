import assert from "node:assert/strict";
import { test } from "node:test";
import { alertLine, healthLine, sortRows, type PermissionHealth } from "./permission-health.ts";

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
  assert.match(line, /batas aplikasi ✗/);
  assert.match(line, /lokasi –/);
  assert.match(line, /aksesibilitas ✓/);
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
