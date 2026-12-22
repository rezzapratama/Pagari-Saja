/** Nilai kecil untuk form Focus Mode. Dipisah agar dapat diuji tanpa DOM. */

/** Pisahkan daftar paket dengan koma, spasi, atau titik koma; buang duplikat. */
export function parsePackages(text: string): string[] {
  const seen = new Set<string>();
  for (const raw of text.split(/[\s,;]+/)) {
    const pkg = raw.trim();
    if (pkg) seen.add(pkg);
  }
  return [...seen];
}

/** Durasi yang diterima inti: 5 sampai 120 menit bulat. */
export function validMinutes(minutes: number): boolean {
  return Number.isInteger(minutes) && minutes >= 5 && minutes <= 120;
}

/** Sisa waktu sebagai m:ss, tidak pernah negatif. */
export function remainingLabel(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000));
  const minutes = Math.floor(total / 60);
  const seconds = total % 60;
  return `${minutes}:${String(seconds).padStart(2, "0")}`;
}
