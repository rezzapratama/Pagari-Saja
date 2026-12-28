import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const css = readFileSync(new URL("./styles.css", import.meta.url), "utf8");

// Ambil isi aturan `.group { ... }` yang muncul pertama kali, tanpa selector turunan.
function groupBody(): string {
  const start = css.indexOf("\n.group {");
  assert.ok(start >= 0, "aturan .group tidak ditemukan");
  return css.slice(start, css.indexOf("}", start));
}

test(".group memakai radius 12 px dari token --radius-md", () => {
  assert.ok(css.includes("--radius-md: 12px;"));
  assert.ok(groupBody().includes("border-radius: var(--radius-md);"));
});

test(".group memakai token garis tepi kontrol agar sejajar dengan kolom isian", () => {
  assert.ok(groupBody().includes("border: 1px solid var(--color-control-border);"));
});

test("input, select, dan button berbagi tinggi minimum yang sama", () => {
  const start = css.indexOf("input,\nselect,\nbutton {");
  assert.ok(start >= 0, "aturan input, select, button tidak ditemukan");
  assert.ok(css.slice(start, css.indexOf("}", start)).includes("min-height: 44px;"));
});
