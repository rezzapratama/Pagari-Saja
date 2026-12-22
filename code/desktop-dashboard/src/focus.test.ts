import assert from "node:assert/strict";
import { test } from "node:test";
import { parsePackages, remainingLabel, validMinutes } from "./focus.ts";

test("packages are split on commas, spaces and semicolons, without duplicates", () => {
  assert.deepEqual(parsePackages(" com.a, com.b;com.a  com.c "), ["com.a", "com.b", "com.c"]);
  assert.deepEqual(parsePackages(""), []);
});

test("only whole durations from 5 to 120 minutes are valid", () => {
  assert.equal(validMinutes(5), true);
  assert.equal(validMinutes(120), true);
  assert.equal(validMinutes(4), false);
  assert.equal(validMinutes(121), false);
  assert.equal(validMinutes(10.5), false);
});

test("remaining time is m:ss and never negative", () => {
  assert.equal(remainingLabel(0), "0:00");
  assert.equal(remainingLabel(-5000), "0:00");
  assert.equal(remainingLabel(65_000), "1:05");
  assert.equal(remainingLabel(25 * 60_000), "25:00");
});
