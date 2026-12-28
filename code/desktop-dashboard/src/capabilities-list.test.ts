import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const main = readFileSync(new URL("./main.ts", import.meta.url), "utf8");
const css = readFileSync(new URL("./styles.css", import.meta.url), "utf8");

// Ambil isi fungsi refreshCapabilities, dari deklarasinya sampai penutupnya berikutnya.
function refreshCapabilitiesBody(): string {
  const start = main.indexOf("async function refreshCapabilities()");
  assert.ok(start >= 0, "refreshCapabilities tidak ditemukan");
  return main.slice(start, main.indexOf("\n}\n", start));
}

test("setiap baris fitur memisahkan nama, status, dan tombol", () => {
  const body = refreshCapabilitiesBody();
  assert.ok(body.includes('name.className = "cap-name"'), "kelas nama hilang");
  assert.ok(body.includes('status.className = "cap-status"'), "kelas status hilang");
  assert.ok(body.includes("li.append(name, status, button)"), "nama, status, dan tombol harus ditambahkan ke baris");
});

test("teks tombol dan logika aktif tidak berubah", () => {
  const body = refreshCapabilitiesBody();
  assert.ok(body.includes('button.textContent = on ? "Matikan" : "Nyalakan…";'));
  assert.ok(body.includes('invoke("set_capability", { name: c.id, enabled: !on })'));
});

test("CSS menyusun baris fitur dalam tiga kolom", () => {
  assert.ok(css.includes("#capabilities-list li {"), "aturan kolom daftar fitur hilang");
  assert.ok(css.includes("grid-template-columns: minmax(0, 1fr) 4.5rem auto;"));
});
