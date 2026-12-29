/** Pesan untuk sesi kamera jarak jauh yang gagal, dari kode alasan telepon. Kode tak dikenal memakai pesan umum. */
const REMOTE_REASON_MESSAGES: Record<string, string> = {
  no_consent: "Izin sesi jarak jauh belum aktif di telepon anak.",
  expired: "Permintaan sudah kedaluwarsa sebelum telepon menjawab.",
  notifications_off: "Notifikasi Pagari di telepon anak dimatikan.",
  channel_blocked: "Saluran notifikasi Pagari di telepon anak diblokir.",
  camera_permission_denied: "Izin kamera belum diberikan di telepon anak.",
  capture_failed: "Telepon gagal mengambil gambar.",
  too_large: "Hasil terlalu besar untuk dikirim.",
  no_pending_request: "Tidak ada permintaan aktif saat telepon mengirim hasil.",
};

const GENERIC_REMOTE_FAILURE = "Perangkat menolak atau gagal menangkap.";

export function remoteFailureMessage(reason: string | null | undefined): string {
  if (!reason) return GENERIC_REMOTE_FAILURE;
  return REMOTE_REASON_MESSAGES[reason] ?? GENERIC_REMOTE_FAILURE;
}
