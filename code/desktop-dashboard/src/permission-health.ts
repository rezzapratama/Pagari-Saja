/** Status kesehatan izin dari agen anak, bentuk snake_case sesuai kontrak. */
export type PermissionStatus = "active" | "inactive" | "unsupported";

export interface PermissionState {
  capability_id: string;
  status: PermissionStatus;
  checked_at_ms: number;
  detail?: string | null;
}

export interface PermissionHealth {
  schema_version: number;
  child_id: string;
  overall: "complete" | "partial" | "none";
  states: PermissionState[];
  app_version: string;
  generated_at_ms: number;
}

export interface PermissionAlert {
  child_id: string;
  changes: { capability_id: string; from: PermissionStatus; to: PermissionStatus }[];
  window_start_ms: number;
  dedupe_key: string;
}

const LABELS: Record<string, string> = {
  accessibility: "aksesibilitas",
  app_limit: "batas aplikasi",
  usage_access: "data pemakaian",
  notification_access: "notifikasi",
  location: "lokasi",
  social_detection: "deteksi sosial",
  website_restriction: "pembatasan situs",
  battery_optimization: "optimasi baterai",
};

function label(id: string): string {
  return LABELS[id] ?? id;
}

function mark(status: PermissionStatus): string {
  return status === "active" ? "✓" : status === "unsupported" ? "–" : "✗";
}

/** Baris bermasalah lebih dulu, lalu tidak didukung, lalu aktif. */
export function sortRows(states: PermissionState[]): PermissionState[] {
  const rows = Array.isArray(states)
    ? states.filter((s) => s && typeof s.capability_id === "string" && typeof s.status === "string")
    : [];
  const weight = (s: PermissionState) =>
    s.status === "inactive" ? 0 : s.status === "unsupported" ? 1 : 2;
  return [...rows].sort(
    (a, b) => weight(a) - weight(b) || label(a.capability_id).localeCompare(label(b.capability_id)),
  );
}

/** Umur data dalam kata, atau kosong bila data baru atau tidak valid. */
export function ageLabel(generatedAtMs: number, nowMs: number = Date.now()): string {
  if (!Number.isFinite(generatedAtMs)) return "";
  const ageMs = Math.max(0, nowMs - generatedAtMs);
  if (ageMs < 10_000) return "";
  const seconds = Math.floor(ageMs / 1000);
  if (seconds < 60) return `${seconds} detik lalu`;
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes} menit lalu`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} jam lalu`;
  return `${Math.floor(hours / 24)} hari lalu`;
}

/** Satu baris ringkas yang memuat semua kemampuan. */
export function healthLine(health: PermissionHealth | null | undefined): string {
  if (!health || !Array.isArray(health.states) || typeof health.overall !== "string") return "";
  const rows = sortRows(health.states);
  const icon = health.overall === "complete" ? "🛡️" : "⚠️";
  const parts = rows.map((s) => `${label(s.capability_id)} ${mark(s.status)}`);
  const age = ageLabel(health.generated_at_ms);
  return `${icon} izin (${health.overall}): ${parts.join(" · ")}${age ? ` · ${age}` : ""}`;
}

/** Perubahan yang dicabut, atau string kosong. */
export function alertLine(alert: PermissionAlert | null | undefined): string {
  if (!alert || !Array.isArray(alert.changes) || alert.changes.length === 0) return "";
  const ids = alert.changes
    .filter((c) => c && typeof c.capability_id === "string")
    .map((c) => label(c.capability_id))
    .join(", ");
  return ids ? `⚠️ izin dicabut: ${ids}` : "";
}
