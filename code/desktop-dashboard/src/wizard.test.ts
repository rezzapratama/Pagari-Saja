import assert from "node:assert/strict";
import test from "node:test";
import { clampStep, stepState } from "./wizard.ts";

test("indeks langkah dijepit ke rentang", () => {
  assert.equal(clampStep(-2, 4), 0);
  assert.equal(clampStep(1, 4), 1);
  assert.equal(clampStep(9, 4), 3);
  assert.equal(clampStep(2, 0), 0);
});

test("status langkah mengikuti posisi", () => {
  assert.equal(stepState(0, 0), "active");
  assert.equal(stepState(1, 0), "todo");
  assert.equal(stepState(0, 1), "done");
  assert.equal(stepState(2, 3), "done");
  assert.equal(stepState(3, 2), "todo");
});
