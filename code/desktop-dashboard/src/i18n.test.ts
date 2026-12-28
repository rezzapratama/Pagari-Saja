import assert from "node:assert/strict";
import test from "node:test";
import { DICTIONARY, LANGUAGES, formatDateTime, loadLanguage, normalizeLanguage, resolveLanguage, saveLanguage, t } from "./i18n.ts";
import { isUntranslated, normalizeText, translateText } from "./dom-i18n.ts";
import { TOTAL_BLOCK_REASON } from "./exception-controls.ts";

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
  assert.equal(translateText("Kedaluwarsa dalam 09:59", "en"), "Expires in 09:59");
  assert.equal(translateText("Kedaluwarsa dalam 09:59", "ms-MY"), "Tamat dalam 09:59");
  assert.equal(translateText("Mode fokus", "en"), "Focus mode");
  assert.equal(translateText("Langkah 2: Pindai kode QR", "en"), "Step 2: Scan the QR code");
  assert.equal(translateText("Reset pabrik", "en"), "Factory reset");
  assert.equal(translateText("Pindai QR", "ms-MY"), "Imbas QR");
  assert.equal(translateText("Terhubung", "en"), "Connected");
  assert.equal(translateText("Kode QR pairing kedaluwarsa", "ms-MY"), "Kod QR pasangan tamat tempoh");
  assert.equal(translateText("Pagari Saja: Dasbor", "en"), "Pagari Saja: Dashboard");
  assert.equal(translateText("Preferensi", "en"), "Preferences");
  assert.equal(translateText("Buka preferensi", "ms-MY"), "Buka pilihan");
  assert.equal(translateText("Bahasa antarmuka", "en"), "Interface language");
  assert.equal(translateText("izin lokasi ditolak", "en"), "location permission denied");
  assert.equal(translateText("SOS aktif (2)", "en"), "SOS active (2)");
});

test("alasan blokir total tersedia di tiga bahasa", () => {
  assert.equal(TOTAL_BLOCK_REASON, "Aplikasi ini diblokir total dan tidak dapat dikecualikan.");
  assert.equal(translateText(TOTAL_BLOCK_REASON, "en"), "This app is fully blocked and cannot be excluded.");
  assert.equal(
    translateText(TOTAL_BLOCK_REASON, "ms-MY"),
    "App ini disekat sepenuhnya dan tidak boleh dikecualikan.",
  );
});

test("keterangan daftar blokir total tersedia di tiga bahasa", () => {
  const appsHint =
    "Aplikasi di daftar ini diblokir total dan tidak dapat diberi pengecualian sementara.";
  assert.equal(
    translateText(appsHint, "en"),
    "Apps in this list are fully blocked and cannot receive a temporary exception.",
  );
  assert.equal(
    translateText(appsHint, "ms-MY"),
    "App dalam senarai ini disekat sepenuhnya dan tidak boleh diberi pengecualian sementara.",
  );
  const requestsHint = "Permintaan untuk paket yang diblokir total tidak dapat disetujui.";
  assert.equal(
    translateText(requestsHint, "en"),
    "Requests for fully blocked packages cannot be approved.",
  );
  assert.equal(
    translateText(requestsHint, "ms-MY"),
    "Permintaan untuk pakej yang disekat sepenuhnya tidak boleh diluluskan.",
  );
});

test("teks dalam elemen translate=\"no\" tidak diterjemahkan", () => {
  const marked = { closest: (selector: string) => (selector === '[translate="no"]' ? {} : null) } as unknown as Element;
  const plain = { closest: () => null } as unknown as Element;
  assert.equal(isUntranslated(marked), true);
  assert.equal(isUntranslated(plain), false);
  assert.equal(isUntranslated(null), false);
});
