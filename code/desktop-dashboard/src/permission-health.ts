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
  const weight = (s: PermissionState) =>
    s.status === "inactive" ? 0 : s.status === "unsupported" ? 1 : 2;
  return [...states].sort(
    (a, b) => weight(a) - weight(b) || label(a.capability_id).localeCompare(label(b.capability_id)),
  );
}

/** Satu baris ringkas yang memuat semua kemampuan. */
export function healthLine(health: PermissionHealth): string {
  const rows = sortRows(health.states);
  const icon = health.overall === "complete" ? "🛡️" : "⚠️";
  const parts = rows.map((s) => `${label(s.capability_id)} ${mark(s.status)}`);
  return `${icon} izin (${health.overall}): ${parts.join(" · ")}`;
}

/** Perubahan yang dicabut, atau string kosong. */
export function alertLine(alert: PermissionAlert | null | undefined): string {
  if (!alert || alert.changes.length === 0) return "";
  const ids = alert.changes.map((c) => label(c.capability_id)).join(", ");
  return `⚠️ izin dicabut: ${ids}`;
}
