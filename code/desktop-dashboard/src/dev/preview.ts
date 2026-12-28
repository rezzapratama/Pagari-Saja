// Hanya untuk pratinjau pengembangan. Dipasang sebelum main.ts oleh preview.html.
// Vite tidak memasukkan preview.html ke build rilis, dan guard DEV mencegah efek di luar dev server.
import { createMockInternals } from "./mock-invoke";

const env = (import.meta as { env?: { DEV?: boolean } }).env;

if (env?.DEV && !("__TAURI_INTERNALS__" in window)) {
  const startLocked = new URLSearchParams(window.location.search).get("layar") === "kunci";
  Object.assign(window, { __TAURI_INTERNALS__: createMockInternals(startLocked) });
  const banner = document.createElement("div");
  banner.className = "dev-preview-banner";
  banner.textContent = "Pratinjau pengembangan dengan data contoh. Tidak tersambung ke agen.";
  document.body.prepend(banner);
}
