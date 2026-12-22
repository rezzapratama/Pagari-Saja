export type LanguageCode = "id" | "en" | "ms-MY";

export const STORAGE_KEY = "pagari.language";

export const LANGUAGES: ReadonlyArray<{ code: LanguageCode; name: string }> = [
  { code: "id", name: "Indonesia" },
  { code: "en", name: "English" },
  { code: "ms-MY", name: "Bahasa Melayu" },
];

type Dictionary = Record<string, string>;

const id: Dictionary = {
  "help.group": "Bantuan",
  "help.language": "Bahasa",
  "help.languageHint": "Bahasa untuk bagian Bantuan dan laporan.",
  "help.reportTitle": "Laporkan masalah",
  "help.kind": "Jenis laporan",
  "help.kind.bug": "Bug",
  "help.kind.feature": "Saran fitur",
  "help.kind.data": "Data salah",
  "help.kind.other": "Lainnya",
  "help.impact": "Dampak",
  "help.impact.blocked": "Tidak bisa dipakai",
  "help.impact.annoying": "Mengganggu",
  "help.impact.minor": "Kecil",
  "help.observed": "Apa terjadi",
  "help.expected": "Apa diharapkan",
  "help.steps": "Langkah reproduksi (opsional)",
  "help.preview": "Pratinjau",
  "help.send": "Kirim",
  "help.copy": "Salin laporan",
  "help.download": "Unduh laporan",
  "help.warning": "Email dikirim dari akun email Anda sendiri. Periksa isi sebelum kirim.",
  "help.diagnostics": "Diagnostik",
  "help.about": "Tentang",
  "help.version": "Versi",
  "help.support": "Email dukungan",
  "help.donation": "Donasi",
  "help.donationHint": "Sukarela. Semua fitur tetap tersedia tanpa donasi.",
  "help.required": "Apa terjadi dan apa diharapkan wajib diisi.",
  "help.copied": "Laporan disalin.",
  "help.noMail": "Tidak ada app email. Salin atau unduh laporan.",
  "help.copyFailed": "Tidak bisa menyalin. Teks tetap tampil di layar.",
  "help.previewFailed": "Laporan gagal disusun.",
};

const en: Dictionary = {
  "help.group": "Help",
  "help.language": "Language",
  "help.languageHint": "Language of the Help section and reports.",
  "help.reportTitle": "Report a problem",
  "help.kind": "Report type",
  "help.kind.bug": "Bug",
  "help.kind.feature": "Feature request",
  "help.kind.data": "Wrong data",
  "help.kind.other": "Other",
  "help.impact": "Impact",
  "help.impact.blocked": "Cannot be used",
  "help.impact.annoying": "Annoying",
  "help.impact.minor": "Minor",
  "help.observed": "What happened",
  "help.expected": "What was expected",
  "help.steps": "Steps to reproduce (optional)",
  "help.preview": "Preview",
  "help.send": "Send",
  "help.copy": "Copy report",
  "help.download": "Download report",
  "help.warning": "The email is sent from your own email account. Check the content before sending.",
  "help.diagnostics": "Diagnostics",
  "help.about": "About",
  "help.version": "Version",
  "help.support": "Support email",
  "help.donation": "Donate",
  "help.donationHint": "Optional. All features stay available without a donation.",
  "help.required": "What happened and what was expected are required.",
  "help.copied": "Report copied.",
  "help.noMail": "No email app. Copy or download the report.",
  "help.copyFailed": "Could not copy. The text stays on screen.",
  "help.previewFailed": "Could not build the report.",
};

const ms: Dictionary = {
  "help.group": "Bantuan",
  "help.language": "Bahasa",
  "help.languageHint": "Bahasa untuk bahagian Bantuan dan laporan.",
  "help.reportTitle": "Laporkan masalah",
  "help.kind": "Jenis laporan",
  "help.kind.bug": "Pepijat",
  "help.kind.feature": "Cadangan ciri",
  "help.kind.data": "Data salah",
  "help.kind.other": "Lain-lain",
  "help.impact": "Kesan",
  "help.impact.blocked": "Tidak boleh digunakan",
  "help.impact.annoying": "Mengganggu",
  "help.impact.minor": "Kecil",
  "help.observed": "Apa yang berlaku",
  "help.expected": "Apa yang dijangka",
  "help.steps": "Langkah menghasilkan semula (pilihan)",
  "help.preview": "Pratonton",
  "help.send": "Hantar",
  "help.copy": "Salin laporan",
  "help.download": "Muat turun laporan",
  "help.warning": "E-mel dihantar dari akaun e-mel anda sendiri. Periksa kandungan sebelum hantar.",
  "help.diagnostics": "Diagnostik",
  "help.about": "Tentang",
  "help.version": "Versi",
  "help.support": "E-mel sokongan",
  "help.donation": "Derma",
  "help.donationHint": "Sukarela. Semua ciri kekal tersedia tanpa derma.",
  "help.required": "Apa yang berlaku dan apa yang dijangka wajib diisi.",
  "help.copied": "Laporan disalin.",
  "help.noMail": "Tiada app e-mel. Salin atau muat turun laporan.",
  "help.copyFailed": "Tidak dapat menyalin. Teks kekal pada skrin.",
  "help.previewFailed": "Laporan gagal disusun.",
};

export const DICTIONARY: Record<LanguageCode, Dictionary> = { id, en, "ms-MY": ms };

/** Bahasa lain dipetakan ke yang didukung. Tidak dikenal berarti tidak ada. */
export function normalizeLanguage(tag?: string | null): LanguageCode | null {
  const value = tag?.trim().toLowerCase().replace(/_/g, "-");
  if (!value) return null;
  if (value === "id" || value.startsWith("id-") || value === "in" || value.startsWith("in-")) return "id";
  if (value === "en" || value.startsWith("en-")) return "en";
  if (value === "ms" || value.startsWith("ms-")) return "ms-MY";
  return null;
}

/** Pilihan tersimpan menang, lalu bahasa sistem, lalu Indonesia. */
export function resolveLanguage(stored?: string | null, system?: string | null): LanguageCode {
  return normalizeLanguage(stored) ?? normalizeLanguage(system) ?? "id";
}

/** Baca pilihan dari penyimpanan. */
export function loadLanguage(storage: Pick<Storage, "getItem">, system?: string | null): LanguageCode {
  return resolveLanguage(storage.getItem(STORAGE_KEY), system);
}

/** Simpan pilihan. */
export function saveLanguage(storage: Pick<Storage, "setItem">, language: LanguageCode): void {
  storage.setItem(STORAGE_KEY, language);
}

/** Format jam mengikuti bahasa aktif. */
export function formatTime(value: number | Date, language: LanguageCode): string {
  return new Intl.DateTimeFormat(language, { timeStyle: "medium" }).format(value);
}

/** Format tanggal dan waktu mengikuti bahasa aktif. */
export function formatDateTime(value: number | string | Date, language: LanguageCode): string {
  const date = typeof value === "string" ? new Date(value) : value;
  return new Intl.DateTimeFormat(language, { dateStyle: "medium", timeStyle: "short" }).format(date);
}

/** Teks untuk kunci. Kunci hilang jatuh ke Indonesia, lalu ke kunci itu sendiri. */
export function t(key: string, language: LanguageCode): string {
  return DICTIONARY[language][key] ?? DICTIONARY.id[key] ?? key;
}
