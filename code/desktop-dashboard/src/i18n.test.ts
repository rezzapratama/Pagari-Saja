import assert from "node:assert/strict";
import test from "node:test";
import { DICTIONARY, LANGUAGES, formatDateTime, loadLanguage, normalizeLanguage, resolveLanguage, saveLanguage, t } from "./i18n.ts";
import { normalizeText, translateText } from "./dom-i18n.ts";

test("bahasa lain dipetakan ke tag yang didukung", () => {
  assert.equal(normalizeLanguage("en-US"), "en");
  assert.equal(normalizeLanguage("in-ID"), "id");
  assert.equal(normalizeLanguage("ms_SG"), "ms-MY");
  assert.equal(normalizeLanguage("ja-JP"), null);
  assert.equal(normalizeLanguage(""), null);
});

test("pilihan tersimpan menang atas bahasa sistem", () => {
  assert.equal(resolveLanguage("ms-MY", "en-US"), "ms-MY");
});

test("bahasa sistem hanya dipakai tanpa pilihan", () => {
  assert.equal(resolveLanguage(null, "en-US"), "en");
  assert.equal(resolveLanguage("xx", "en-US"), "en");
  assert.equal(resolveLanguage(null, "ja-JP"), "id");
});

test("semua bahasa punya kunci yang sama", () => {
  const base = Object.keys(DICTIONARY.id).sort();
  for (const { code } of LANGUAGES) {
    assert.deepEqual(Object.keys(DICTIONARY[code]).sort(), base, code);
  }
});

test("kunci hilang jatuh ke Indonesia", () => {
  assert.equal(t("help.group", "en"), "Help");
  assert.equal(t("tidak.ada", "en"), "tidak.ada");
});

test("pilihan bahasa disimpan dan dibaca kembali", () => {
  const map = new Map<string, string>();
  const storage = {
    getItem: (key: string) => map.get(key) ?? null,
    setItem: (key: string, value: string) => void map.set(key, value),
  };
  assert.equal(loadLanguage(storage, "en-US"), "en");
  saveLanguage(storage, "ms-MY");
  assert.equal(map.get("pagari.language"), "ms-MY");
  assert.equal(loadLanguage(storage, "en-US"), "ms-MY");
});

test("format tanggal mengikuti bahasa aktif", () => {
  const stamp = Date.UTC(2026, 11, 22, 7, 5);
  assert.notEqual(formatDateTime(stamp, "id"), formatDateTime(stamp, "en"));
  assert.ok(formatDateTime(stamp, "ms-MY").length > 0);
});

test("teks dashboard diterjemahkan dengan fallback Indonesia", () => {
  assert.equal(normalizeText("  Perangkat\n & koneksi "), "Perangkat & koneksi");
  assert.equal(translateText("Perangkat", "en"), "Devices");
  assert.equal(translateText("Perangkat", "ms-MY"), "Peranti");
  assert.equal(translateText("Teks tanpa terjemahan", "en"), null);
  assert.equal(translateText("Perangkat", "id"), null);
  assert.equal(translateText("12 mnt", "en"), "12 min");
  assert.equal(translateText("12 mnt", "ms-MY"), "12 minit");
  assert.equal(translateText("Hapus nomor 6281?", "en"), "Delete number 6281?");
  assert.equal(translateText("(3 pengecualian)", "en"), "(3 exceptions)");
});
