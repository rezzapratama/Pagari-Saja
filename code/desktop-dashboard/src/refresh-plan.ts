/**
 * Apa yang tetap jalan di setiap putaran auto-refresh. Badge status selalu
 * diperbarui; daftar dan dropdown ditahan saat dialog terbuka atau ada isian
 * yang sedang diketik, supaya pilihan yang sedang diedit tidak tertimpa.
 */
export function refreshPlan(dialogOpen: boolean, editingInMain: boolean): { badges: true; lists: boolean } {
  return { badges: true, lists: !dialogOpen && !editingInMain };
}
