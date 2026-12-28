import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const css = readFileSync(new URL("./styles.css", import.meta.url), "utf8");
const TOKEN_NAME = "--color-control-border:";
// Jumlah definisi: :root terang dan satu blok token tema gelap. Dua blok gelap lain tidak mendefinisikan token.
const EXPECTED_DEFINITIONS = 2;

function countOccurrences(text: string, needle: string): number {
  return text.split(needle).length - 1;
}

test("token --color-control-border didefinisikan di :root dan blok token tema gelap", () => {
  assert.equal(countOccurrences(css, TOKEN_NAME), EXPECTED_DEFINITIONS);
});

test("input, select, textarea memakai token untuk garis tepi", () => {
  assert.ok(
    css.includes("input,\nselect,\ntextarea {\n  box-sizing: border-box;\n  border: 1px solid var(--color-control-border);"),
  );
});

test("button memakai token untuk garis tepi", () => {
  assert.ok(css.includes("\nbutton {\n  border: 1px solid var(--color-control-border);"));
});

test("aturan :focus-visible dan button:disabled tetap ada", () => {
  assert.ok(css.includes(":focus-visible {"));
  assert.ok(css.includes("button:disabled {"));
});
