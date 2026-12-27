// Pengganti IPC Tauri untuk pratinjau pengembangan. Hanya dipakai lewat preview.html.
// Perintah yang tidak ada di tabel mengembalikan null, supaya layar tetap bisa dibuka.

const SAMPLE_PORT = 7443;
const SAMPLE_CODE_SECONDS = 240;
const SAMPLE_PAIRED_AT_MS = 1767000000000;

// Perintah yang diharapkan berupa daftar. Diisi kosong supaya layar menampilkan keadaan kosong.
const EMPTY_LIST_COMMANDS = [
  "get_always_allowed",
  "get_audit_log",
  "get_blocked_apps",
  "get_blocked_domains",
  "get_data_usage",
  "get_downtime",
  "get_geofence_events",
  "get_keyword_alerts",
  "get_keywords",
  "get_notifications",
  "get_sos_alerts",
  "get_zones",
  "list_apps",
  "list_custom_apps",
  "list_device_status",
  "list_domain_history",
  "list_filter_subscriptions",
  "list_location_history",
  "list_paired_devices",
  "list_parent_grants",
];

const emptyLists: Record<string, unknown> = Object.fromEntries(
  EMPTY_LIST_COMMANDS.map((command) => [command, []]),
);

const sampleReplies: Record<string, unknown> = {
  ...emptyLists,
  lock_status: { configured: true, unlocked: true, retry_after_secs: 0 },
  get_silent_mode: false,
  get_remote_session_consent: false,
  get_message_content_consent: false,
  get_chat_evidence: false,
  get_emergency_contact: "",
  recovery_status: false,
  get_pairing_info: {
    code: "482913",
    lan_ip: "192.168.1.20",
    port: SAMPLE_PORT,
    qr_uri: "",
    remote_host: "",
    remote_has_key: false,
    seconds_left: SAMPLE_CODE_SECONDS,
    expired: false,
  },
  list_paired_devices: [
    {
      token: "preview-device-1",
      device_name: "Ponsel Ani",
      paired_at: SAMPLE_PAIRED_AT_MS,
      release_code: "",
    },
  ],
  list_parent_grants: [],
  get_notifications: [],
  list_apps: [],
  get_comms: { calls: [], sms: [], contacts: [], blocked_attempts: [] },
};

export interface MockInternals {
  invoke: (command: string, args?: Record<string, unknown>) => Promise<unknown>;
  transformCallback: (callback?: (value: unknown) => void) => number;
  unregisterCallback: (id: number) => void;
  convertFileSrc: (path: string) => string;
}

// Mengembalikan objek internals; pemanggil yang menugaskannya ke window.__TAURI_INTERNALS__.
export function createMockInternals(): MockInternals {
  return {
    invoke: async (command) =>
      command in sampleReplies ? structuredClone(sampleReplies[command]) : null,
    transformCallback: () => 0,
    unregisterCallback: () => {},
    convertFileSrc: (path) => path,
  };
}
