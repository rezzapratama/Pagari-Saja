import assert from "node:assert/strict";
import { test } from "node:test";
import { refreshPlan } from "./refresh-plan.ts";

test("status badges keep refreshing while a field in main is focused", () => {
  assert.deepEqual(refreshPlan(false, true), { badges: true, lists: false });
});

test("status badges keep refreshing while a dialog is open", () => {
  assert.deepEqual(refreshPlan(true, false), { badges: true, lists: false });
});

test("everything refreshes when nothing is being edited", () => {
  assert.deepEqual(refreshPlan(false, false), { badges: true, lists: true });
});
