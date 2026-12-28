import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

// Uji sumber untuk FR-020 sampai FR-026 (perbaikan audit 035).
const css = readFileSync(new URL("./styles.css", import.meta.url), "utf8");
const html = readFileSync(new URL("../index.html", import.meta.url), "utf8");

test("FR-022/FR-023: kolom alamat dan kunci memakai label di atas dengan jarak 12 px", () => {
  assert.ok(html.includes('<div class="remote-fields">'));
  assert.ok(html.includes('<label for="remote-key">Kunci auth</label>'));
  assert.ok(html.includes('<label for="remote-host">Path jarak jauh (opsional)</label>'));
  assert.ok(css.includes(".remote-fields {\n  display: grid;\n  gap: 0.75rem;"));
});

test("preview.html memuat markup yang sama dengan index.html untuk perubahan 035", () => {
  const preview = readFileSync(new URL("../preview.html", import.meta.url), "utf8");
  assert.ok(preview.includes('<div class="remote-fields">'));
  assert.ok(preview.includes('<button value="confirm" class="danger">Lepas pasangan</button>'));
});

test("FR-024: tombol konfirmasi dialog Lepas pasangan memakai kelas danger", () => {
  assert.ok(html.includes('<button value="confirm" class="danger">Lepas pasangan</button>'));
  assert.ok(html.includes('<button value="cancel">Batal</button>'));
});

test("FR-024: isian tombol bahaya tema gelap naik ke #c9414b", () => {
  assert.ok(css.includes("button.danger {\n    background: #c9414b;\n    border-color: #c9414b;"));
});

test("FR-021: garis kartu status tema gelap memakai token kontrol", () => {
  assert.ok(
    css.includes(".status-card,\n  .status-card:hover,\n  .status-card:active {\n    border-color: var(--color-control-border);"),
  );
});

test("FR-020: ringkasan Lanjutan memakai garis kontrol yang sama", () => {
  assert.ok(css.includes(".advanced > summary {\n  align-items: center;\n  border: 1px solid var(--color-control-border);"));
});

test("FR-029: textarea memakai tinggi dasar 4.5rem", () => {
  assert.ok(css.includes("textarea {\n  font-family: inherit;\n  min-height: 4.5rem;"));
});

test("FR-030: wadah formulir mengatur jarak, bukan margin per kontrol", () => {
  assert.ok(css.includes("p:has(> :is(input, select, button, .field)) {"));
  assert.ok(css.includes(".form-row {\n  align-items: flex-end;\n  display: flex;\n  flex-wrap: wrap;\n  gap: 0.75rem 0.5rem;"));
  assert.equal(css.includes("margin-left: 0.25rem;"), false);
});

test("FR-031: formulir katalog aplikasi kustom memakai label terlihat", () => {
  assert.ok(html.includes('<label class="field"><span>ID</span><input id="custom-app-id"'));
  assert.ok(html.includes('<label class="field"><span>Domain</span><input id="custom-app-domains"'));
});

test("FR-032: isi JSON lanjutan diberi margin dan ringkasan punya padding", () => {
  assert.ok(css.includes("details.advanced[open] > label.field {\n  margin: 0.75rem 1rem 1rem;"));
  assert.ok(css.includes(".advanced > summary {\n  align-items: center;\n  border: 1px solid var(--color-control-border);\n  box-sizing: border-box;\n  display: flex;\n  gap: 0.5rem;\n  list-style: none;\n  min-height: 0;\n  height: auto;\n  padding: 0.75rem 1rem;"));
});

test("FR-025: baris daftar fitur punya garis pemisah antarbaris", () => {
  assert.ok(css.includes("#capabilities-list li + li {\n  border-top: 1px solid var(--color-border-soft);"));
});

test("FR-025: daftar fitur tidak lagi dibatasi 40rem", () => {
  const rule = css.slice(css.indexOf("ul:has(> li > button) {"), css.indexOf("li:has(> button) {"));
  assert.equal(rule.includes("max-width"), false);
});

test("FR-026: tiga menu lipat Koneksi memakai ketebalan 600 dan jarak 0.5rem", () => {
  assert.ok(css.includes("#group-connection > details > summary {\n  font-weight: 600;\n  padding-block: 0.5rem;"));
  assert.ok(css.includes("#group-connection > details {\n  margin: 0;"));
});

test("tinjauan CodeRabbit 9606528: setiap opsi nama perangkat lewat helper deviceOption (translate=no)", () => {
  const main = readFileSync(new URL("./main.ts", import.meta.url), "utf8");
  assert.ok(main.includes("function deviceOption(name: string, token: string): HTMLOptionElement {\n  const option = new Option(name, token);\n  option.setAttribute(\"translate\", \"no\");"));
  assert.equal(main.includes("new Option(d.device_name") || main.includes("new Option(device.device_name"), false);
});

test("tinjauan CodeRabbit 9606528: quickstart tidak mengulang cd dan memindai data contoh di build rilis", () => {
  const quickstart = readFileSync(new URL("../../../specs/035-dashboard-wizard-polish/quickstart.md", import.meta.url), "utf8");
  assert.equal(quickstart.includes("\ncd code/desktop-dashboard\n"), false);
  assert.ok(quickstart.includes("preview-device-1"));
  assert.ok(quickstart.includes("Ponsel Ani"));
});
