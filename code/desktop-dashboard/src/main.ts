import { invoke as rawInvoke } from "@tauri-apps/api/core";
import { getVersion } from "@tauri-apps/api/app";
import { openUrl } from "@tauri-apps/plugin-opener";
import { open as openFile, save as saveFile } from "@tauri-apps/plugin-dialog";
import { PRIVACY_URL, SUPPORT_EMAIL } from "./config.ts";
import { applyTextLanguage, watchTextLanguage } from "./dom-i18n.ts";
import {
  TOTAL_BLOCK_REASON,
  canApproveExceptionRequest,
  canGrantException,
} from "./exception-controls.ts";
import { isFormValid, mailtoUrl, reportBlob, type ReportReply } from "./help-report.ts";
import { formatDateTime, formatTime, loadLanguage, saveLanguage, t, type LanguageCode } from "./i18n.ts";
import { clampStep, stepState } from "./wizard.ts";
import { refreshPlan } from "./refresh-plan.ts";
import { remoteFailureMessage } from "./remote-reason.ts";

// Bahasa aktif untuk format tanggal di seluruh dashboard.
let uiLanguage: LanguageCode = loadLanguage(localStorage, navigator.language);
import { formatBytes, formatDuration, topCategories } from "./report.ts";
import { alertLine, healthLine, type PermissionAlert, type PermissionHealth } from "./permission-health.ts";
import { fail } from "./errors.ts";
import {
  APP_CATEGORIES,
  CATEGORY_LABELS,
  bulkState,
  categoryLabel,
  filterApps,
  groupByCategory,
  toggleAll,
} from "./catalog.ts";
import { applyDrafts, collectDrafts, parseDrafts } from "./drafts.ts";
import { parsePackages, remainingLabel, validMinutes } from "./focus.ts";
import { formatCountdown, manualInvite, pairingQrText, pairingRefreshDue, parseInviteUri, policyConflictVersion, policyVersionOf } from "./pairing.ts";
import { mapUrl, mapView } from "./map.ts";
import { renderSVG } from "uqr";

interface PairingInfo {
  code: string;
  lan_ip: string;
  port: number;
  qr_uri: string;
  remote_host: string;
  remote_has_key: boolean;
  seconds_left: number;
  expired: boolean;
  cert_pin: string;
}

interface PairedDevice {
  token: string;
  device_name: string;
  paired_at: number;
  /** Empty for a phone paired by a dashboard older than release codes: it can't be told to let go. */
  release_code: string;
}

interface DeviceLocation {
  lat: number;
  lon: number;
  accuracy_m: number;
  time: number;
  /** false when the phone reported a mock provider; absent from older agents. */
  trusted?: boolean;
}

interface DeviceStatus {
  token: string;
  foreground_package: string;
  timestamp: number;
  usage_today_ms: number;
  location?: DeviceLocation | null;
  /** Why location is not flowing: ok, no_permission or disabled. Absent from older agents. */
  location_status?: string | null;
  zones?: string[];
  enforcement_tier?: string;
  /** False when the agent's Accessibility service is off; absent from older agents. */
  accessibility_on?: boolean | null;
  /** Apps the Device Owner tier keeps suspended. */
  paused_packages?: string[];
  /** What the agent could not enforce; absent from older agents. */
  enforcement_failures?: { code: string; package: string }[];
  /** Web filter state: active, consent_revoked, paused_other_vpn or off. Absent from older agents. */
  web_status?: string | null;
  /** Last policy version the child applied. Absent from older agents. */
  rules_version?: number;
  /** Permission checklist snapshot. Absent from older agents. */
  permission_health?: PermissionHealth | null;
  /** Latest consolidated revocation alert. Absent from older agents. */
  permission_alert?: PermissionAlert | null;
}

// docs/device-owner.md; "accessibility" (the standard setup) and older agents' "" show nothing.
const TIER_LABELS: Record<string, string> = {
  device_owner: "Device Owner",
  device_owner_inactive: "Device Owner tidak aktif: lepas pasangan lalu pasangkan ulang",
};

interface Zone {
  name: string;
  lat: number;
  lon: number;
  radius_m: number;
}

interface SosAlert {
  id: string;
  token: string;
  time: number;
  lat: number | null;
  lon: number | null;
}

interface DomainEntry {
  id: string;
  token: string;
  domain: string;
  count: number;
  time: number;
}

interface AppCatalogEntry {
  id: string;
  name: string;
  category: string;
  domains: string[];
}

interface AppSelection {
  blocked_apps: string[];
  blocked_categories: string[];
}

interface SkippedCounts {
  exception: number;
  cosmetic: number;
  regex: number;
  wildcard: number;
  options: number;
  path: number;
  ip_rule: number;
  invalid_domain: number;
  too_long: number;
  other: number;
}

interface ImportSample {
  line: number;
  reason: string;
  excerpt: string;
}

interface ImportReport {
  total_lines: number;
  accepted_block: number;
  accepted_exception?: number;
  skipped: Partial<SkippedCounts>;
  samples?: ImportSample[];
}

interface FilterSubscription {
  id: string;
  version: number;
  name: string;
  source_label: string;
  imported_at_ms: number;
  hash: string;
  enabled: boolean;
  blocked: string[];
  report: ImportReport;
}

interface FilterPreview {
  hash: string;
  size: number;
  blocked: number;
  duplicate_of: string | null;
  report: ImportReport;
}

interface NotificationEntry {
  token: string;
  package: string;
  count: number;
  muted: boolean;
  time: number;
}

interface GeofenceEvent {
  token: string;
  zone: string;
  entered: boolean;
  timestamp: number;
}

interface CallEntry {
  number: string;
  name: string;
  kind: string;
  time_ms: number;
  duration_s: number;
}

interface SmsEntry {
  id: string;
  address: string;
  kind: string;
  time_ms: number;
  blocked?: boolean;
}

interface Contact {
  name: string;
  number: string;
}

interface KeywordAlert {
  token: string;
  keyword: string;
  kind: string;
  app: string;
  address: string;
  time_ms: number;
}

interface Comms {
  calls: CallEntry[];
  sms: SmsEntry[];
  contacts: Contact[];
  blocked_attempts: BlockedAttempt[];
}

interface BlockedAttempt {
  kind: string;
  number: string;
  time_ms: number;
  action: string;
}

async function refreshPairingInfo() {
  const info = await invoke<PairingInfo>("get_pairing_info");
  const codeEl = document.querySelector("#pairing-code");
  const addrEl = document.querySelector("#pairing-address");
  if (codeEl) codeEl.textContent = info.code;
  if (addrEl) addrEl.textContent = `${info.lan_ip}:${info.port}`;
  const certEl = document.querySelector("#pairing-cert");
  if (certEl) certEl.textContent = info.cert_pin || "—";
  pairingDeadlineMs = Date.now() + info.seconds_left * MS_PER_SECOND;
  renderPairingCountdown();
  const qrEl = document.querySelector("#pairing-qr");
  if (qrEl) {
    qrEl.innerHTML = renderSVG(pairingQrText(info), {
      ecc: "M",
      border: 2,
      pixelSize: 4,
    });
  }
  const hostEl = document.querySelector<HTMLInputElement>("#remote-host");
  const keyEl = document.querySelector<HTMLInputElement>("#remote-key");
  const statusEl = document.querySelector("#remote-status");
  if (hostEl) hostEl.value = info.remote_host;
  // The key is write-only: the dashboard never sends it back.
  if (keyEl) keyEl.placeholder = info.remote_has_key ? "tersimpan (kosongkan untuk mempertahankan)" : "kunci auth";
  if (statusEl) statusEl.textContent = info.remote_has_key ? "kunci tersimpan" : "";
}

async function saveRemoteConfig() {
  const host = document.querySelector<HTMLInputElement>("#remote-host")?.value ?? "";
  const authKey = document.querySelector<HTMLInputElement>("#remote-key")?.value ?? "";
  const statusEl = document.querySelector("#remote-status");
  try {
    await invoke("set_remote_config", { host, authKey });
    const keyEl = document.querySelector<HTMLInputElement>("#remote-key");
    if (keyEl) keyEl.value = "";
    await refreshPairingInfo();
    if (statusEl) statusEl.textContent = host.trim() ? "tersimpan" : "dikosongkan";
  } catch (e) {
    if (statusEl) statusEl.textContent = fail("Menyimpan path jarak jauh", e);
  }
}

const MS_PER_MINUTE = 60_000;
const MS_PER_SECOND = 1_000;
const COORD_DECIMALS = 5;
const MAP_ZOOM = 17;
const MAX_LAT = 90;
const MAX_LON = 180;
const MINUTES_PER_DAY = 1440; // the dashboard refuses more, too (sync.rs)
const MAX_EVENTS_SHOWN = 20;
const AUTO_REFRESH_MS = 5_000;
const PAIRING_REFRESH_MS = 3_000;
let pairingDeadlineMs = 0;

function renderPairingCountdown() {
  const el = document.querySelector("#pairing-expiry");
  if (!el) return;
  const { text, expired } = formatCountdown((pairingDeadlineMs - Date.now()) / MS_PER_SECOND);
  el.textContent = text;
  const button = document.querySelector<HTMLButtonElement>("#new-code-btn");
  if (button) button.hidden = !expired;
  document
    .querySelector("#pairing-qr")
    ?.setAttribute(
      "aria-label",
      expired ? "Kode QR pairing kedaluwarsa" : "Kode QR berisi alamat, kode, dan tujuan pairing",
    );
}
// Tiga interval tanpa status berarti perangkat tidak terjangkau; tampilkan offline.
const OFFLINE_AFTER_SEC = 90;

function formatAge(seconds: number): string {
  if (seconds < 120) return `${seconds} dtk`;
  const minutes = Math.round(seconds / 60);
  if (minutes < 120) return `${minutes} mnt`;
  return `${Math.round(minutes / 60)} jam`;
}

interface LockStatus {
  configured: boolean;
  unlocked: boolean;
  retry_after_secs: number;
}

// sec3. The page only shows or hides; while locked, Rust refuses every command but the lock screen's.
const IDLE_LOCK_MS = 5 * MS_PER_MINUTE;
const ACTIVITY_EVENTS = ["pointerdown", "pointermove", "keydown", "wheel"];
let idleTimer: number | undefined;
let passphraseConfigured = false;

function byId<T extends HTMLElement>(id: string): T {
  const el = document.getElementById(id);
  if (!el) throw new Error(`#${id} missing from index.html`);
  return el as T;
}

function dialogWithActions(message: string, actions: { label: string; value: boolean }[]): Promise<boolean> {
  return new Promise((resolve) => {
    let settled = false;
    const finish = (value: boolean) => {
      if (settled) return;
      settled = true;
      resolve(value);
    };
    const dialog = document.createElement("dialog");
    dialog.setAttribute("aria-label", message);
    const text = document.createElement("p");
    text.textContent = message;
    const row = document.createElement("div");
    row.className = "row";
    for (const action of actions) {
      const button = document.createElement("button");
      button.type = "button";
      button.textContent = action.label;
      button.addEventListener("click", () => {
        finish(action.value);
        dialog.close();
      });
      row.append(button);
    }
    dialog.addEventListener("close", () => {
      dialog.remove();
      finish(false);
    });
    dialog.append(text, row);
    document.body.append(dialog);
    dialog.showModal();
  });
}

function askConfirm(message: string): Promise<boolean> {
  return dialogWithActions(message, [
    { label: "Batal", value: false },
    { label: "Lanjutkan", value: true },
  ]);
}

function notify(message: string): Promise<boolean> {
  return dialogWithActions(message, [{ label: "Tutup", value: true }]);
}

function askTyped(message: string, word: string): Promise<boolean> {
  return new Promise((resolve) => {
    let settled = false;
    const finish = (value: boolean) => {
      if (settled) return;
      settled = true;
      resolve(value);
    };
    const dialog = document.createElement("dialog");
    dialog.setAttribute("aria-label", message);
    const text = document.createElement("p");
    text.textContent = message;
    const input = document.createElement("input");
    input.type = "text";
    input.autocomplete = "off";
    input.setAttribute("aria-label", `Ketik ${word} untuk konfirmasi`);
    const row = document.createElement("div");
    row.className = "row";
    const cancel = document.createElement("button");
    cancel.type = "button";
    cancel.textContent = "Batal";
    const ok = document.createElement("button");
    ok.type = "button";
    ok.textContent = "Hapus";
    ok.className = "danger";
    ok.disabled = true;
    input.addEventListener("input", () => {
      ok.disabled = input.value !== word;
    });
    cancel.addEventListener("click", () => {
      finish(false);
      dialog.close();
    });
    ok.addEventListener("click", () => {
      finish(true);
      dialog.close();
    });
    dialog.addEventListener("close", () => {
      dialog.remove();
      finish(false);
    });
    row.append(cancel, ok);
    dialog.append(text, input, row);
    document.body.append(dialog);
    dialog.showModal();
    input.focus();
  });
}

function askPassphrase(): Promise<string | null> {
  return new Promise((resolve) => {
    let settled = false;
    const finish = (value: string | null) => {
      if (settled) return;
      settled = true;
      resolve(value);
    };
    const dialog = document.createElement("dialog");
    dialog.setAttribute("aria-label", "Konfirmasi frasa sandi");
    const text = document.createElement("p");
    text.textContent = "Masukkan frasa sandi untuk tindakan ini.";
    const input = document.createElement("input");
    input.type = "password";
    input.autocomplete = "current-password";
    input.setAttribute("aria-label", "Frasa sandi");
    const row = document.createElement("div");
    row.className = "row";
    const cancel = document.createElement("button");
    cancel.type = "button";
    cancel.textContent = "Batal";
    const ok = document.createElement("button");
    ok.type = "button";
    ok.textContent = "Konfirmasi";
    cancel.addEventListener("click", () => {
      finish(null);
      dialog.close();
    });
    ok.addEventListener("click", () => {
      finish(input.value);
      dialog.close();
    });
    dialog.addEventListener("close", () => {
      dialog.remove();
      finish(null);
    });
    row.append(cancel, ok);
    dialog.append(text, input, row);
    document.body.append(dialog);
    dialog.showModal();
    input.focus();
  });
}

/** Every command goes through here, so sensitive Tauri calls prompt for reauth instead of failing. */
async function invoke<T = unknown>(command: string, args?: Record<string, unknown>): Promise<T> {
  try {
    return await rawInvoke<T>(command, args);
  } catch (error) {
    if (!String(error).includes("reauth_required")) throw error;
    const passphrase = await askPassphrase();
    if (!passphrase) throw error;
    await rawInvoke("reauth_dashboard", { passphrase });
    return await rawInvoke<T>(command, args);
  }
}

/** Kept for callers that name the intent; the wrapper above handles the reauth prompt. */
async function invokeSensitive<T>(command: string, args?: Record<string, unknown>): Promise<T> {
  return invoke<T>(command, args);
}

function dashboardShown(): boolean {
  return !(document.querySelector("main")?.hidden ?? true);
}

const DRAFT_KEY = "pagari-drafts";

function saveDrafts() {
  const entries: Array<[string, string]> = [];
  document
    .querySelectorAll<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>(
      '#main-content input:not([type="password"]):not([type="checkbox"]):not([type="radio"]), #main-content textarea, #main-content select',
    )
    .forEach((el) => entries.push([el.id, el.value]));
  sessionStorage.setItem(DRAFT_KEY, JSON.stringify(collectDrafts(entries)));
}

function restoreDrafts() {
  const drafts = parseDrafts(sessionStorage.getItem(DRAFT_KEY));
  applyDrafts(
    drafts,
    (id) => (document.getElementById(id) as HTMLInputElement | null)?.value ?? "",
    (id, value) => {
      const el = document.getElementById(id) as HTMLInputElement | null;
      if (el) el.value = value;
    },
  );
  sessionStorage.removeItem(DRAFT_KEY);
}

async function showLockScreen() {
  window.clearTimeout(idleTimer);
  saveDrafts();
  byId("skip-link").hidden = true;
  // In a plain browser (no Tauri IPC) render the lock screen read-only instead of throwing.
  const status: LockStatus =
    "__TAURI_INTERNALS__" in window
      ? await invoke<LockStatus>("lock_status")
      : { configured: false, unlocked: false, retry_after_secs: 0 };
  if (status.unlocked) {
    showDashboard();
    return;
  }
  passphraseConfigured = status.configured;
  document.querySelector("main")!.hidden = true;
  byId("lock-screen").hidden = false;
  byId("lock-prompt").textContent = status.configured
    ? "Masukkan frasa sandi dasbor."
    : "Buat frasa sandi untuk dasbor ini. Frasa ini ditanyakan setiap kali dasbor dibuka.";
  const lockSos = byId("lock-sos");
  try {
    const alerts = await invoke<SosAlert[]>("get_sos_alerts");
    lockSos.hidden = alerts.length === 0;
    lockSos.textContent =
      alerts.length === 0 ? "" : `${alerts.length} SOS dari ponsel anak menunggu. Buka kunci untuk menindaklanjuti.`;
  } catch {
    lockSos.hidden = true;
  }
  const confirm = byId<HTMLInputElement>("lock-confirm");
  confirm.hidden = status.configured;
  confirm.value = "";
  byId("lock-submit").textContent = status.configured ? "Buka kunci" : "Buat frasa sandi";
  byId("lock-error").textContent =
    status.retry_after_secs > 0 ? `Terlalu banyak frasa sandi salah. Coba lagi dalam ${status.retry_after_secs} detik.` : "";
  const recoveryPanel = byId("lock-recovery-panel");
  recoveryPanel.hidden = !(await invoke<boolean>("recovery_status").catch(() => false));
  byId("lock-recovery-error").textContent = "";
  byId<HTMLInputElement>("lock-recovery-code").value = "";
  byId<HTMLInputElement>("lock-recovery-new").value = "";
  const input = byId<HTMLInputElement>("lock-passphrase");
  input.value = "";
  input.focus();
}

function showDashboard() {
  byId("skip-link").hidden = false;
  restoreDrafts();
  byId("lock-screen").hidden = true;
  document.querySelector("main")!.hidden = false;
  refreshAll();
  void refreshParentGrants();
  resetIdleTimer();
}

function resetIdleTimer() {
  if (!dashboardShown()) return;
  window.clearTimeout(idleTimer);
  idleTimer = window.setTimeout(lockNow, IDLE_LOCK_MS);
}

interface Capabilities {
  location: boolean;
  comms: boolean;
  keywords: boolean;
  web: boolean;
  web_history: boolean;
  notifications: boolean;
  data_usage: boolean;
}

interface Capability {
  id: keyof Capabilities;
  name: string;
  collects: string;
  childSees: string;
}

// sec2: every sensitive feature is listed here with what it collects and what the child sees;
// turning one on always goes through confirmDisclosure first.
const CAPABILITIES: Capability[] = [
  {
    id: "location",
    name: "Lokasi",
    collects:
      "Lokasi ponsel (GPS atau jaringan) pada setiap sinkronisasi, sekitar setiap 30 detik, plus peristiwa masuk/keluar zona Anda.",
    childSees:
      "Pemberitahuan agen di ponsel menyatakan Anda bisa melihat lokasinya, dan Android menampilkan indikator lokasinya sendiri. Butuh izin lokasi aplikasi agen.",
  },
  {
    id: "comms",
    name: "Log panggilan & SMS, kontak",
    collects:
      "Siapa yang menelepon atau mengirim SMS dan kapan, durasi panggilan, serta daftar kontak. Tidak pernah isi pesan dan tidak pernah audio panggilan.",
    childSees:
      "Pemberitahuan agen di ponsel menyatakan Anda bisa melihat log panggilan & SMS serta kontak. Butuh izin log panggilan, SMS, dan kontak dari aplikasi agen.",
  },
  {
    id: "keywords",
    name: "Peringatan kata kunci",
    collects:
      "Saat kata yang dipantau diketik, tampil di layar, atau masuk lewat SMS: kata, aplikasi atau nomor SMS, dan waktunya. Tidak pernah teks di sekitarnya.",
    childSees: "Pemberitahuan agen di ponsel menyatakan peringatan kata kunci aktif.",
  },
  {
    id: "web",
    name: "Filter web & riwayat",
    collects:
      "Domain yang diakses ponsel selama filter aktif, dengan jumlah kunjungan per domain. Tidak pernah halaman, path, query, atau kontennya. Domain yang diblokir berasal dari daftar blokir Anda.",
    childSees:
      "Android menampilkan ikon VPN selama filter berjalan. Butuh persetujuan VPN satu kali di ponsel.",
  },
  {
    id: "web_history",
    name: "Riwayat domain",
    collects:
      "Hanya nama domain, jumlah kunjungan, dan waktu. Matikan ini dan pemblokiran tetap berjalan.",
    childSees: "Tidak ada tambahan selain pemberitahuan filter web.",
  },
  {
    id: "notifications",
    name: "Ringkasan notifikasi",
    collects:
      "Berapa notifikasi yang dipasang tiap aplikasi dan apakah dibisukan. Tidak pernah judul, teks, atau isi notifikasi.",
    childSees:
      "Layar akses notifikasi Android mencantumkan aplikasi agen setelah ini dinyalakan. Tidak ada isi notifikasi yang dibaca.",
  },
  {
    id: "data_usage",
    name: "Pemakaian data per aplikasi",
    collects:
      "Berapa byte yang dipakai tiap aplikasi di seluler dan Wi-Fi, per hari. Tidak pernah situs atau layanan yang dituju lalu lintasnya.",
    childSees:
      "Pemberitahuan agen menyatakan pemakaian data dihitung per aplikasi. Layar pemakaian data Android menunjukkan total yang sama. Butuh izin akses pemakaian.",
  },
];

/** Opens [dialog]; resolves true only if its confirm button closed it (Cancel and Escape give false). */
function askToConfirm(dialog: HTMLDialogElement): Promise<boolean> {
  dialog.returnValue = "";
  dialog.showModal();
  return new Promise((resolve) =>
    dialog.addEventListener("close", () => resolve(dialog.returnValue === "confirm"), { once: true }),
  );
}

/** Shows the disclosure for [c]; resolves true only if the parent confirms. */
function confirmDisclosure(c: Capability): Promise<boolean> {
  byId("disclosure-title").textContent = `Nyalakan ${c.name}?`;
  byId("disclosure-collects").textContent = c.collects;
  byId("disclosure-child").textContent = c.childSees;
  return askToConfirm(byId<HTMLDialogElement>("disclosure-dialog"));
}

/** Unpairing can't be undone from here, and on a Device Owner phone only a factory reset restores it. */
function confirmUnpair(d: PairedDevice, status: DeviceStatus | undefined): Promise<boolean> {
  byId("unpair-title").textContent = `Lepas pasangan ${d.device_name}?`;
  const released = d.release_code !== "";
  const rules = released
    ? "Ponsel berhenti mengikuti aturan Anda pada sinkronisasi berikutnya"
    : "Dasbor lama memasangkan ponsel ini, jadi aturan terakhirnya tetap dipakai sampai dipasangkan lagi atau agen dicopot";
  // No status yet (dashboard just started, phone away): the tier is unknown, so say what would happen.
  const tier = status?.enforcement_tier;
  const reset = "menyalakannya lagi butuh reset pabrik ponsel.";
  const deviceOwner = !released
    ? ""
    : tier === "device_owner"
      ? ` Ini juga keluar dari mode Device Owner, dan ${reset}`
      : !tier
        ? ` Jika dalam mode Device Owner, ini juga keluar darinya, dan ${reset}`
        : "";
  byId("unpair-text").textContent =
    `${rules}, dan log panggilan, peringatan, lokasi, serta riwayat pemakaiannya dihapus dari komputer ini.${deviceOwner}`;
  return askToConfirm(byId<HTMLDialogElement>("unpair-dialog"));
}

async function refreshCapabilities() {
  const caps = await invoke<Capabilities>("get_capabilities");
  byId("capabilities-list").replaceChildren(
    ...CAPABILITIES.map((c) => {
      const on = caps[c.id];
      const li = document.createElement("li");
      const name = document.createElement("span");
      name.className = "cap-name";
      name.textContent = c.name;
      const status = document.createElement("span");
      status.className = "cap-status";
      status.textContent = on ? "aktif" : "mati";
      const button = document.createElement("button");
      button.textContent = on ? "Matikan" : "Nyalakan…";
      button.addEventListener("click", async () => {
        if (!on && !(await confirmDisclosure(c))) return;
        if (on && !(await askConfirm(`Matikan ${c.name}? Setelah ini, fitur ini tidak lagi mengumpulkan data.`))) return;
        await invoke("set_capability", { name: c.id, enabled: !on });
        refreshCapabilities();
      });
      li.append(name, status, button);
      return li;
    }),
  );
}

async function lockNow() {
  // An open dialog must not stay on screen over the lock screen; closing it cancels.
  document.querySelectorAll<HTMLDialogElement>("dialog[open]").forEach((dialog) => dialog.close());
  window.clearTimeout(contentPoll);
  const contentPanel = document.querySelector<HTMLElement>("#content-result");
  if (contentPanel) contentPanel.hidden = true;
  const contentBody = document.querySelector("#content-result-text");
  if (contentBody) contentBody.textContent = "";
  // Fails only if Rust is already locked, which is where this is going anyway.
  await invoke("lock_dashboard").catch(() => undefined);
  await showLockScreen();
}

async function submitLockForm(event: SubmitEvent) {
  event.preventDefault();
  const input = byId<HTMLInputElement>("lock-passphrase");
  const error = byId("lock-error");
  const passphrase = input.value;
  try {
    if (passphraseConfigured) {
      await invoke("unlock_dashboard", { passphrase });
    } else {
      if (passphrase !== byId<HTMLInputElement>("lock-confirm").value) {
        error.textContent = "Kedua frasa sandi berbeda.";
        return;
      }
      await invoke("create_passphrase", { passphrase });
    }
  } catch (e) {
    error.textContent = fail(passphraseConfigured ? "Membuka kunci" : "Membuat frasa sandi", e);
    input.value = "";
    return;
  }
  input.value = "";
  showDashboard();
}

async function changePassphrase() {
  const current = byId<HTMLInputElement>("passphrase-current");
  const replacement = byId<HTMLInputElement>("passphrase-new");
  const repeat = byId<HTMLInputElement>("passphrase-repeat");
  const result = byId("passphrase-change-result");
  if (replacement.value !== repeat.value) {
    result.textContent = "Kedua frasa sandi baru berbeda.";
    return;
  }
  try {
    await invoke("change_passphrase", { current: current.value, replacement: replacement.value });
    result.textContent = "Frasa sandi diubah.";
  } catch (e) {
    result.textContent = fail("Mengubah frasa sandi", e);
  }
}

async function createRecoveryCode() {
  const result = byId("recovery-create-result");
  try {
    const code = await invokeSensitive<string>("create_recovery_code");
    const strong = document.createElement("strong");
    strong.textContent = code;
    result.replaceChildren("Kode baru (tampil sekali): ", strong);
  } catch (e) {
    result.textContent = fail("Membuat kode pemulihan", e);
  }
}

async function recoverDashboard() {
  const code = byId<HTMLInputElement>("lock-recovery-code");
  const next = byId<HTMLInputElement>("lock-recovery-new");
  const error = byId("lock-recovery-error");
  try {
    await invoke("recover_dashboard", { code: code.value.trim(), newPassphrase: next.value });
  } catch (e) {
    error.textContent = fail("Memulihkan dasbor", e);
    return;
  }
  code.value = "";
  next.value = "";
  error.textContent = "";
  showDashboard();
}

interface StatusPart {
  text: string;
  warn?: boolean;
}

function statusParts(status: DeviceStatus | undefined): StatusPart[] {
  if (!status) return [];
  const usageMin = Math.round(status.usage_today_ms / MS_PER_MINUTE);
  const ageSec = Math.max(0, Math.round(Date.now() / MS_PER_SECOND - status.timestamp));
  const loc = status.location;
  const zones = status.zones ?? [];
  const info = (text: string): StatusPart => ({ text });
  const warn = (text: string): StatusPart => ({ text, warn: true });
  const locationNote =
    status.location_status === "no_permission"
      ? warn("izin lokasi ditolak")
      : status.location_status === "disabled"
        ? warn("lokasi mati")
        : null;
  const webNote =
    status.web_status === "consent_revoked"
      ? warn("persetujuan filter web dicabut")
      : status.web_status === "paused_other_vpn"
        ? warn("filter web dijeda (VPN lain)")
        : status.web_status === "active"
          ? info("filter web aktif")
          : null;
  const health = status.permission_health ? healthLine(status.permission_health) : "";
  const alert = alertLine(status.permission_alert);
  const tier = TIER_LABELS[status.enforcement_tier ?? ""];
  const parts: Array<StatusPart | null> = [
    info(status.foreground_package),
    info(`${usageMin} mnt dipakai hari ini`),
    loc
      ? info(`lokasi ${loc.lat.toFixed(COORD_DECIMALS)}, ${loc.lon.toFixed(COORD_DECIMALS)} (±${Math.round(loc.accuracy_m)} m)`)
      : null,
    loc && loc.trusted === false ? warn("lokasi palsu") : null,
    locationNote,
    webNote,
    zones.length > 0 ? info(`di ${zones.join(", ")}`) : null,
    tier ? info(tier) : null,
    status.accessibility_on === false
      ? warn(
          status.enforcement_tier === "device_owner"
            ? "Aksesibilitas mati: aplikasi dengan batas waktu dijeda, situs web tidak diblokir"
            : "Aksesibilitas mati: pemblokiran aplikasi, batas waktu, dan pemblokiran situs web nonaktif",
        )
      : null,
    (status.paused_packages ?? []).length > 0
      ? warn(`dijeda: ${(status.paused_packages ?? []).join(", ")}`)
      : null,
    (status.enforcement_failures ?? []).length > 0
      ? warn(
          `gagal: ${(status.enforcement_failures ?? [])
            .map((failure) => (failure.package ? `${failure.code} (${failure.package})` : failure.code))
            .join(", ")}`,
        )
      : null,
    health ? (status.permission_health?.overall === "complete" ? info(health) : warn(health)) : null,
    alert ? warn(alert) : null,
    ageSec > OFFLINE_AFTER_SEC
      ? warn(`offline, sinkronisasi terakhir ${formatAge(ageSec)} lalu`)
      : info(`diperbarui ${ageSec} detik lalu`),
  ];
  return parts.filter((part): part is StatusPart => part !== null && part.text !== "");
}
function isStatusOnline(status: DeviceStatus | undefined): boolean {
  if (!status) return false;
  return Math.max(0, Date.now() / MS_PER_SECOND - status.timestamp) <= OFFLINE_AFTER_SEC;
}

function deviceBadge(status: DeviceStatus | undefined): { className: string; text: string } {
  if (!status) return { className: "badge ", text: "Tanpa status" };
  return isStatusOnline(status)
    ? { className: "badge badge-ok", text: "Online" }
    : { className: "badge badge-warn", text: "Offline" };
}

// Dipanggil saat daftar ditahan: hanya badge yang diperbarui, isian dan dropdown tidak disentuh.
async function refreshDeviceBadges() {
  deviceStatuses = await invoke<DeviceStatus[]>("list_device_status");
  document.querySelectorAll<HTMLElement>("#device-list .device-row[data-token]").forEach((row) => {
    const badge = row.querySelector<HTMLElement>(".device-head .badge");
    if (!badge) return;
    const { className, text } = deviceBadge(deviceStatuses.find((s) => s.token === row.dataset.token));
    badge.className = className;
    badge.textContent = text;
  });
}

function fillReportList(selector: string, lines: string[]) {
  const listEl = document.querySelector(selector);
  if (!listEl) return;
  // Daftar kosong dibiarkan tanpa anak: ul:empty::after menampilkan "Belum ada data." dalam bahasa aktif.
  listEl.replaceChildren(
    ...lines.map((line) => {
      const li = document.createElement("li");
      li.textContent = line;
      return li;
    }),
  );
}

async function refreshReport() {
  const select = document.querySelector<HTMLSelectElement>("#report-device");
  if (!select) return;
  const devices = await invoke<PairedDevice[]>("list_paired_devices");
  const chosen = select.value;
  select.replaceChildren(...devices.map((d) => deviceOption(d.device_name, d.token)));
  select.value = devices.some((d) => d.token === chosen) ? chosen : (devices[0]?.token ?? "");
  const token = select.value;
  if (!token) {
    for (const id of ["#report-usage", "#report-data-usage", "#report-categories", "#report-alerts"]) {
      fillReportList(id, ["Pasangkan perangkat dulu."]);
    }
    return;
  }
  const [usage, dataUsage, categories, alerts] = await Promise.all([
    invoke<Record<string, number>>("get_weekly_report", { token }),
    invoke<DataUsageEntry[]>("get_data_usage", { token }),
    invoke<Record<string, number>>("get_blocked_categories", { token }),
    invoke<KeywordAlert[]>("get_keyword_alerts"),
  ]);
  fillReportList(
    "#report-usage",
    Object.entries(usage)
      .sort((a, b) => b[1] - a[1])
      .slice(0, 20)
      .map(([app, ms]) => `${app}: ${formatDuration(ms)}`),
  );
  fillReportList(
    "#report-data-usage",
    dataUsage.map(
      (entry) =>
        `${entry.package}: ${formatBytes(entry.mobile_bytes)} seluler, ${formatBytes(
          entry.wifi_bytes,
        )} Wi-Fi`,
    ),
  );
  fillReportList(
    "#report-categories",
    topCategories(categories).map((entry) => `${entry.category}: ${entry.count}`),
  );
  fillReportList(
    "#report-alerts",
    alerts
      .filter((alert) => alert.token === token)
      .slice(0, 20)
      .map(
        (alert) =>
          `${formatDateTime(alert.time_ms, uiLanguage)} · ${alert.keyword} · ${alert.app} (${alert.kind})`,
      ),
  );
}

function deviceMapUrl(loc: DeviceLocation): string {
  return mapUrl(loc.lat, loc.lon, MAP_ZOOM);
}

interface DataUsageEntry {
  package: string;
  mobile_bytes: number;
  wifi_bytes: number;
  time_ms: number;
}

interface LocationEntry {
  token: string;
  lat: number;
  lon: number;
  accuracy_m: number;
  time_ms: number;
  trusted: boolean;
}

async function refreshLocationMap() {
  const svg = document.querySelector<SVGSVGElement>("#location-map");
  const select = document.querySelector<HTMLSelectElement>("#map-device");
  const note = document.querySelector("#map-permission");
  if (!svg || !select || !note) return;
  const [devices, statuses, zones] = await Promise.all([
    invoke<PairedDevice[]>("list_paired_devices"),
    invoke<DeviceStatus[]>("list_device_status"),
    invoke<Zone[]>("get_zones"),
  ]);
  const chosen = select.value;
  select.replaceChildren(
    new Option("Semua perangkat", ""),
    ...devices.map((d) => deviceOption(d.device_name, d.token)),
  );
  select.value = devices.some((d) => d.token === chosen) ? chosen : "";
  const token = select.value || null;
  const clearBtn = document.querySelector<HTMLButtonElement>("#map-clear-history");
  if (clearBtn) clearBtn.disabled = !token;
  const history = await invoke<LocationEntry[]>("list_location_history", { token });

  const shown = statuses.filter((s) => !token || s.token === token);
  const denied = shown.filter((s) => s.location_status === "no_permission");
  const off = shown.filter((s) => s.location_status === "disabled");
  note.textContent = denied.length
    ? "izin lokasi ditolak"
    : off.length
      ? "lokasi mati"
      : history.length
        ? `${history.length} sampel tersimpan`
        : "Belum ada sampel lokasi";

  const points = history
    .map((h) => ({ lat: h.lat, lon: h.lon }))
    .concat(zones.map((z) => ({ lat: z.lat, lon: z.lon })))
    .concat(shown.flatMap((s) => (s.location ? [{ lat: s.location.lat, lon: s.location.lon }] : [])));
  svg.replaceChildren();
  if (points.length === 0) {
    // Peta kosong hanya setinggi satu baris teks, bukan kotak 260 px (FR-037).
    svg.setAttribute("viewBox", "0 0 400 40");
    svg.setAttribute("height", "40");
    const text = document.createElementNS("http://www.w3.org/2000/svg", "text");
    text.setAttribute("x", "0");
    text.setAttribute("y", "24");
    text.textContent = "Belum ada yang ditampilkan di peta.";
    svg.appendChild(text);
    return;
  }
  svg.setAttribute("viewBox", "0 0 400 260");
  svg.setAttribute("height", "260");
  const view = mapView(points);
  if (!view) return;
  const { x, y } = view;

  const ns = "http://www.w3.org/2000/svg";
  const detail = document.querySelector("#map-detail");
  const makeInteractive = (node: SVGElement, label: string) => {
    node.setAttribute("tabindex", "0");
    node.setAttribute("role", "button");
    node.setAttribute("aria-label", label);
    const show = () => {
      if (detail) detail.textContent = label;
    };
    node.addEventListener("click", show);
    node.addEventListener("keydown", (event) => {
      if (event.key === "Enter" || event.key === " ") {
        event.preventDefault();
        show();
      }
    });
  };
  for (const zone of zones) {
    if (token && !shown.some((s) => s.token === token)) continue;
    const circle = document.createElementNS(ns, "circle");
    circle.setAttribute("cx", String(x(zone.lon)));
    circle.setAttribute("cy", String(y(zone.lat)));
    circle.setAttribute("r", String(view.zoneRadius(zone.radius_m)));
    circle.setAttribute("fill", "none");
    circle.style.stroke = "var(--color-positive-deep)";
    circle.setAttribute("stroke-dasharray", "4 3");
    const title = document.createElementNS(ns, "title");
    title.textContent = `Zona aman: ${zone.name}`;
    circle.appendChild(title);
    makeInteractive(circle, `Zona aman ${zone.name} (${zone.radius_m} m)`);
    svg.appendChild(circle);
  }
  if (history.length > 1) {
    const line = document.createElementNS(ns, "polyline");
    line.setAttribute("points", history.map((h) => `${x(h.lon)},${y(h.lat)}`).join(" "));
    line.setAttribute("fill", "none");
    line.style.stroke = "var(--color-text-mute)";
    line.setAttribute("stroke-width", "1.5");
    svg.appendChild(line);
  }
  for (const sample of history.slice(0, 200)) {
    const dot = document.createElementNS(ns, "circle");
    dot.setAttribute("cx", String(x(sample.lon)));
    dot.setAttribute("cy", String(y(sample.lat)));
    dot.setAttribute("r", "2");
    dot.style.fill = sample.trusted ? "var(--color-text-mute)" : "var(--color-warning-deep)";
    const label = `${formatDateTime(sample.time_ms, uiLanguage)}${impossibleTime(sample.time_ms)} · ${sample.lat.toFixed(5)}, ${sample.lon.toFixed(5)} (±${Math.round(sample.accuracy_m)} m)${sample.trusted ? "" : " · tidak tepercaya"}`;
    const title = document.createElementNS(ns, "title");
    title.textContent = label;
    dot.appendChild(title);
    makeInteractive(dot, label);
    svg.appendChild(dot);
  }
  for (const status of shown) {
    if (!status.location) continue;
    const dot = document.createElementNS(ns, "circle");
    dot.setAttribute("cx", String(x(status.location.lon)));
    dot.setAttribute("cy", String(y(status.location.lat)));
    dot.setAttribute("r", "5");
    dot.style.fill = status.location.trusted === false ? "var(--color-warning-deep)" : "var(--color-positive-deep)";
    const label = `Lokasi terakhir${status.location.trusted === false ? " (palsu)" : ""}: ${status.location.lat.toFixed(5)}, ${status.location.lon.toFixed(5)} ±${Math.round(status.location.accuracy_m)} m`;
    const title = document.createElementNS(ns, "title");
    title.textContent = label;
    dot.appendChild(title);
    makeInteractive(dot, label);
    svg.appendChild(dot);
  }
}

// Nama perangkat dari pengguna tidak boleh diterjemahkan oleh observer DOM.
function deviceOption(name: string, token: string): HTMLOptionElement {
  const option = new Option(name, token);
  option.setAttribute("translate", "no");
  return option;
}

async function refreshGlobalDeviceFilter() {
  const select = document.querySelector<HTMLSelectElement>("#global-device");
  if (!select) return;
  const devices = await invoke<PairedDevice[]>("list_paired_devices");
  const chosen = select.value;
  select.replaceChildren(
    new Option("Semua perangkat", ""),
    ...devices.map((device) => deviceOption(device.device_name, device.token)),
  );
  select.value = devices.some((device) => device.token === chosen) ? chosen : "";
}

function applyGlobalDeviceFilter(token: string) {
  const map = document.querySelector<HTMLSelectElement>("#map-device");
  if (map) map.value = token;
  const report = document.querySelector<HTMLSelectElement>("#report-device");
  if (report) {
    if (token) report.value = token;
    else if (report.options.length > 0) report.selectedIndex = 0;
  }
  void refreshLocationMap();
  void refreshReport();
}

let pairedDevices: PairedDevice[] = [];
let deviceStatuses: DeviceStatus[] = [];
let conflictToken = "";
let conflictVersion = 0;

function hidePolicyConflict() {
  const box = document.querySelector<HTMLElement>("#device-policy-conflict");
  if (box) box.hidden = true;
}

function showPolicyConflict(token: string, latest: number, payloadVersion: number) {
  conflictToken = token;
  conflictVersion = latest;
  const box = document.querySelector<HTMLElement>("#device-policy-conflict");
  const text = document.querySelector("#device-policy-conflict-text");
  if (box) box.hidden = false;
  if (text) {
    text.textContent = `Versi terakhir perangkat: ${latest}. Payload yang disunting: ${payloadVersion}. Muat ulang, atau kirim ulang dengan versi terbaru.`;
  }
}

function refreshDevicePolicySelect() {
  const select = document.querySelector<HTMLSelectElement>("#device-policy-select");
  if (!select) return;
  const current = select.value;
  select.replaceChildren(
    ...pairedDevices.map((device) => {
      const option = document.createElement("option");
      option.value = device.token;
      option.textContent = device.device_name;
      option.setAttribute("translate", "no");
      return option;
    }),
  );
  if (current && pairedDevices.some((device) => device.token === current)) select.value = current;
}

function refreshParentInviteSelect() {
  const select = document.querySelector<HTMLSelectElement>("#parent-invite-child");
  if (!select) return;
  const current = select.value;
  select.replaceChildren(
    ...pairedDevices.map((device) => {
      const option = document.createElement("option");
      option.value = device.token;
      option.textContent = device.device_name;
      option.setAttribute("translate", "no");
      return option;
    }),
  );
  if (current && pairedDevices.some((device) => device.token === current)) select.value = current;
}

async function showParentInvite() {
  const child = document.querySelector<HTMLSelectElement>("#parent-invite-child");
  const role = document.querySelector<HTMLSelectElement>("#parent-invite-role");
  const qrEl = document.querySelector("#parent-invite-qr");
  const status = document.querySelector("#parent-invite-status");
  if (!child?.value) {
    if (status) status.textContent = "Belum ada perangkat anak terpasang.";
    return;
  }
  try {
    const uri = await invoke<string>("create_parent_invite", {
      childToken: child.value,
      role: role?.value ?? "viewer",
    });
    if (qrEl) qrEl.innerHTML = renderSVG(uri, { ecc: "M", border: 2, pixelSize: 4 });
    if (status) status.textContent = "QR undangan siap. Pindai dari dashboard orang tua kedua.";
    await refreshParentGrants();
  } catch (error) {
    if (status) status.textContent = `Gagal membuat undangan: ${String(error)}`;
  }
}

interface ParentGrant {
  child_id: string;
  parent_id: string;
  parent_name: string;
  role: string;
  created_at_ms: number;
  revoked_at_ms?: number | null;
}

async function refreshParentGrants() {
  const list = document.querySelector("#parent-grant-list");
  if (!list) return;
  const grants = await invoke<ParentGrant[]>("list_parent_grants").catch(() => []);
  list.replaceChildren(
    ...grants.map((grant) => {
      const item = document.createElement("li");
      const label = `${grant.parent_name}: ${grant.role}${grant.revoked_at_ms ? " (dicabut)" : ""}`;
      const button = document.createElement("button");
      button.type = "button";
      button.textContent = "Cabut";
      button.disabled = Boolean(grant.revoked_at_ms);
      button.addEventListener("click", () => {
        if (!window.confirm(`Cabut perangkat orang tua "${grant.parent_name}"? Perangkat itu langsung kehilangan akses.`)) return;
        void revokeParentGrant(grant);
      });
      item.append(label, " ", button);
      return item;
    }),
  );
}

async function acceptInviteUri(uri: string) {
  const status = document.querySelector("#invite-status");
  const parsed = parseInviteUri(uri);
  if (!parsed.ok) {
    if (status) status.textContent = parsed.error;
    return;
  }
  try {
    await invoke("accept_invite_uri", { uri });
    if (status) status.textContent = `Undangan dari ${parsed.fields.host}:${parsed.fields.port} diterima. Tekan Hubungkan.`;
  } catch (error) {
    if (status) status.textContent = `Gagal menerima undangan: ${String(error)}`;
  }
}

async function acceptInviteManual() {
  const status = document.querySelector("#invite-status");
  const host = document.querySelector<HTMLInputElement>("#invite-host")?.value ?? "";
  const port = document.querySelector<HTMLInputElement>("#invite-port")?.value ?? "";
  const code = document.querySelector<HTMLInputElement>("#invite-code")?.value ?? "";
  const parsed = manualInvite(host, port, code);
  if (!parsed.ok) {
    if (status) status.textContent = parsed.error;
    return;
  }
  try {
    await invoke("accept_invite_manual", {
      host: parsed.fields.host,
      port: parsed.fields.port,
      code: parsed.fields.code,
    });
    if (status) status.textContent = `Undangan dari ${parsed.fields.host}:${parsed.fields.port} diterima. Tekan Hubungkan.`;
  } catch (error) {
    if (status) status.textContent = `Gagal menerima undangan: ${String(error)}`;
  }
}

async function connectParent() {
  const status = document.querySelector("#invite-status");
  try {
    const pin = await invoke<string>("connect_parent_invite");
    if (status) status.textContent = `Terhubung. Sertifikat dashboard dipin: ${pin.slice(0, 16)}…`;
  } catch (error) {
    if (status) status.textContent = `Gagal terhubung: ${String(error)}`;
  }
}

async function revokeParentGrant(grant: ParentGrant) {
  const status = document.querySelector("#parent-grant-status");
  try {
    await invoke("revoke_parent_device", {
      parentId: grant.parent_id,
      childId: grant.child_id,
    });
    if (status) status.textContent = `Perangkat ${grant.parent_name} dicabut.`;
  } catch (error) {
    if (status) status.textContent = `Gagal mencabut: ${String(error)}`;
  }
  await refreshParentGrants();
}

async function loadDevicePolicy() {
  const select = document.querySelector<HTMLSelectElement>("#device-policy-select");
  const area = document.querySelector<HTMLTextAreaElement>("#device-policy-json");
  const status = document.querySelector("#device-policy-status");
  if (!select?.value || !area) {
    if (status) status.textContent = "Belum ada perangkat terpasang.";
    return;
  }
  try {
    const json = await invoke<string>("get_device_rules", { token: select.value });
    area.value = JSON.stringify(JSON.parse(json), null, 2);
    if (status) status.textContent = "Aturan dimuat.";
  } catch (error) {
    if (status) status.textContent = `Gagal memuat: ${String(error)}`;
  }
}

async function applyDevicePolicy() {
  const select = document.querySelector<HTMLSelectElement>("#device-policy-select");
  const area = document.querySelector<HTMLTextAreaElement>("#device-policy-json");
  const status = document.querySelector("#device-policy-status");
  if (!select?.value || !area) {
    if (status) status.textContent = "Belum ada perangkat terpasang.";
    return;
  }
  try {
    const payloadVersion = policyVersionOf(area.value);
    if (payloadVersion === null) {
      if (status) status.textContent = "JSON tidak valid atau tanpa policy_version.";
      return;
    }
    const latest = deviceStatuses.find((s) => s.token === select.value)?.rules_version;
    if (latest !== undefined) {
      const conflict = policyConflictVersion(area.value, latest);
      if (conflict !== null) {
        showPolicyConflict(select.value, conflict, payloadVersion);
        return;
      }
    }
    await invokeSensitive("set_device_rules", { token: select.value, json: area.value });
    hidePolicyConflict();
    if (status) status.textContent = "Tersimpan untuk perangkat ini.";
    await refreshDeviceList();
  } catch (error) {
    if (status) status.textContent = `Gagal menyimpan: ${String(error)}`;
  }
}

async function refreshDeviceList() {
  const [devices, statuses] = await Promise.all([
    invoke<PairedDevice[]>("list_paired_devices"),
    invoke<DeviceStatus[]>("list_device_status"),
  ]);
  pairedDevices = devices;
  deviceStatuses = statuses;
  refreshDevicePolicySelect();
  refreshParentInviteSelect();
  const pairingDetails = document.querySelector<HTMLDetailsElement>("#pairing-details");
  if (pairingDetails && devices.length > 0) pairingDetails.open = false;
  const connection = document.querySelector<HTMLDetailsElement>("#group-connection");
  if (connection) connection.open = devices.length === 0;
  const remoteSection = document.querySelector<HTMLElement>("#remote-section");
  if (remoteSection) remoteSection.hidden = devices.length === 0;
  const listEl = document.querySelector("#device-list");
  if (!listEl) return;
  listEl.replaceChildren();
  if (devices.length === 0) {
    const li = document.createElement("li");
    li.textContent = "Belum ada perangkat terpasang";
    li.className = "empty";
    listEl.appendChild(li);
    return;
  }
  const nameCounts = new Map<string, number>();
  for (const d of devices) nameCounts.set(d.device_name, (nameCounts.get(d.device_name) ?? 0) + 1);
  listEl.append(
    ...devices.map((d) => {
      const status = statuses.find((s) => s.token === d.token);
      const li = document.createElement("li");
      li.className = "device-row";
      li.dataset.token = d.token;
      const head = document.createElement("p");
      head.className = "device-head";
      const name = document.createElement("strong");
      const duplicated = (nameCounts.get(d.device_name) ?? 0) > 1;
      name.textContent = duplicated ? `${d.device_name} · ${d.token.slice(0, 6)}` : d.device_name;
      name.setAttribute("translate", "no");
      const badge = document.createElement("span");
      const { className, text } = deviceBadge(status);
      badge.className = className;
      badge.textContent = text;
      head.append(name, " ", badge);
      li.append(head);
      const parts = statusParts(status);
      for (const warning of parts.filter((part) => part.warn)) {
        const chip = document.createElement("span");
        chip.className = "badge badge-warn";
        chip.textContent = warning.text;
        li.append(chip);
      }
      const detail = parts
        .filter((part) => !part.warn)
        .map((part) => part.text)
        .join(" · ");
      if (detail) {
        const p = document.createElement("p");
        p.className = "device-detail";
        p.textContent = detail;
        li.append(p);
      }
      const actions = document.createElement("p");
      actions.className = "device-actions";
      li.append(actions);
      const loc = status?.location;
      if (loc) {
        const mapBtn = document.createElement("button");
        mapBtn.textContent = "Peta";
        mapBtn.addEventListener("click", () => openUrl(deviceMapUrl(loc)));
        actions.appendChild(mapBtn);
      }
      const unpairBtn = document.createElement("button");
      unpairBtn.textContent = "Lepas pasangan";
      unpairBtn.addEventListener("click", async () => {
        if (!(await confirmUnpair(d, status))) return;
        try {
          await invokeSensitive("unpair_device", { token: d.token });
        } catch (e) {
          unpairBtn.textContent = "Lepas pasangan (gagal, coba lagi)";
          unpairBtn.title = fail("Melepas pasangan", e);
          return;
        }
        // Its history is gone from disk; take it off the manual-refresh views too.
        refreshDeviceList();
        refreshWeeklyReport();
        refreshComms();
      });
      actions.appendChild(unpairBtn);
      return li;
    }),
  );
}

async function refreshSilentMode() {
  const active = await invoke<boolean>("get_silent_mode");
  const button = document.querySelector<HTMLButtonElement>("#silent-mode-btn");
  const status = document.querySelector("#silent-mode-status");
  if (button) button.textContent = active ? "Matikan" : "Nyalakan";
  if (status) status.textContent = active ? "Aktif, persetujuan tercatat." : "Mati.";
}

async function refreshChatEvidence() {
  const active = await invoke<boolean>("get_chat_evidence");
  const button = document.querySelector<HTMLButtonElement>("#chat-evidence-btn");
  const status = document.querySelector("#chat-evidence-status");
  if (button) button.textContent = active ? "Matikan" : "Nyalakan";
  if (status) status.textContent = active ? "Aktif, persetujuan tercatat." : "Mati.";
}

let contentAccessActive = false;
let contentPoll: number | undefined;

async function refreshContentAccess() {
  contentAccessActive = await invoke<boolean>("get_message_content_consent");
  const button = document.querySelector<HTMLButtonElement>("#content-access-btn");
  const status = document.querySelector("#content-access-status");
  if (button) button.textContent = contentAccessActive ? "Matikan" : "Nyalakan";
  if (status) {
    status.textContent = contentAccessActive
      ? "Aktif, persetujuan tercatat."
      : "Mati. Isi pesan tidak dapat diminta.";
  }
  refreshComms();
  refreshNotifications();
}

function showContent(text: string) {
  const panel = document.querySelector<HTMLElement>("#content-result");
  const body = document.querySelector("#content-result-text");
  if (!panel || !body) return;
  body.textContent = text;
  panel.hidden = false;
}

async function requestContent(device: string, kind: string, recordId: string) {
  try {
    const request = await invoke<{ id: string; expires_at_ms: number }>("request_message_content", {
      device,
      kind,
      recordId,
    });
    pollContent(request.id, request.expires_at_ms);
    refreshAuditLog();
  } catch (e) {
    showContent(fail("Meminta isi pesan", e));
  }
}

function pollContent(id: string, expiresAt: number) {
  window.clearTimeout(contentPoll);
  const tick = async () => {
    const result = await invoke<{ id: string; ok: boolean; text: string; truncated: boolean } | null>(
      "take_content_result",
      { id },
    );
    if (result) {
      showContent(result.ok ? result.text + (result.truncated ? "\n\n[isi dipotong]" : "") : "Perangkat menolak permintaan.");
      refreshAuditLog();
      return;
    }
    if (Date.now() >= expiresAt) {
      showContent("Permintaan kedaluwarsa.");
      return;
    }
    contentPoll = window.setTimeout(tick, 2000);
  };
  contentPoll = window.setTimeout(tick, 2000);
}

interface RemoteSessionRequest {
  id: string;
  device: string;
  kind: string;
  requested_at_ms: number;
  expires_at_ms: number;
}

interface RemoteSessionFrame {
  id: string;
  kind: string;
  mime: string;
  data: string;
  bytes: number;
  ok: boolean;
  reason?: string | null;
}

let remoteConsentActive = false;
let remotePoll: number | undefined;
let remoteGeneration = 0;

function setRemoteStatus(text: string) {
  const status = document.querySelector("#remote-session-status");
  if (status) status.textContent = text;
}

function clearRemoteResult() {
  const figure = document.querySelector<HTMLElement>("#remote-result");
  const image = document.querySelector<HTMLImageElement>("#remote-image");
  const audio = document.querySelector<HTMLAudioElement>("#remote-audio");
  const caption = document.querySelector("#remote-caption");
  if (image) image.removeAttribute("src");
  if (audio) {
    audio.pause();
    audio.removeAttribute("src");
    audio.hidden = true;
  }
  if (caption) caption.textContent = "";
  if (figure) figure.hidden = true;
}

async function refreshRemoteConsent() {
  remoteConsentActive = await invoke<boolean>("get_remote_session_consent");
  const button = document.querySelector<HTMLButtonElement>("#remote-consent-btn");
  const status = document.querySelector("#remote-consent-status");
  const controls = document.querySelector<HTMLElement>("#remote-controls");
  if (button) button.textContent = remoteConsentActive ? "Matikan" : "Nyalakan";
  if (status) {
    status.textContent = remoteConsentActive
      ? "Aktif, persetujuan tercatat."
      : "Mati. Tidak ada sesi kamera.";
  }
  if (controls) controls.hidden = !remoteConsentActive;
  if (!remoteConsentActive) {
    remoteGeneration++;
    window.clearTimeout(remotePoll);
    clearRemoteResult();
    setRemoteStatus("");
    const stop = document.querySelector<HTMLButtonElement>("#remote-stop");
    if (stop) stop.disabled = true;
  }
  await refreshRemoteDevices();
}

async function refreshRemoteDevices() {
  const select = document.querySelector<HTMLSelectElement>("#remote-device");
  if (!select) return;
  const current = select.value;
  const devices = await invoke<PairedDevice[]>("list_paired_devices");
  select.replaceChildren(...devices.map((d) => deviceOption(d.device_name, d.token)));
  if (devices.some((d) => d.token === current)) select.value = current;
}

async function startRemoteSession() {
  const device = document.querySelector<HTMLSelectElement>("#remote-device")?.value;
  const kind = document.querySelector<HTMLSelectElement>("#remote-camera")?.value;
  if (!device || !kind) {
    setRemoteStatus("Pilih perangkat dulu.");
    return;
  }
  clearRemoteResult();
  try {
    const request = await invoke<RemoteSessionRequest>("start_remote_session", { device, kind });
    setRemoteStatus("Menunggu potret dari perangkat...");
    const stop = document.querySelector<HTMLButtonElement>("#remote-stop");
    if (stop) stop.disabled = false;
    pollRemoteFrame(request);
  } catch (e) {
    setRemoteStatus(fail("Memulai sesi", e));
  }
}

async function endRemoteSession(message: string, clear: boolean) {
  remoteGeneration++;
  window.clearTimeout(remotePoll);
  try {
    await invoke("stop_remote_session");
  } catch (e) {
    setRemoteStatus(fail("Menghentikan sesi", e));
  }
  if (clear) clearRemoteResult();
  setRemoteStatus(message);
  const stop = document.querySelector<HTMLButtonElement>("#remote-stop");
  if (stop) stop.disabled = true;
  refreshAuditLog();
}

function pollRemoteFrame(request: RemoteSessionRequest) {
  const generation = ++remoteGeneration;
  const tick = async () => {
    if (generation !== remoteGeneration) return;
    const frame = await invoke<RemoteSessionFrame | null>("take_remote_frame", { id: request.id });
    if (frame) {
      const figure = document.querySelector<HTMLElement>("#remote-result");
      const image = document.querySelector<HTMLImageElement>("#remote-image");
      const audio = document.querySelector<HTMLAudioElement>("#remote-audio");
      const caption = document.querySelector("#remote-caption");
      const isAudio = frame.mime.startsWith("audio/");
      if (frame.ok) {
        if (isAudio && audio) {
          audio.src = `data:${frame.mime};base64,${frame.data}`;
          audio.hidden = false;
          if (image) image.hidden = true;
        } else if (image) {
          image.src = `data:${frame.mime};base64,${frame.data}`;
          image.hidden = false;
          if (audio) audio.hidden = true;
        }
      }
      const labels: Record<string, string> = {
        camera_front: "Kamera depan",
        camera_back: "Kamera belakang",
        microphone: "Mikrofon",
        screen: "Layar",
      };
      if (caption) {
        caption.textContent = frame.ok
          ? `${labels[frame.kind] ?? frame.kind} · ${formatBytes(frame.bytes)} · ${Math.max(1, Math.round((Date.now() - request.requested_at_ms) / 1000))}s`
          : remoteFailureMessage(frame.reason);
      }
      if (figure && frame.ok) figure.hidden = false;
      await endRemoteSession(frame.ok ? "Media diterima. Sesi selesai." : "Media gagal.", false);
      return;
    }
    if (Date.now() >= request.expires_at_ms) {
      await endRemoteSession("Permintaan kedaluwarsa.", false);
      return;
    }
    remotePoll = window.setTimeout(tick, 2000);
  };
  remotePoll = window.setTimeout(tick, 2000);
}

type AuditEntry = { action: string; actor: string; summary: string; time_ms: number };
let auditEntries: AuditEntry[] = [];

function renderAuditLog() {
  const listEl = document.querySelector("#audit-log-list");
  if (!listEl) return;
  const query = document.querySelector<HTMLInputElement>("#audit-filter")?.value.trim().toLowerCase() ?? "";
  const entries = auditEntries.filter((entry) =>
    `${entry.action} ${entry.summary} ${entry.actor}`.toLowerCase().includes(query),
  );
  listEl.replaceChildren(
    ...entries.map((entry) => {
      const li = document.createElement("li");
      li.textContent = `${formatDateTime(entry.time_ms, uiLanguage)} · ${entry.action} · ${
        entry.summary
      } (${entry.actor})`;
      return li;
    }),
  );
}

async function refreshAuditLog() {
  auditEntries = await invoke<AuditEntry[]>("get_audit_log", { limit: 50 });
  renderAuditLog();
}

function setExceptionStatus(text: string) {
  const el = document.querySelector("#exception-requests-status");
  if (el) el.textContent = text;
}

async function refreshExceptionRequests() {
  const [requests, blocked] = await Promise.all([
    invoke<{ id: string; package: string; reason: string; time_ms: number; token: string }[]>(
      "get_exception_requests",
    ),
    invoke<string[]>("get_blocked_apps"),
  ]);
  const listEl = document.querySelector("#exception-requests-list");
  if (!listEl) return;
  listEl.replaceChildren();
  if (requests.length === 0) {
    const li = document.createElement("li");
    li.textContent = "Tidak ada permintaan tertunda.";
    li.className = "empty";
    listEl.appendChild(li);
    return;
  }
  listEl.append(
    ...requests.map((request) => {
      const li = document.createElement("li");
      const label = `${request.package || "unknown app"} · ${request.reason} · ${formatDateTime(
        request.time_ms,
        uiLanguage)} `;
      const reject = document.createElement("button");
      reject.textContent = "Tolak";
      reject.addEventListener("click", async () => {
        try {
          await invoke("decide_exception_request", {
            id: request.id,
            approve: false,
            minutes: 0,
          });
        } catch (e) {
          setExceptionStatus(fail("Menolak permintaan pengecualian", e));
        } finally {
          refreshExceptionRequests();
        }
      });
      li.textContent = label;
      if (canApproveExceptionRequest(request, blocked)) {
        const approve = document.createElement("button");
        approve.textContent = "Izinkan 15 mnt";
        approve.addEventListener("click", async () => {
          try {
            await invoke("decide_exception_request", {
              id: request.id,
              approve: true,
              minutes: 15,
            });
          } catch (e) {
            setExceptionStatus(fail("Menyetujui permintaan pengecualian", e));
          } finally {
            refreshExceptionRequests();
            refreshBlockedApps();
          }
        });
        li.append(approve);
      } else {
        const reason = document.createElement("span");
        reason.className = "hint";
        reason.textContent = TOTAL_BLOCK_REASON;
        li.append(reason);
      }
      li.append(reject);
      return li;
    }),
  );
}

async function refreshBlockedApps() {
  const packages = await invoke<string[]>("get_blocked_apps");
  const listEl = document.querySelector("#blocked-apps-list");
  if (!listEl) return;
  listEl.replaceChildren();
  listEl.append(
    ...packages.map((pkg) => {
      const li = document.createElement("li");
      const name = document.createElement("span");
      name.textContent = `${pkg} `;
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        await invokeSensitive("set_blocked_apps", { packages: packages.filter((p) => p !== pkg) });
        refreshBlockedApps();
      });
      li.append(name);
      if (canGrantException(pkg, packages)) {
        const allowBtn = document.createElement("button");
        allowBtn.textContent = "Izinkan 15 mnt";
        allowBtn.addEventListener("click", async () => {
          await invoke("grant_app_exception", { package: pkg, minutes: 15 });
          refreshBlockedApps();
        });
        li.append(allowBtn);
      } else {
        const reason = document.createElement("span");
        reason.className = "hint";
        reason.textContent = TOTAL_BLOCK_REASON;
        li.append(reason, " ");
      }
      li.append(removeBtn);
      return li;
    }),
  );
}

async function refreshBlockedDomains() {
  const domains = await invoke<string[]>("get_blocked_domains");
  const listEl = document.querySelector("#blocked-domains-list");
  if (!listEl) return;
  listEl.replaceChildren();
  listEl.append(
    ...domains.map((domain) => {
      const li = document.createElement("li");
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        await invokeSensitive("set_blocked_domains", { domains: domains.filter((d) => d !== domain) });
        refreshBlockedDomains();
      });
      li.textContent = `${domain} `;
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

function appIndex(apps: AppCatalogEntry[]): Map<string, AppCatalogEntry> {
  const index = new Map<string, AppCatalogEntry>();
  for (const app of apps) {
    for (const domain of app.domains) {
      const existing = index.get(domain);
      if (!existing || app.id < existing.id) index.set(domain, app);
    }
  }
  return index;
}

function appForDomain(
  domain: string,
  index: Map<string, AppCatalogEntry>,
): AppCatalogEntry | undefined {
  const host = domain.trim().toLowerCase().replace(/\.$/, "");
  if (!host) return undefined;
  let start = 0;
  while (start < host.length) {
    const hit = index.get(host.slice(start));
    if (hit) return hit;
    const dot = host.indexOf(".", start);
    if (dot < 0) return undefined;
    start = dot + 1;
  }
  return undefined;
}

function setAppStatus(text: string) {
  const el = document.querySelector("#app-catalog-status");
  if (el) el.textContent = text;
}

async function saveAppSelection(selection: AppSelection) {
  try {
    await invoke("set_app_selection", { selection });
  } catch (e) {
    setAppStatus(fail("Menyimpan pilihan aplikasi", e));
  }
  await refreshAppCatalog();
}

// Satu antrean tulis: klik cepat tidak saling menimpa, dan setiap perubahan
// dimulai dari state backend terbaru, bukan snapshot saat render.
let appSelectionQueue: Promise<void> = Promise.resolve();

function updateAppSelection(mutate: (current: AppSelection) => AppSelection): void {
  appSelectionQueue = appSelectionQueue
    .then(async () => {
      const current = await invoke<AppSelection>("get_app_selection");
      await saveAppSelection(mutate(current));
    })
    .catch((e: unknown) => setAppStatus(fail("Menyimpan pilihan aplikasi", e)));
}

async function refreshAppCatalog() {
  const [apps, custom, selection] = await Promise.all([
    invoke<AppCatalogEntry[]>("list_apps"),
    invoke<AppCatalogEntry[]>("list_custom_apps"),
    invoke<AppSelection>("get_app_selection"),
  ]);
  const customIds = new Set(custom.map((app) => app.id));
  const known = new Set(apps.map((app) => app.id));
  const unknown = selection.blocked_apps.filter((id) => !known.has(id));

  const categoryEl = document.querySelector("#app-category-toggles");
  if (categoryEl) {
    categoryEl.replaceChildren(
      ...APP_CATEGORIES.map((category) => {
        const label = document.createElement("label");
        const box = document.createElement("input");
        box.type = "checkbox";
        box.checked = selection.blocked_categories.includes(category);
        box.addEventListener("change", () => {
          updateAppSelection((current) => {
            const categories = new Set(current.blocked_categories);
            if (box.checked) categories.add(category);
            else categories.delete(category);
            return { ...current, blocked_categories: [...categories] };
          });
        });
        label.append(box, ` ${CATEGORY_LABELS[category] ?? category}`);
        return label;
      }),
    );
    const search = document.querySelector<HTMLInputElement>("#catalog-search");
    if (search) {
      search.oninput = () => {
        const query = search.value.trim().toLowerCase();
        categoryEl.querySelectorAll("label").forEach((label) => {
          label.hidden = query !== "" && !(label.textContent ?? "").toLowerCase().includes(query);
        });
        renderAppList();
      };
      const query = search.value.trim().toLowerCase();
      categoryEl.querySelectorAll("label").forEach((label) => {
        label.hidden = query !== "" && !(label.textContent ?? "").toLowerCase().includes(query);
      });
    }
  }
  renderAppList();

  function renderAppList() {
    const listEl = document.querySelector("#app-catalog-list");
    if (!listEl) return;
    const query = document.querySelector<HTMLInputElement>("#catalog-search")?.value ?? "";
    const groups = groupByCategory(filterApps(apps, query));
    const blocked = new Set(selection.blocked_apps);

    const renderApp = (app: AppCatalogEntry) => {
      const li = document.createElement("li");
      const label = document.createElement("label");
      const box = document.createElement("input");
      box.type = "checkbox";
      box.checked = blocked.has(app.id);
      box.addEventListener("change", () => {
        updateAppSelection((current) => {
          const ids = new Set(current.blocked_apps);
          if (box.checked) ids.add(app.id);
          else ids.delete(app.id);
          return { ...current, blocked_apps: [...ids] };
        });
      });
      label.append(box, ` ${app.name} (${app.category})`);
      li.append(label, " ", document.createTextNode(app.domains.join(", ")));
      if (customIds.has(app.id)) {
        const remove = document.createElement("button");
        remove.textContent = "Hapus";
        remove.addEventListener("click", async () => {
          if (!(await askConfirm(`Hapus aplikasi kustom ${app.name}?`))) return;
          try {
            await invoke("delete_custom_app", { id: app.id });
            await refreshAppCatalog();
          } catch (e) {
            setAppStatus(fail("Menghapus aplikasi kustom", e));
          }
        });
        li.append(" ", remove);
      }
      return li;
    };

    listEl.replaceChildren(
      ...groups.map(([category, entries]) => {
        const groupLi = document.createElement("li");
        groupLi.className = "catalog-group";
        const heading = document.createElement("h3");
        heading.textContent = categoryLabel(category);
        const all = document.createElement("input");
        all.type = "checkbox";
        const state = bulkState(blocked, entries);
        all.checked = state.checked;
        all.indeterminate = state.indeterminate;
        all.setAttribute("aria-label", `Pilih semua ${heading.textContent}`);
        all.addEventListener("change", () => {
          updateAppSelection((current) => ({
            ...current,
            blocked_apps: [...toggleAll(new Set(current.blocked_apps), entries, all.checked)],
          }));
        });
        const bulk = document.createElement("label");
        bulk.append(all, " Pilih semua");
        const items = document.createElement("ul");
        items.append(...entries.map(renderApp));
        groupLi.append(heading, bulk, items);
        return groupLi;
      }),
    );
  }

  const select = document.querySelector<HTMLSelectElement>("#custom-app-category");
  if (select && select.options.length === 0) {
    select.append(
      ...APP_CATEGORIES.map((category) => new Option(CATEGORY_LABELS[category] ?? category, category)),
    );
  }

  setAppStatus(unknown.length ? `ID aplikasi tidak dikenal: ${unknown.join(", ")}` : "");
}

const SKIP_REASONS = [
  "exception",
  "cosmetic",
  "regex",
  "wildcard",
  "options",
  "path",
  "ip_rule",
  "invalid_domain",
  "too_long",
  "other",
] as const;

function skipSummary(report: ImportReport): string {
  const skipped = report.skipped ?? {};
  const details = SKIP_REASONS.filter((reason) => (skipped[reason] ?? 0) > 0).map(
    (reason) => `${reason} ${skipped[reason]}`,
  );
  const exceptions = report.accepted_exception ?? 0;
  const accepted = report.accepted_block + exceptions;
  const total = Math.max(0, report.total_lines - accepted);
  const exceptionNote = exceptions > 0 ? ` (${exceptions} pengecualian)` : "";
  return `${accepted} diterima${exceptionNote}, ${total} dilewati${details.length ? ` (${details.join(", ")})` : ""}`;
}

function setFilterStatus(text: string) {
  const el = document.querySelector("#filter-status");
  if (el) el.textContent = text;
}

function renderFilterPreview(preview: FilterPreview | null) {
  const el = document.querySelector("#filter-preview");
  if (!el) return;
  if (!preview) {
    el.replaceChildren();
    return;
  }
  const lines = [
    `${skipSummary(preview.report)} · ${preview.blocked} domain unik · ${preview.size} byte`,
  ];
  if (preview.duplicate_of) {
    lines.push(`Sudah diimpor sebagai ${preview.duplicate_of}. Impor akan menanyakan penggantian.`);
  }
  for (const sample of (preview.report.samples ?? []).slice(0, 20)) {
    lines.push(`line ${sample.line} [${sample.reason}] ${sample.excerpt}`);
  }
  const pre = document.createElement("pre");
  pre.textContent = lines.join("\n");
  el.replaceChildren(pre);
}

async function refreshFilterSubscriptions() {
  const [subscriptions, payloadSize] = await Promise.all([
    invoke<FilterSubscription[]>("list_filter_subscriptions"),
    invoke<number>("rules_payload_size"),
  ]);
  const listEl = document.querySelector("#filter-list");
  if (listEl) {
    listEl.replaceChildren(
      ...subscriptions.map((sub) => {
        const li = document.createElement("li");
        const box = document.createElement("input");
        box.type = "checkbox";
        box.checked = sub.enabled;
        box.addEventListener("change", async () => {
          try {
            await invoke("set_filter_subscription_enabled", { id: sub.id, enabled: box.checked });
          } catch (e) {
            setFilterStatus(fail("Mengubah daftar filter", e));
          }
          await refreshFilterSubscriptions();
        });
        const remove = document.createElement("button");
        remove.textContent = "Hapus";
        remove.addEventListener("click", async () => {
          if (!(await askConfirm(`Hapus daftar filter ${sub.name}?`))) return;
          try {
            await invoke("delete_filter_subscription", { id: sub.id });
          } catch (e) {
            setFilterStatus(fail("Menghapus daftar filter", e));
          }
          await refreshFilterSubscriptions();
        });
        li.append(
          box,
          ` ${sub.name} (${sub.id}) · ${sub.blocked.length} domains · ${skipSummary(sub.report)} · ${sub.source_label} `,
          remove,
        );
        return li;
      }),
    );
  }
  const sizeEl = document.querySelector("#rules-size");
  if (sizeEl) {
    sizeEl.textContent =
      payloadSize > 1024 * 1024
        ? `Ukuran aturan ${(payloadSize / (1024 * 1024)).toFixed(1)} MiB.`
        : "";
  }
}

interface CallRules {
  blocked: string[];
  allowed: string[];
  allowed_only: boolean;
}

/** The number as typed, or null if it isn't one: digits, spaces, + ( ) - only, and at least 3 digits. */
function phoneNumber(raw: string): string | null {
  const n = raw.trim().replace(/\s+/g, " ");
  return /^[+\d\s()-]+$/.test(n) && (n.match(/\d/g)?.length ?? 0) >= 3 ? n : null;
}

async function saveCallRules(rules: CallRules) {
  await invoke("set_call_rules", { rules });
  refreshCallRules();
}

function renderNumbers(selector: string, numbers: string[], remove: (n: string) => void) {
  const listEl = document.querySelector(selector);
  if (!listEl) return;
  listEl.replaceChildren(
    ...numbers.map((n) => {
      const li = document.createElement("li");
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        if (!(await askConfirm(`Hapus nomor ${n}?`))) return;
        await remove(n);
      });
      li.textContent = `${n} `;
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

async function refreshCallRules() {
  const rules = await invoke<CallRules>("get_call_rules");
  renderNumbers("#call-blocked-list", rules.blocked, (n) =>
    saveCallRules({ ...rules, blocked: rules.blocked.filter((b) => b !== n) }),
  );
  renderNumbers("#call-allowed-list", rules.allowed, (n) =>
    saveCallRules({ ...rules, allowed: rules.allowed.filter((a) => a !== n) }),
  );
  const mode = document.querySelector<HTMLInputElement>(
    `input[name="call-mode"][value="${rules.allowed_only ? "allow" : "block"}"]`,
  );
  if (mode) mode.checked = true;
  const warning = document.querySelector<HTMLElement>("#call-allowed-warning");
  if (warning) warning.hidden = !(rules.allowed_only && rules.allowed.length === 0);
  const hint = document.querySelector("#call-mode-hint");
  if (hint) {
    hint.textContent = rules.allowed_only
      ? rules.allowed.length === 0
        ? "Semua panggilan masuk akan ditolak."
        : "Hanya nomor di daftar izinkan yang boleh menelepon."
      : "Nomor di daftar blokir ditolak; nomor lain boleh menelepon.";
  }
}

interface DowntimeSchedule {
  active: boolean;
  days: string[];
  start_minute: number;
  end_minute: number;
}

const WEEKDAY_NAMES: Record<string, string> = {
  mon: "Sen",
  tue: "Sel",
  wed: "Rab",
  thu: "Kam",
  fri: "Jum",
  sat: "Sab",
  sun: "Min",
};

function minutesOf(value: string): number | null {
  const match = /^(\d{2}):(\d{2})$/.exec(value);
  if (!match) return null;
  const hours = Number(match[1]);
  const minutes = Number(match[2]);
  return hours <= 23 && minutes <= 59 ? hours * 60 + minutes : null;
}

function minuteLabel(minute: number): string {
  return `${String(Math.floor(minute / 60)).padStart(2, "0")}:${String(minute % 60).padStart(2, "0")}`;
}

async function saveDowntime(downtime: DowntimeSchedule[]) {
  try {
    await invoke("set_downtime", { downtime });
  } catch (e) {
    await notify(fail("Menyimpan jam blokir", e));
  }
  refreshDowntime();
}

async function refreshDowntime() {
  const downtime = await invoke<DowntimeSchedule[]>("get_downtime");
  const listEl = document.querySelector("#downtime-list");
  if (!listEl) return;
  listEl.replaceChildren(
    ...downtime.map((schedule, index) => {
      const li = document.createElement("li");
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        if (!(await askConfirm("Hapus jadwal jam blokir ini?"))) return;
        await saveDowntime(downtime.filter((_, i) => i !== index));
      });
      const days = schedule.days.map((d) => WEEKDAY_NAMES[d] ?? d).join(", ") || "Tanpa hari";
      const state = schedule.active ? "" : " (nonaktif)";
      li.textContent = `${days} ${minuteLabel(schedule.start_minute)}-${minuteLabel(schedule.end_minute)}${state} `;
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

interface FocusStatus {
  active: boolean;
  started_at_ms: number;
  ends_at_ms: number;
  remaining_ms: number;
  blocked_packages: string[];
  status: string;
}

async function refreshFocus() {
  const select = document.querySelector<HTMLSelectElement>("#focus-device");
  const status = document.querySelector("#focus-status");
  if (!select) return;
  const current = select.value;
  const options = pairedDevices.map((device) => {
    const option = document.createElement("option");
    option.value = device.token;
    option.textContent = device.device_name;
    option.setAttribute("translate", "no");
    return option;
  });
  // keadaan kosong: tampilkan teks, bukan select tanpa isi
  if (options.length === 0) {
    const none = new Option("Belum ada perangkat", "", true, true);
    none.disabled = true;
    options.push(none);
  }
  select.replaceChildren(...options);
  if (current && pairedDevices.some((device) => device.token === current)) select.value = current;
  if (!select.value) {
    if (status) status.textContent = "Belum ada perangkat terpasang.";
    return;
  }
  try {
    const session = await invoke<FocusStatus | null>("get_focus_session", { token: select.value });
    if (!status) return;
    if (!session) status.textContent = "Tidak ada sesi fokus.";
    else if (session.active) status.textContent = `Berjalan, sisa ${remainingLabel(session.remaining_ms)}.`;
    else status.textContent = "Sesi terakhir sudah selesai.";
  } catch (e) {
    if (status) status.textContent = fail("Membaca mode fokus", e);
  }
}

async function startFocus() {
  const select = document.querySelector<HTMLSelectElement>("#focus-device");
  const minutesEl = document.querySelector<HTMLInputElement>("#focus-minutes");
  const appsEl = document.querySelector<HTMLInputElement>("#focus-apps");
  const status = document.querySelector("#focus-status");
  const minutes = Number(minutesEl?.value ?? 0);
  const packages = parsePackages(appsEl?.value ?? "");
  if (!select?.value) {
    if (status) status.textContent = "Pilih perangkat dulu.";
    return;
  }
  if (!validMinutes(minutes)) {
    if (status) status.textContent = "Durasi harus 5 sampai 120 menit.";
    return;
  }
  if (packages.length === 0) {
    if (status) status.textContent = "Isi minimal satu aplikasi.";
    return;
  }
  try {
    await invokeSensitive("start_focus_session", { token: select.value, minutes, packages });
    await refreshFocus();
  } catch (e) {
    if (status) status.textContent = fail("Memulai mode fokus", e);
  }
}

async function stopFocus() {
  const select = document.querySelector<HTMLSelectElement>("#focus-device");
  const status = document.querySelector("#focus-status");
  if (!select?.value) {
    if (status) status.textContent = "Pilih perangkat dulu.";
    return;
  }
  try {
    await invokeSensitive("stop_focus_session", { token: select.value });
    await refreshFocus();
  } catch (e) {
    if (status) status.textContent = fail("Menghentikan mode fokus", e);
  }
}

async function saveAlwaysAllowed(packages: string[]) {
  await invoke("set_always_allowed", { packages });
  refreshAlwaysAllowed();
}

async function refreshAlwaysAllowed() {
  const packages = await invoke<string[]>("get_always_allowed");
  const listEl = document.querySelector("#always-allowed-list");
  if (!listEl) return;
  listEl.replaceChildren(
    ...packages.map((pkg) => {
      const li = document.createElement("li");
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        if (!(await askConfirm(`Hapus ${pkg} dari daftar selalu diizinkan?`))) return;
        await saveAlwaysAllowed(packages.filter((p) => p !== pkg));
      });
      li.textContent = `${pkg} `;
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

async function refreshKeywords() {
  const keywords = await invoke<string[]>("get_keywords");
  const listEl = document.querySelector("#keywords-list");
  if (!listEl) return;
  listEl.replaceChildren();
  listEl.append(
    ...keywords.map((keyword) => {
      const li = document.createElement("li");
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        if (!(await askConfirm(`Hapus kata kunci ${keyword}?`))) return;
        await invoke("set_keywords", { keywords: keywords.filter((k) => k !== keyword) });
        refreshKeywords();
      });
      li.textContent = `${keyword} `;
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

function describeKeywordAlert(a: KeywordAlert, who: string): string {
  const word = `"${a.keyword}"`;
  const what = (() => {
    switch (a.kind) {
      case "typed":
        return `typed ${word} in ${a.app}`;
      case "seen":
        return `saw ${word} in ${a.app}`;
      case "sms-received":
        return `menerima SMS dengan ${word} dari ${a.address}`;
      case "sms-sent":
        return `mengirim SMS dengan ${word} ke ${a.address}`;
      default:
        return `${word} (${a.kind})`;
    }
  })();
  return `${formatDateTime(a.time_ms, uiLanguage)}: ${who} ${what}`;
}

async function refreshKeywordAlerts() {
  const [alerts, devices] = await Promise.all([
    invoke<KeywordAlert[]>("get_keyword_alerts"),
    invoke<PairedDevice[]>("list_paired_devices"),
  ]);
  const listEl = document.querySelector("#keyword-alerts-list");
  if (!listEl) return;
  listEl.replaceChildren();
  const names = new Map(devices.map((d) => [d.token, d.device_name]));
  const recent = alerts.slice(0, MAX_EVENTS_SHOWN); // stored newest first
  const lines =
    recent.length === 0
      ? ["Belum ada peringatan kata kunci"]
      : recent.map((a) => describeKeywordAlert(a, names.get(a.token) ?? "perangkat tidak terpasang"));
  listEl.append(
    ...lines.map((line) => {
      const li = document.createElement("li");
      li.textContent = line;
      if (recent.length === 0) li.className = "empty";
      return li;
    }),
  );
}

async function refreshTimeLimits() {
  const limits = await invoke<Record<string, number>>("get_time_limits");
  const listEl = document.querySelector("#time-limits-list");
  if (!listEl) return;
  listEl.replaceChildren();
  listEl.append(
    ...Object.entries(limits).map(([pkg, minutes]) => {
      const li = document.createElement("li");
      li.textContent = `${pkg}: ${minutes} mnt/hari `;
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        if (!(await askConfirm(`Hapus batas waktu ${pkg}?`))) return;
        const current = await invoke<Record<string, number>>("get_time_limits");
        delete current[pkg];
        // A failed save leaves the limit listed: the refresh shows what the phone gets.
        await invoke("set_time_limits", { limits: current }).finally(refreshTimeLimits);
      });
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

async function refreshZones() {
  const zones = await invoke<Zone[]>("get_zones");
  const listEl = document.querySelector("#zones-list");
  if (!listEl) return;
  listEl.replaceChildren();
  listEl.append(
    ...zones.map((zone) => {
      const li = document.createElement("li");
      li.textContent = `${zone.name}: ${zone.lat.toFixed(COORD_DECIMALS)}, ${zone.lon.toFixed(COORD_DECIMALS)}, radius ${zone.radius_m} m `;
      const removeBtn = document.createElement("button");
      removeBtn.textContent = "Hapus";
      removeBtn.addEventListener("click", async () => {
        if (!(await askConfirm(`Hapus zona ${zone.name}?`))) return;
        await invoke("set_zones", { zones: zones.filter((z) => z.name !== zone.name) });
        refreshZones();
      });
      li.appendChild(removeBtn);
      return li;
    }),
  );
}

async function refreshGeofenceEvents() {
  const [events, devices] = await Promise.all([
    invoke<GeofenceEvent[]>("get_geofence_events"),
    invoke<PairedDevice[]>("list_paired_devices"),
  ]);
  const listEl = document.querySelector("#geofence-events-list");
  if (!listEl) return;
  listEl.replaceChildren();
  const names = new Map(devices.map((d) => [d.token, d.device_name]));
  const recent = events.slice(-MAX_EVENTS_SHOWN).reverse(); // newest first
  if (recent.length === 0) {
    const li = document.createElement("li");
    li.textContent = "Belum ada peristiwa zona";
    li.className = "empty";
    listEl.appendChild(li);
    return;
  }
  listEl.append(
    ...recent.map((e) => {
      const li = document.createElement("li");
      const when = formatDateTime(e.timestamp * MS_PER_SECOND, uiLanguage) + impossibleTime(e.timestamp * MS_PER_SECOND);
      const who = names.get(e.token) ?? "perangkat tidak terpasang";
      li.textContent = `${when}: ${who} ${e.entered ? "masuk" : "keluar"} ${e.zone}`;
      return li;
    }),
  );
}

const MINUTES_PER_HOUR = 60;
const MAX_REPORT_APPS = 12;

type WeeklyUsage = Record<string, number>;

function formatHm(ms: number): string {
  const min = Math.round(ms / MS_PER_MINUTE);
  const h = Math.floor(min / MINUTES_PER_HOUR);
  const m = min % MINUTES_PER_HOUR;
  return h > 0 ? `${h}h ${m}m` : `${m}m`;
}

function renderDeviceReport(name: string, weekly: WeeklyUsage): HTMLElement[] {
  const heading = document.createElement("h3");
  heading.textContent = name;
  const apps = Object.entries(weekly)
    .sort((a, b) => b[1] - a[1])
    .slice(0, MAX_REPORT_APPS);
  if (apps.length === 0) {
    const empty = document.createElement("p");
    empty.textContent = "Belum ada aktivitas tercatat";
    return [heading, empty];
  }
  const list = document.createElement("ul");
  list.append(
    ...apps.map(([pkg, ms]) => {
      const li = document.createElement("li");
      li.textContent = `${pkg}: ${formatHm(ms)}`;
      return li;
    }),
  );
  return [heading, list];
}

/** Fills `selector` with one rendered block per paired device, or a placeholder. */
async function renderPerDevice(selector: string, render: (d: PairedDevice) => Promise<HTMLElement[]>) {
  const container = document.querySelector(selector);
  if (!container) return;
  const devices = await invoke<PairedDevice[]>("list_paired_devices");
  const blocks = await Promise.all(devices.map(render));
  container.replaceChildren();
  if (devices.length === 0) {
    const empty = document.createElement("p");
    empty.textContent = "Belum ada perangkat terpasang";
    container.appendChild(empty);
    return;
  }
  container.append(...blocks.flat());
}

async function refreshSos() {
  const [alerts, devices] = await Promise.all([
    invoke<SosAlert[]>("get_sos_alerts"),
    invoke<PairedDevice[]>("list_paired_devices"),
  ]);
  const banner = document.querySelector<HTMLElement>("#sos-banner");
  const listEl = document.querySelector("#sos-list");
  if (!banner || !listEl) return;
  banner.hidden = alerts.length === 0;
  const names = new Map(devices.map((d) => [d.token, d.device_name]));
  listEl.replaceChildren(
    ...alerts.map((alert) => {
      const li = document.createElement("li");
      const when = formatDateTime(alert.time, uiLanguage) + impossibleTime(alert.time);
      const where =
        alert.lat !== null && alert.lon !== null
          ? ` at ${alert.lat.toFixed(COORD_DECIMALS)}, ${alert.lon.toFixed(COORD_DECIMALS)}`
          : "";
      li.textContent = `${when}: ${names.get(alert.token) ?? "perangkat tidak terpasang"}${where} `;
      const dismissBtn = document.createElement("button");
      dismissBtn.textContent = "Tutup";
      dismissBtn.setAttribute(
        "aria-label",
        `Tutup SOS dari ${names.get(alert.token) ?? "perangkat tidak terpasang"} pada ${when}`,
      );
      dismissBtn.addEventListener("click", async () => {
        await invoke("dismiss_sos", { id: alert.id });
        refreshSos();
      });
      li.appendChild(dismissBtn);
      return li;
    }),
  );
  setSummarySos(alerts.length);
  const dismissAll = document.querySelector<HTMLButtonElement>("#sos-dismiss-all");
  if (dismissAll) {
    dismissAll.hidden = alerts.length === 0;
    dismissAll.onclick = async () => {
      if (!(await askConfirm("Tutup semua peringatan SOS? Peringatan tidak muncul lagi."))) return;
      for (const alert of alerts) await invoke("dismiss_sos", { id: alert.id });
      refreshSos();
    };
  }
}

function setSummarySos(count: number) {
  const value = document.querySelector("#summary-sos");
  const card = value?.closest(".status-card");
  if (value) value.textContent = count === 0 ? "Tidak ada" : `SOS aktif (${count})`;
  card?.classList.toggle("is-alert", count > 0);
}

async function refreshSummary() {
  const set = (selector: string, text: string) => {
    const el = document.querySelector(selector);
    if (el) el.textContent = text;
  };
  try {
    const [devices, statuses, requests] = await Promise.all([
      invoke<PairedDevice[]>("list_paired_devices"),
      invoke<DeviceStatus[]>("list_device_status"),
      invoke<{ id: string }[]>("get_exception_requests"),
    ]);
    const issues = statuses.flatMap((status) => {
      const found: string[] = [];
      if (status.accessibility_on === false) found.push("aksesibilitas");
      if (status.location_status === "no_permission" || status.location_status === "disabled") found.push("lokasi");
      if (status.web_status === "paused_other_vpn") found.push("filter web");
      if ((status.enforcement_failures ?? []).length > 0) found.push("penegakan");
      if (Date.now() / MS_PER_SECOND - status.timestamp > 120) found.push("offline");
      return found;
    });
    const perDevice = statuses.map((status) => {
      const name = devices.find((device) => device.token === status.token)?.device_name ?? "Perangkat";
      return `${name} ${formatDuration(status.usage_today_ms ?? 0)}`;
    });
    set("#summary-devices", devices.length === 0 ? "Belum ada" : `${devices.length} terpasang`);
    set("#summary-usage", perDevice.length === 0 ? "0m" : perDevice.join(" · "));
    set("#summary-exceptions", String(requests.length));
    set("#summary-agent", issues.length === 0 ? "OK" : `${issues.length} masalah`);
  } catch {
    for (const id of ["#summary-devices", "#summary-usage", "#summary-exceptions", "#summary-agent"]) {
      set(id, "tidak tersedia");
    }
  }
}

async function refreshEmergencyContact() {
  const input = document.querySelector<HTMLInputElement>("#emergency-contact");
  if (!input || document.activeElement === input) return;
  input.value = await invoke<string>("get_emergency_contact");
}

async function refreshNotifications() {
  const [entries, apps] = await Promise.all([
    invoke<NotificationEntry[]>("get_notifications"),
    invoke<AppCatalogEntry[]>("list_apps"),
  ]);
  const names = new Map(apps.map((app) => [app.id, app.name]));
  const listEl = document.querySelector("#notification-list");
  if (!listEl) return;
  listEl.replaceChildren(
    ...entries.slice(0, 100).map((entry) => {
      const li = document.createElement("li");
      const when = formatDateTime(entry.time, uiLanguage);
      li.textContent = `${when}: ${names.get(entry.package) ?? entry.package} ×${entry.count}${entry.muted ? " (dibisukan)" : ""}`;
      if (contentAccessActive && entry.token) {
        const button = document.createElement("button");
        button.textContent = "Minta isi";
        button.addEventListener("click", () =>
          requestContent(entry.token, "notification", `ntf:${entry.package}:${entry.time}`),
        );
        li.append(" ", button);
      }
      return li;
    }),
  );
}

/** Waktu record bisa mustahil bila jam perangkat salah: tandai, jangan diamkan. */
function impossibleTime(ms: number): string {
  if (!Number.isFinite(ms) || ms <= 0 || ms > Date.now()) return " waktu tidak valid";
  return "";
}

async function refreshDomainHistory() {
  const [entries, devices, apps] = await Promise.all([
    invoke<DomainEntry[]>("list_domain_history"),
    invoke<PairedDevice[]>("list_paired_devices"),
    invoke<AppCatalogEntry[]>("list_apps"),
  ]);
  const listEl = document.querySelector("#domain-history-list");
  if (!listEl) return;
  const names = new Map(devices.map((d) => [d.token, d.device_name]));
  const appByDomain = appIndex(apps);
  listEl.replaceChildren(
    ...entries.slice(0, 100).map((entry) => {
      const li = document.createElement("li");
      const when = formatDateTime(entry.time, uiLanguage) + impossibleTime(entry.time);
      const app = appForDomain(entry.domain, appByDomain);
      const appLabel = app ? ` [${app.name}]` : "";
      li.textContent = `${when}: ${names.get(entry.token) ?? "perangkat tidak terpasang"}, ${entry.domain}${appLabel} ×${entry.count} `;
      const deleteBtn = document.createElement("button");
      deleteBtn.textContent = "Hapus";
      deleteBtn.addEventListener("click", async () => {
        if (!(await askConfirm(`Hapus riwayat ${entry.domain}?`))) return;
        await invoke("delete_domain_entry", { id: entry.id });
        refreshDomainHistory();
  refreshNotifications();
      });
      li.appendChild(deleteBtn);
      return li;
    }),
  );
}

async function clearDomainHistory() {
  if (!(await askConfirm("Hapus riwayat web semua ponsel terpasang?"))) return;
  const devices = await invoke<PairedDevice[]>("list_paired_devices");
  for (const d of devices) await invoke("clear_domain_history", { token: d.token });
  await refreshDomainHistory();
}

async function runBackup(importing: boolean) {
  const passphrase = document.querySelector<HTMLInputElement>("#backup-passphrase")?.value ?? "";
  const status = document.querySelector("#backup-status");
  if (!passphrase) {
    if (status) status.textContent = "frasa sandi wajib diisi";
    return;
  }
  const filters = [{ name: "Cadangan Pagari", extensions: ["opg"] }];
  const path = importing
    ? await openFile({ multiple: false, directory: false, filters })
    : await saveFile({ defaultPath: "pagari-backup.opg", filters });
  if (typeof path !== "string") return;
  try {
    if (importing) {
      const report = await invoke("import_state", { path, passphrase });
      if (status) status.textContent = `diimpor: ${JSON.stringify(report)}`;
      await refreshAll();
    } else {
      await invoke("export_state", { path, passphrase });
      if (status) status.textContent = "diekspor";
    }
  } catch (e) {
    if (status) status.textContent = fail(importing ? "Mengimpor data" : "Mengekspor data", e);
  }
}

async function refreshWeeklyReport() {
  await renderPerDevice("#weekly-report", (d) =>
    invoke<WeeklyUsage>("get_weekly_report", { token: d.token }).then((weekly) =>
      renderDeviceReport(d.device_name, weekly),
    ),
  );
}

const SECONDS_PER_MINUTE = 60;

function describeCall(c: CallEntry): string {
  const who = c.name ? `${c.name} ${c.number}` : c.number || "nomor tak dikenal";
  const minutes = Math.floor(c.duration_s / SECONDS_PER_MINUTE);
  const length = c.duration_s > 0 ? `, ${minutes}m ${c.duration_s % SECONDS_PER_MINUTE}s` : "";
  return `${formatDateTime(c.time_ms, uiLanguage)}: ${c.kind} ${who}${length}`;
}

function describeSms(s: SmsEntry): string {
  const direction = s.kind === "sent" ? "ke" : "dari";
  const blocked = s.blocked ? " (nomor diblokir)" : "";
  return `${formatDateTime(s.time_ms, uiLanguage)}: ${s.kind} ${direction} ${s.address}${blocked}`;
}

/** Collapsed by default, so a long log or contact list doesn't bury the page. */
function detailsList(title: string, lines: string[]): HTMLElement {
  const details = document.createElement("details");
  const summary = document.createElement("summary");
  summary.textContent = `${title} (${lines.length})`;
  const list = document.createElement("ul");
  list.append(
    ...lines.map((line) => {
      const li = document.createElement("li");
      li.textContent = line;
      return li;
    }),
  );
  details.append(summary, list);
  return details;
}

function smsList(sms: SmsEntry[], token: string): HTMLElement {
  const details = document.createElement("details");
  const summary = document.createElement("summary");
  summary.textContent = `SMS (${sms.length})`;
  const list = document.createElement("ul");
  for (const s of sms) {
    const li = document.createElement("li");
    li.textContent = describeSms(s);
    if (contentAccessActive && s.id) {
      const button = document.createElement("button");
      button.textContent = "Minta isi";
      button.addEventListener("click", () => requestContent(token, "sms", `sms:${s.id}`));
      li.append(" ", button);
    }
    list.append(li);
  }
  details.append(summary, list);
  return details;
}

function renderComms(name: string, comms: Comms, token: string): HTMLElement[] {
  const heading = document.createElement("h3");
  heading.textContent = name;
  return [
    heading,
    detailsList("Panggilan", comms.calls.map(describeCall)),
    smsList(comms.sms, token),
    detailsList("Kontak", comms.contacts.map((c) => `${c.name}: ${c.number}`)),
    detailsList(
      "Upaya diblokir",
      comms.blocked_attempts.map(
        (a) =>
          `${formatDateTime(a.time_ms, uiLanguage)}: ${a.kind} ${a.number} (${a.action === "blocked" ? "diblokir" : "tidak dapat diblokir"})`,
      ),
    ),
  ];
}

async function refreshComms() {
  await renderPerDevice("#comms-report", (d) =>
    invoke<Comms>("get_comms", { token: d.token }).then((comms) => renderComms(d.device_name, comms, d.token)),
  );
}

let refreshInFlight = false;

const REFRESH_SECTIONS: Record<string, Array<() => Promise<unknown>>> = {
  connection: [refreshPairingInfo],
  status: [
    refreshDeviceList,
    refreshSummary,
    refreshSos,
    refreshEmergencyContact,
    refreshGlobalDeviceFilter,
  ],
  queue: [refreshExceptionRequests, refreshNotifications, refreshComms],
  rules: [
    refreshBlockedApps,
    refreshBlockedDomains,
    refreshAppCatalog,
    refreshFilterSubscriptions,
    refreshKeywords,
    refreshCallRules,
    refreshDowntime,
    refreshFocus,
    refreshAlwaysAllowed,
    refreshTimeLimits,
    refreshZones,
    refreshSilentMode,
  ],
  activity: [
    refreshAuditLog,
    refreshLocationMap,
    refreshReport,
    refreshChatEvidence,
    refreshContentAccess,
    refreshRemoteConsent,
    refreshKeywordAlerts,
    refreshGeofenceEvents,
    refreshDomainHistory,
    refreshWeeklyReport,
  ],
  settings: [refreshCapabilities],
};

const SECTION_LABELS: Record<string, string> = {
  connection: "Koneksi",
  status: "Perangkat",
  queue: "Permintaan",
  rules: "Aturan",
  activity: "Aktivitas",
  settings: "Pengaturan",
};

/** One inline error line with a retry button per group, created on first use. */
function sectionErrorLine(section: string): HTMLElement | null {
  const group = document.querySelector(`#group-${section}`);
  if (!group) return null;
  const existing = group.querySelector<HTMLElement>(":scope > .section-error");
  if (existing) return existing;
  const line = document.createElement("p");
  line.className = "section-error";
  line.setAttribute("role", "alert");
  line.hidden = true;
  const text = document.createElement("span");
  text.className = "section-error-text";
  const retry = document.createElement("button");
  retry.type = "button";
  retry.textContent = "Coba lagi";
  retry.addEventListener("click", () => {
    line.hidden = true;
    void refreshSection(section);
  });
  line.append(text, " ", retry);
  group.querySelector("summary")?.after(line);
  return line;
}

async function refreshSection(section: string) {
  const runs = REFRESH_SECTIONS[section] ?? [];
  const failures = new Set<string>();
  await Promise.allSettled(
    runs.map(async (run) => {
      try {
        await run();
      } catch (e) {
        failures.add(fail(`Memuat ${SECTION_LABELS[section] ?? section}`, e));
      }
    }),
  );
  const stamp = document.querySelector(`[data-stamp="${section}"]`);
  if (stamp) stamp.textContent = formatTime(new Date(), uiLanguage);
  const line = sectionErrorLine(section);
  if (!line) return;
  line.hidden = failures.size === 0;
  const text = line.querySelector(".section-error-text");
  if (text) text.textContent = [...failures].join(" ");
}

async function refreshAll() {
  if (refreshInFlight) return;
  refreshInFlight = true;
  try {
    await Promise.allSettled(Object.keys(REFRESH_SECTIONS).map((section) => refreshSection(section)));
    byId("last-updated").textContent = `Diperbarui ${formatTime(new Date(), uiLanguage)}`;
  } finally {
    refreshInFlight = false;
  }
}

// A change the dashboard could not save is refused there and stays out of force:
// say so, whichever form it came from, instead of failing silently.
window.addEventListener("unhandledrejection", (e) => {
  byId("save-error-text").textContent = `Operasi gagal: ${String(e.reason)}`;
  byId("save-error").hidden = false;
});

function setupWizards(): void {
  for (const wizard of document.querySelectorAll<HTMLElement>("[data-wizard]")) {
    const dots = [...wizard.querySelectorAll<HTMLButtonElement>("[data-wizard-dot]")];
    const panels = [...wizard.querySelectorAll<HTMLElement>("[data-wizard-panel]")];
    if (panels.length === 0) continue;
    const prev = wizard.querySelector<HTMLButtonElement>("[data-wizard-prev]");
    const next = wizard.querySelector<HTMLButtonElement>("[data-wizard-next]");
    let current = 0;
    const show = (index: number): void => {
      current = clampStep(index, panels.length);
      dots.forEach((dot, i) => {
        const state = stepState(i, current);
        dot.classList.toggle("is-active", state === "active");
        dot.classList.toggle("is-done", state === "done");
        if (state === "active") dot.setAttribute("aria-current", "step");
        else dot.removeAttribute("aria-current");
      });
      panels.forEach((panel, i) => {
        panel.hidden = i !== current;
      });
      if (prev) {
        const atStart = current === 0;
        const hadFocus = document.activeElement === prev;
        prev.disabled = atStart;
        if (atStart && hadFocus) dots[0]?.focus();
      }
      if (next) {
        const atEnd = current === panels.length - 1;
        const hadFocus = document.activeElement === next;
        next.hidden = atEnd;
        if (atEnd && hadFocus) dots[current]?.focus();
      }
    };
    dots.forEach((dot, i) => dot.addEventListener("click", () => show(i)));
    prev?.addEventListener("click", () => show(current - 1));
    next?.addEventListener("click", () => show(current + 1));
    show(0);
  }
}

function setupPreferences(): void {
  const dialog = byId<HTMLDialogElement>("preferences-dialog");
  const settingsButton = byId<HTMLButtonElement>("settings-btn");
  const tabs = Array.from(dialog.querySelectorAll<HTMLButtonElement>(".prefs-tab"));
  const panels = Array.from(dialog.querySelectorAll<HTMLElement>(".prefs-panel"));
  const openTab = (name: string): void => {
    for (const tab of tabs) {
      const active = tab.dataset.prefsTab === name;
      tab.setAttribute("aria-selected", String(active));
      tab.classList.toggle("is-active", active);
      tab.tabIndex = active ? 0 : -1;
    }
    for (const panel of panels) panel.hidden = panel.dataset.prefsPanel !== name;
    const title = panels.find((panel) => !panel.hidden)?.querySelector("h2");
    if (title?.id) dialog.setAttribute("aria-labelledby", title.id);
  };
  const open = (name: string): void => {
    openTab(name);
    if (!dialog.open) dialog.showModal();
  };
  settingsButton.addEventListener("click", () => open("settings"));
  document.querySelector<HTMLButtonElement>("#hero-help-btn")?.addEventListener("click", () => open("about"));
  for (const [index, tab] of tabs.entries()) {
    tab.addEventListener("click", () => openTab(tab.dataset.prefsTab ?? "settings"));
    tab.addEventListener("keydown", (event) => {
      if (!["ArrowUp", "ArrowDown", "Home", "End"].includes(event.key)) return;
      event.preventDefault();
      const next =
        event.key === "Home"
          ? 0
          : event.key === "End"
            ? tabs.length - 1
            : (index + (event.key === "ArrowUp" ? -1 : 1) + tabs.length) % tabs.length;
      const target = tabs[next];
      target.focus();
      openTab(target.dataset.prefsTab ?? "settings");
    });
  }
  for (const button of dialog.querySelectorAll<HTMLButtonElement>("[data-prefs-close]")) {
    button.addEventListener("click", () => dialog.close());
  }
  // A click on the backdrop is dispatched to the dialog element itself.
  dialog.addEventListener("click", (event) => {
    if (event.target === dialog) dialog.close();
  });
}

window.addEventListener("DOMContentLoaded", () => {
  setupPreferences();
  setupWizards();
  byId("save-error-close").addEventListener("click", () => {
    byId("save-error").hidden = true;
  });
  byId("save-error-retry").addEventListener("click", () => {
    byId("save-error").hidden = true;
    void refreshAll();
  });
  document.querySelector("#lock-reveal")?.addEventListener("change", (e) => {
    const show = (e.target as HTMLInputElement).checked;
    byId<HTMLInputElement>("lock-passphrase").type = show ? "text" : "password";
    byId<HTMLInputElement>("lock-confirm").type = show ? "text" : "password";
  });
  byId<HTMLInputElement>("lock-passphrase").addEventListener("keyup", (e) => {
    byId("lock-caps").hidden = !(e as KeyboardEvent).getModifierState?.("CapsLock");
  });
  showLockScreen();
  byId<HTMLFormElement>("lock-form").addEventListener("submit", submitLockForm);
  byId("lock-btn").addEventListener("click", lockNow);
  byId("passphrase-change-btn").addEventListener("click", changePassphrase);
  byId("recovery-create-btn").addEventListener("click", createRecoveryCode);
  byId("lock-recovery-btn").addEventListener("click", recoverDashboard);
  document.querySelector("#passphrase-reveal")?.addEventListener("change", (e) => {
    const show = (e.target as HTMLInputElement).checked;
    for (const id of ["passphrase-current", "passphrase-new", "passphrase-repeat"]) {
      byId<HTMLInputElement>(id).type = show ? "text" : "password";
    }
  });
  document.querySelector("#audit-filter")?.addEventListener("input", renderAuditLog);
  for (const name of ACTIVITY_EVENTS) document.addEventListener(name, resetIdleTimer, { passive: true });
  document.querySelector("#refresh-btn")?.addEventListener("click", async (e) => {
    const button = e.currentTarget as HTMLButtonElement;
    button.disabled = true;
    try {
      await refreshAll();
    } finally {
      button.disabled = false;
    }
  });
  document.querySelectorAll<HTMLAnchorElement>(".section-index a").forEach((link) => {
    link.addEventListener("click", () => {
      const target = document.querySelector<HTMLDetailsElement>(link.getAttribute("href") ?? "");
      if (target) target.open = true;
      document.querySelectorAll<HTMLAnchorElement>(".section-index a").forEach((a) => {
        const active = a === link;
        a.classList.toggle("active", active);
        if (active) a.setAttribute("aria-current", "location");
        else a.removeAttribute("aria-current");
      });
    });
  });
  document.querySelectorAll<HTMLButtonElement>(".status-card[data-target]").forEach((card) => {
    card.addEventListener("click", () => {
      const group = document.getElementById(card.dataset.target ?? "");
      if (group instanceof HTMLDetailsElement) group.open = true;
      group?.scrollIntoView({ behavior: "smooth", block: "start" });
    });
  });
  document.querySelector("#remote-save")?.addEventListener("click", saveRemoteConfig);
  document.querySelector("#privacy-link")?.addEventListener("click", async () => {
    try {
      await openUrl(PRIVACY_URL);
    } catch {
      await navigator.clipboard.writeText(PRIVACY_URL);
      await notify("Tautan disalin.");
    }
  });
  document.querySelector("#domain-history-clear")?.addEventListener("click", clearDomainHistory);
  document.querySelector("#backup-export")?.addEventListener("click", () => runBackup(false));
  document.querySelector("#backup-import")?.addEventListener("click", () => runBackup(true));
  document.querySelector("#map-device")?.addEventListener("change", () => refreshLocationMap());
  document
    .querySelector("#global-device")
    ?.addEventListener("change", (event) =>
      applyGlobalDeviceFilter((event.target as HTMLSelectElement).value),
    );
  document.querySelector("#report-device")?.addEventListener("change", () => refreshReport());
  document.querySelector("#silent-mode-btn")?.addEventListener("click", async () => {
    const active = await invoke<boolean>("get_silent_mode");
    await invoke("set_silent_mode", { enabled: !active });
    refreshSilentMode();
    refreshAuditLog();
  });
  document.querySelector("#map-clear-history")?.addEventListener("click", async () => {
    const select = document.querySelector<HTMLSelectElement>("#map-device");
    const token = select?.value;
    if (!token) return;
    if (!(await askConfirm("Hapus riwayat lokasi tersimpan perangkat ini? Ekspor cadangan dulu jika perlu."))) {
      return;
    }
    try {
      await invoke("clear_location_history", { token });
    } finally {
      refreshLocationMap();
    }
  });
  document.querySelector("#chat-evidence-btn")?.addEventListener("click", async () => {
    const active = await invoke<boolean>("get_chat_evidence");
    await invoke("set_chat_evidence", { enabled: !active });
    refreshChatEvidence();
    refreshAuditLog();
  });
  document.querySelector("#content-access-btn")?.addEventListener("click", async () => {
    const active = await invoke<boolean>("get_message_content_consent");
    await invoke("set_message_content_consent", { enabled: !active });
    refreshContentAccess();
    refreshAuditLog();
  });
  document.querySelector("#remote-consent-btn")?.addEventListener("click", async () => {
    const active = await invoke<boolean>("get_remote_session_consent");
    await invoke("set_remote_session_consent", { enabled: !active });
    refreshRemoteConsent();
    refreshAuditLog();
  });
  document.querySelector("#remote-start")?.addEventListener("click", startRemoteSession);
  document.querySelector("#remote-stop")?.addEventListener("click", () =>
    endRemoteSession("Sesi dihentikan.", true),
  );
  document.querySelector("#content-result-close")?.addEventListener("click", () => {
    window.clearTimeout(contentPoll);
    const panel = document.querySelector<HTMLElement>("#content-result");
    const body = document.querySelector("#content-result-text");
    if (body) body.textContent = "";
    if (panel) panel.hidden = true;
  });
  document.querySelector("#chat-evidence-wipe")?.addEventListener("click", async () => {
    if (!(await askConfirm("Hapus semua bukti chat AI di ponsel? Tindakan ini tidak bisa dibatalkan."))) return;
    await invoke("wipe_chat_evidence");
    refreshChatEvidence();
    refreshAuditLog();
  });
  document.querySelector("#retention-save")?.addEventListener("click", async () => {
    const kind = document.querySelector<HTMLSelectElement>("#retention-kind")?.value;
    const days = Number(document.querySelector<HTMLInputElement>("#retention-days")?.value);
    const status = document.querySelector("#retention-status");
    if (!Number.isInteger(days) || days < 1 || days > 3650) {
      if (status) status.textContent = "Isi hari retensi antara 1 dan 3650.";
      return;
    }
    try {
      await invoke("set_retention_days", { kind, days });
      if (status) status.textContent = `Tersimpan: ${kind} disimpan ${days} hari.`;
    } catch (e) {
      if (status) status.textContent = String(e);
    }
  });
  document.querySelector("#retention-prune")?.addEventListener("click", async () => {
    const status = document.querySelector("#retention-status");
    try {
      const removed = await invoke<number>("prune_records");
      if (status) status.textContent = `${removed} catatan lama dipangkas.`;
    } catch (e) {
      if (status) status.textContent = String(e);
    }
  });
  document.querySelector("#delete-all-records")?.addEventListener("click", async () => {
    const status = document.querySelector("#retention-status");
    if (
      !(await askTyped(
        "Hapus semua data anak tersimpan? Ekspor cadangan dulu. Tindakan ini tidak bisa dibatalkan.",
        "HAPUS",
      ))
    )
      return;
    try {
      const removed = await invoke<number>("delete_all_records");
      if (status) status.textContent = `${removed} catatan dihapus.`;
    } catch (e) {
      if (status) status.textContent = String(e);
    }
  });
  // Location, geofence events and keyword alerts change with every device sync; keep them live.
  setInterval(() => {
    if (!dashboardShown()) return;
    const paused = () => {
      byId("last-updated").textContent = "Auto-refresh dijeda saat mengisi";
    };
    const active = document.activeElement;
    const editing =
      active instanceof HTMLElement &&
      !!active.closest("main") &&
      active.matches('input:not([type="button"]):not([type="submit"]):not([type="checkbox"]):not([type="radio"]), textarea, select');
    const plan = refreshPlan(document.querySelector("dialog[open]") !== null, editing);
    if (!plan.lists) {
      paused();
      void refreshDeviceBadges();
      return;
    }
    refreshDeviceList();
    refreshSummary();
    refreshGeofenceEvents();
    refreshKeywordAlerts();
    refreshSos();
    refreshDomainHistory();
    refreshNotifications();
  }, AUTO_REFRESH_MS);
  setInterval(renderPairingCountdown, MS_PER_SECOND);
  // Perangkat baru muncul tepat setelah pairing: jangan tunggu 30 detik.
  setInterval(() => {
    const details = document.querySelector<HTMLDetailsElement>("#pairing-details");
    if (pairingRefreshDue(details?.open ?? false, dashboardShown())) void refreshDeviceList();
  }, PAIRING_REFRESH_MS);
  const copyPairing = async (selector: string, button: HTMLButtonElement) => {
    const text = document.querySelector(selector)?.textContent ?? "";
    if (!text || text === "...") return;
    try {
      await navigator.clipboard.writeText(text);
    } catch {
      // Clipboard bisa ditolak sistem: beri tahu lewat tombolnya sendiri.
      button.textContent = t("help.copyFailed", uiLanguage);
      setTimeout(() => (button.textContent = "Salin"), 3000);
      return;
    }
    button.textContent = "Tersalin";
    setTimeout(() => (button.textContent = "Salin"), 2000);
  };
  document.querySelector("#copy-address-btn")?.addEventListener("click", (e) =>
    void copyPairing("#pairing-address", e.currentTarget as HTMLButtonElement),
  );
  document.querySelector("#copy-code-btn")?.addEventListener("click", (e) =>
    void copyPairing("#pairing-code", e.currentTarget as HTMLButtonElement),
  );
  document.querySelector("#new-code-btn")?.addEventListener("click", async () => {
    await invoke("new_pairing_code");
    await refreshPairingInfo();
  });
  document.querySelector("#parent-invite-btn")?.addEventListener("click", () => void showParentInvite());
  document.querySelector("#parent-invite-details")?.addEventListener("toggle", (event) => {
    if ((event.currentTarget as HTMLDetailsElement).open) void refreshParentGrants();
  });
  document.querySelector("#invite-accept-uri")?.addEventListener("click", () => {
    const uri = document.querySelector<HTMLInputElement>("#invite-uri")?.value ?? "";
    void acceptInviteUri(uri);
  });
  document.querySelector("#invite-accept-manual")?.addEventListener("click", () => void acceptInviteManual());
  document.querySelector("#invite-connect")?.addEventListener("click", () => void connectParent());
  document.querySelector("#device-policy-load")?.addEventListener("click", () => void loadDevicePolicy());
  document.querySelector("#device-policy-apply")?.addEventListener("click", () => void applyDevicePolicy());
  document.querySelector("#device-policy-select")?.addEventListener("change", () => {
    hidePolicyConflict();
    void loadDevicePolicy();
  });
  document.querySelector("#device-policy-reload")?.addEventListener("click", () => {
    hidePolicyConflict();
    void loadDevicePolicy();
  });
  document.querySelector("#device-policy-resend")?.addEventListener("click", () => {
    const select = document.querySelector<HTMLSelectElement>("#device-policy-select");
    const area = document.querySelector<HTMLTextAreaElement>("#device-policy-json");
    if (!select || !area || select.value !== conflictToken) {
      hidePolicyConflict();
      return;
    }
    try {
      const parsed = JSON.parse(area.value) as { policy_version?: number };
      parsed.policy_version = conflictVersion;
      area.value = JSON.stringify(parsed, null, 2);
    } catch {
      // applyDevicePolicy reports the invalid JSON.
    }
    hidePolicyConflict();
    void applyDevicePolicy();
  });
  document.querySelector("#emergency-contact-save")?.addEventListener("click", async () => {
    const input = document.querySelector<HTMLInputElement>("#emergency-contact");
    if (!input) return;
    try {
      await invoke("set_emergency_contact", { number: input.value });
    } catch (e) {
      input.setCustomValidity(String(e));
      input.reportValidity();
      input.setCustomValidity("");
      return;
    }
    refreshEmergencyContact();
  });
  document.querySelector("#zone-use-last-btn")?.addEventListener("click", async () => {
    const statuses = await invoke<DeviceStatus[]>("list_device_status");
    const loc = statuses.find((s) => s.location)?.location;
    if (!loc) return;
    const latInput = document.querySelector<HTMLInputElement>("#zone-lat-input");
    const lonInput = document.querySelector<HTMLInputElement>("#zone-lon-input");
    if (latInput) latInput.value = loc.lat.toFixed(COORD_DECIMALS);
    if (lonInput) lonInput.value = loc.lon.toFixed(COORD_DECIMALS);
  });

  document.querySelector("#zone-add-btn")?.addEventListener("click", async () => {
    const nameInput = document.querySelector<HTMLInputElement>("#zone-name-input");
    const latInput = document.querySelector<HTMLInputElement>("#zone-lat-input");
    const lonInput = document.querySelector<HTMLInputElement>("#zone-lon-input");
    const radiusInput = document.querySelector<HTMLInputElement>("#zone-radius-input");
    if (!nameInput || !latInput || !lonInput || !radiusInput) return;
    const name = nameInput.value.trim();
    // valueAsNumber is NaN for an empty field and NaN fails every comparison,
    // so a blank coordinate is rejected instead of silently becoming 0.
    const lat = latInput.valueAsNumber;
    const lon = lonInput.valueAsNumber;
    const radius = radiusInput.valueAsNumber;
    const valid = name !== "" && Math.abs(lat) <= MAX_LAT && Math.abs(lon) <= MAX_LON && radius > 0;
    if (!valid) return;
    const current = await invoke<Zone[]>("get_zones");
    // Zones are identified by name, so re-adding a name moves that zone.
    const zones = [...current.filter((z) => z.name !== name), { name, lat, lon, radius_m: radius }];
    await invoke("set_zones", { zones });
    nameInput.value = "";
    latInput.value = "";
    lonInput.value = "";
    radiusInput.value = "";
    refreshZones();
  });
  document.querySelector("#block-app-add-btn")?.addEventListener("click", async () => {
    const input = document.querySelector<HTMLInputElement>("#block-app-input");
    if (!input) return;
    const pkg = input.value.trim();
    if (!pkg) return;
    const current = await invoke<string[]>("get_blocked_apps");
    if (!current.includes(pkg)) {
      await invokeSensitive("set_blocked_apps", { packages: [...current, pkg] });
    }
    input.value = "";
    refreshBlockedApps();
  });
  document.querySelector("#block-domain-add-btn")?.addEventListener("click", async () => {
    const input = document.querySelector<HTMLInputElement>("#block-domain-input");
    if (!input) return;
    const raw = input.value.trim().toLowerCase();
    const domain = raw.startsWith("www.") ? raw.slice("www.".length) : raw;
    if (!domain) return;
    const current = await invoke<string[]>("get_blocked_domains");
    if (!current.includes(domain)) {
      await invokeSensitive("set_blocked_domains", { domains: [...current, domain] });
    }
    input.value = "";
    refreshBlockedDomains();
  });
  document.querySelector("#custom-app-save-btn")?.addEventListener("click", async () => {
    const idInput = document.querySelector<HTMLInputElement>("#custom-app-id");
    const nameInput = document.querySelector<HTMLInputElement>("#custom-app-name");
    const categoryInput = document.querySelector<HTMLSelectElement>("#custom-app-category");
    const domainsInput = document.querySelector<HTMLInputElement>("#custom-app-domains");
    if (!idInput || !nameInput || !categoryInput || !domainsInput) return;
    const domains = domainsInput.value
      .split(/[,\n]/)
      .map((d) => d.trim())
      .filter(Boolean);
    try {
      await invoke("save_custom_app", {
        entry: {
          id: idInput.value.trim(),
          name: nameInput.value.trim(),
          category: categoryInput.value,
          domains,
        },
      });
    } catch (e) {
      setAppStatus(fail("Menyimpan aplikasi kustom", e));
      return;
    }
    idInput.value = "";
    nameInput.value = "";
    domainsInput.value = "";
    setAppStatus("Aplikasi disimpan.");
    await refreshAppCatalog();
  });
  document.querySelector("#app-catalog-export-btn")?.addEventListener("click", async () => {
    const area = document.querySelector<HTMLTextAreaElement>("#app-catalog-json");
    if (!area) return;
    try {
      area.value = await invoke<string>("export_app_catalog");
      setAppStatus("Katalog diekspor.");
    } catch (e) {
      setAppStatus(fail("Mengekspor katalog", e));
    }
  });
  document.querySelector("#app-catalog-import-btn")?.addEventListener("click", async () => {
    const area = document.querySelector<HTMLTextAreaElement>("#app-catalog-json");
    if (!area || !area.value.trim()) return;
    try {
      const count = await invoke<number>("import_app_catalog", { json: area.value });
      setAppStatus(`${count} aplikasi diimpor.`);
      await refreshAppCatalog();
    } catch (e) {
      setAppStatus(fail("Mengimpor katalog", e));
    }
  });
  document.querySelector("#filter-preview-btn")?.addEventListener("click", async () => {
    const path = document.querySelector<HTMLInputElement>("#filter-path")?.value.trim();
    if (!path) return;
    try {
      renderFilterPreview(await invoke<FilterPreview>("preview_filter_import", { path }));
      setFilterStatus("");
    } catch (e) {
      renderFilterPreview(null);
      setFilterStatus(fail("Membaca daftar filter", e));
    }
  });
  document.querySelector("#filter-apply-btn")?.addEventListener("click", async () => {
    const path = document.querySelector<HTMLInputElement>("#filter-path")?.value.trim();
    const name = document.querySelector<HTMLInputElement>("#filter-name")?.value.trim();
    const category = document
      .querySelector<HTMLInputElement>("#filter-category")
      ?.value.trim();
    if (!path || !name) {
      setFilterStatus("Path dan nama wajib diisi.");
      return;
    }
    try {
      const preview = await invoke<FilterPreview>("preview_filter_import", { path });
      renderFilterPreview(preview);
      let replace = false;
      if (preview.duplicate_of) {
        replace = await askConfirm(`Sudah diimpor sebagai ${preview.duplicate_of}. Ganti?`);
        if (!replace) return;
      }
      const sub = await invoke<FilterSubscription>("apply_filter_import", {
        path,
        name,
        category,
        replace,
      });
      setFilterStatus(`${sub.name} (${sub.id}) diimpor.`);
      await refreshFilterSubscriptions();
    } catch (e) {
      setFilterStatus(fail("Mengimpor daftar filter", e));
    }
  });
  document.querySelector("#keyword-add-btn")?.addEventListener("click", async () => {
    const input = document.querySelector<HTMLInputElement>("#keyword-input");
    if (!input) return;
    // Case and spacing don't matter to the phone's matcher, so store one form and catch duplicates.
    const keyword = input.value.trim().replace(/\s+/g, " ").toLowerCase();
    if (!keyword) return;
    const current = await invoke<string[]>("get_keywords");
    if (!current.includes(keyword)) {
      await invoke("set_keywords", { keywords: [...current, keyword] });
    }
    input.value = "";
    refreshKeywords();
  });
  for (const [buttonSel, inputSel, list] of [
    ["#call-block-btn", "#call-blocked-input", "blocked"],
    ["#call-allow-btn", "#call-allowed-input", "allowed"],
  ] as const) {
    const input = document.querySelector<HTMLInputElement>(inputSel);
    input?.addEventListener("input", () => input.setCustomValidity(""));
    document.querySelector(buttonSel)?.addEventListener("click", async () => {
      if (!input) return;
      const number = phoneNumber(input.value);
      if (!number) {
        input.setCustomValidity("Masukkan nomor telepon: hanya angka, spasi, +, (, ), dan -");
        input.reportValidity();
        return;
      }
      const rules = await invoke<CallRules>("get_call_rules");
      if (!rules[list].includes(number)) await saveCallRules({ ...rules, [list]: [...rules[list], number] });
      input.value = "";
    });
  }
  document.querySelectorAll<HTMLInputElement>('input[name="call-mode"]').forEach((radio) =>
    radio.addEventListener("change", async (e) => {
      const rules = await invoke<CallRules>("get_call_rules");
      await saveCallRules({
        ...rules,
        allowed_only: (e.target as HTMLInputElement).value === "allow",
      });
    }),
  );
  document.querySelector("#downtime-add-btn")?.addEventListener("click", async () => {
    const start = document.querySelector<HTMLInputElement>("#downtime-start");
    const end = document.querySelector<HTMLInputElement>("#downtime-end");
    const active = document.querySelector<HTMLInputElement>("#downtime-active");
    const days = [...document.querySelectorAll<HTMLInputElement>("#downtime-days input:checked")].map(
      (input) => input.value,
    );
    const startMinute = start?.value ? minutesOf(start.value) : null;
    const endMinute = end?.value ? minutesOf(end.value) : null;
    if (startMinute == null || endMinute == null) {
      await notify("Pilih waktu mulai dan selesai.");
      return;
    }
    if (startMinute === endMinute) {
      await notify("Waktu mulai dan selesai harus berbeda.");
      return;
    }
    if (days.length === 0) {
      await notify("Pilih minimal satu hari.");
      return;
    }
    const downtime = await invoke<DowntimeSchedule[]>("get_downtime");
    await saveDowntime([
      ...downtime,
      { active: active?.checked ?? true, days, start_minute: startMinute, end_minute: endMinute },
    ]);
  });
  document.querySelector("#focus-start-btn")?.addEventListener("click", () => void startFocus());
  document.querySelector("#focus-stop-btn")?.addEventListener("click", () => void stopFocus());
  document.querySelector("#focus-device")?.addEventListener("change", () => void refreshFocus());
  document.querySelector("#always-allowed-btn")?.addEventListener("click", async () => {
    const input = document.querySelector<HTMLInputElement>("#always-allowed-input");
    const pkg = input?.value.trim();
    if (!pkg) return;
    const packages = await invoke<string[]>("get_always_allowed");
    if (!packages.includes(pkg)) await saveAlwaysAllowed([...packages, pkg]);
    if (input) input.value = "";
  });
  const pkgInput = document.querySelector<HTMLInputElement>("#time-limit-pkg-input");
  const minInput = document.querySelector<HTMLInputElement>("#time-limit-min-input");
  for (const input of [pkgInput, minInput]) input?.addEventListener("input", () => input.setCustomValidity(""));
  document.querySelector("#time-limit-add-btn")?.addEventListener("click", async () => {
    if (!pkgInput || !minInput) return;
    const refuse = (input: HTMLInputElement, message: string) => {
      input.setCustomValidity(message);
      input.reportValidity();
    };
    const pkg = pkgInput.value.trim();
    // valueAsNumber is NaN for an empty field; Number("") would be 0, a whole-day block nobody chose.
    const minutes = minInput.valueAsNumber;
    if (!pkg) return refuse(pkgInput, "Masukkan nama package aplikasi, mis. com.instagram.android");
    // Whole minutes within a day: 0.4 would round to a whole-day block, and a huge number overflows the phone's Int.
    if (!Number.isInteger(minutes) || minutes < 0 || minutes > MINUTES_PER_DAY) {
      return refuse(minInput, `Masukkan menit bulat per hari, 0 sampai ${MINUTES_PER_DAY} (0 memblokir aplikasi sepanjang hari)`);
    }
    const current = await invoke<Record<string, number>>("get_time_limits");
    try {
      await invoke("set_time_limits", { limits: { ...current, [pkg]: minutes } });
    } catch (e) {
      return refuse(minInput, String(e));
    }
    pkgInput.value = "";
    minInput.value = "";
    refreshTimeLimits();
  });
});

// Bagian Bantuan: bahasa, laporan, dan Tentang.
window.addEventListener("DOMContentLoaded", () => {
  setupHelp().catch((error) => console.error(error));
});

async function setupHelp(): Promise<void> {
  const select = byId<HTMLSelectElement>("ui-language");
  let language: LanguageCode = uiLanguage;
  select.value = language;

  const applyLanguage = (): void => {
    document.documentElement.lang = language;
    for (const element of document.querySelectorAll<HTMLElement>("[data-i18n]")) {
      const key = element.dataset.i18n;
      if (key) element.textContent = t(key, language);
    }
    for (const element of document.querySelectorAll<HTMLElement>("[data-i18n-aria]")) {
      const key = element.dataset.i18nAria;
      if (key) element.setAttribute("aria-label", t(key, language));
    }
  };
  watchTextLanguage(uiLanguage);
  applyLanguage();

  const support = byId<HTMLAnchorElement>("about-support");
  support.href = `mailto:${SUPPORT_EMAIL}`;
  support.textContent = SUPPORT_EMAIL;
  try {
    byId("about-version").textContent = await getVersion();
  } catch {
    byId("about-version").textContent = "?";
  }

  let reply: ReportReply | null = null;
  const excluded = new Set<number>();
  const errorBox = byId<HTMLParagraphElement>("report-error");
  const previewBox = byId<HTMLDivElement>("report-preview-box");
  const previewText = byId<HTMLPreElement>("report-preview-text");
  const diagnosticsBox = byId<HTMLDivElement>("report-diagnostics");
  const sendButton = byId<HTMLButtonElement>("report-send");
  const copyButton = byId<HTMLButtonElement>("report-copy");
  const downloadButton = byId<HTMLButtonElement>("report-download");

  const showError = (message: string): void => {
    errorBox.textContent = message;
    errorBox.hidden = false;
  };

  const setEnabled = (enabled: boolean): void => {
    for (const button of [sendButton, copyButton, downloadButton]) button.disabled = !enabled;
  };

  const renderDiagnostics = (): void => {
    diagnosticsBox.replaceChildren();
    for (const item of reply?.diagnostics ?? []) {
      const label = document.createElement("label");
      const box = document.createElement("input");
      box.type = "checkbox";
      box.checked = !excluded.has(item.index);
      box.addEventListener("change", () => {
        if (box.checked) excluded.delete(item.index);
        else excluded.add(item.index);
        void refresh();
      });
      label.append(box, document.createTextNode(` ${item.key}: ${item.value}`));
      diagnosticsBox.append(label);
    }
  };

  const refresh = async (): Promise<void> => {
    errorBox.hidden = true;
    const form = {
      kind: byId<HTMLSelectElement>("report-kind").value,
      observed: byId<HTMLTextAreaElement>("report-observed").value,
      expected: byId<HTMLTextAreaElement>("report-expected").value,
      steps: byId<HTMLTextAreaElement>("report-steps").value,
      impact: byId<HTMLSelectElement>("report-impact").value,
    };
    if (!isFormValid(form)) {
      reply = null;
      setEnabled(false);
      previewBox.hidden = true;
      showError(t("help.required", language));
      return;
    }
    try {
      reply = await invoke<ReportReply>("build_report", {
        draft: {
          ...form,
          language,
          excluded: [...excluded],
        },
      });
      previewText.textContent = reply.body_summary;
      previewBox.hidden = false;
      setEnabled(true);
      renderDiagnostics();
    } catch (error) {
      reply = null;
      setEnabled(false);
      previewBox.hidden = true;
      showError(`${t("help.previewFailed", language)} ${String(error)}`);
    }
  };

  select.addEventListener("change", () => {
    language = select.value as LanguageCode;
    uiLanguage = language;
    saveLanguage(localStorage, language);
    applyTextLanguage(language);
    applyLanguage();
    if (reply) void refresh();
  });
  byId("report-preview").addEventListener("click", () => void refresh());
  sendButton.addEventListener("click", () => {
    if (!reply) return;
    openUrl(mailtoUrl(reply)).catch(() => showError(t("help.noMail", language)));
  });
  copyButton.addEventListener("click", () => {
    if (!reply) return;
    navigator.clipboard.writeText(reply.body_full).then(
      () => showError(t("help.copied", language)),
      () => showError(t("help.noMail", language)),
    );
  });
  downloadButton.addEventListener("click", () => {
    if (!reply) return;
    const url = URL.createObjectURL(reportBlob(reply));
    const link = document.createElement("a");
    link.href = url;
    link.download = reply.attachment_name;
    link.click();
    URL.revokeObjectURL(url);
  });
}
