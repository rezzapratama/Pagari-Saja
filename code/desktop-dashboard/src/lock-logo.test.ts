import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const html = readFileSync(new URL("../index.html", import.meta.url), "utf8");
const css = readFileSync(new URL("./styles.css", import.meta.url), "utf8");

const LOCK_LOGO_SIZE = "72";
const HEADER_LOGO_SIZE = "32";

test("logo layar kunci di dalam .lock-card memakai ukuran 72", () => {
  const lockCard = html.indexOf('class="lock-card"');
  assert.ok(lockCard >= 0, "kartu layar kunci tidak ditemukan");
  const logo = html.indexOf('class="brand-mark"', lockCard);
  const tag = html.slice(logo, html.indexOf("/>", logo));
  assert.ok(tag.includes(`width="${LOCK_LOGO_SIZE}"`), tag);
  assert.ok(tag.includes(`height="${LOCK_LOGO_SIZE}"`), tag);
});

test("aturan ukuran 72 dibatasi ke .lock-card, sehingga logo header tetap 32", () => {
  assert.ok(css.includes(`.lock-card .brand-mark {\n  width: ${LOCK_LOGO_SIZE}px;\n  height: ${LOCK_LOGO_SIZE}px;`));
  assert.ok(html.includes(`width="${HEADER_LOGO_SIZE}" height="${HEADER_LOGO_SIZE}"`));
});

test("hero-art tidak ikut berubah", () => {
  assert.equal(html.split('class="hero-art"').length - 1, 1);
});
