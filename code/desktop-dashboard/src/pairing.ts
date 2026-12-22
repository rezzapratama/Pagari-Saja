// The text carried by the pairing QR code. Pure, so it is testable.

export interface PairingText {
  qr_uri: string;
}

/** The URI is composed in Rust by `opg-core::PairUri`, never here. */
export function pairingQrText(info: PairingText): string {
  return info.qr_uri;
}

/** Isi undangan orang tua. Validasi akhir tetap di Rust. */
export interface InviteFields {
  host: string;
  port: number;
  code: string;
}

export type InviteParse = { ok: true; fields: InviteFields } | { ok: false; error: string };

function inviteFields(host: string, port: string, code: string): InviteParse {
  const cleanHost = host.trim();
  if (cleanHost === "" || /[\s\u0000-\u001f]/.test(cleanHost)) {
    return { ok: false, error: "Alamat dashboard tidak valid." };
  }
  const portNumber = Number(port);
  if (!Number.isInteger(portNumber) || portNumber < 1 || portNumber > 65535) {
    return { ok: false, error: "Port harus 1-65535." };
  }
  if (!/^\d{6}$/.test(code)) {
    return { ok: false, error: "Kode pairing harus 6 digit." };
  }
  return { ok: true, fields: { host: cleanHost, port: portNumber, code } };
}

/** Baca URI undangan `purpose=parent`. Hanya untuk pratinjau; Rust memutuskan. */
export function parseInviteUri(uri: string): InviteParse {
  let parsed: URL;
  try {
    parsed = new URL(uri.trim());
  } catch {
    return { ok: false, error: "URI undangan tidak valid." };
  }
  if (parsed.protocol !== "pagari:" || parsed.host !== "pair" || parsed.pathname !== "/1") {
    return { ok: false, error: "URI undangan tidak valid." };
  }
  if (parsed.searchParams.get("purpose") !== "parent") {
    return { ok: false, error: "QR ini bukan undangan perangkat orang tua." };
  }
  return inviteFields(
    parsed.searchParams.get("host") ?? "",
    parsed.searchParams.get("port") ?? "",
    parsed.searchParams.get("code") ?? "",
  );
}

/** Input manual host, port, dan kode dari dashboard pemilik. */
export function manualInvite(host: string, port: string, code: string): InviteParse {
  return inviteFields(host, port, code.trim());
}

export interface Countdown {
  text: string;
  expired: boolean;
}

/** Pure so the expiry copy is tested without a DOM. */
export function formatCountdown(secondsLeft: number): Countdown {
  const left = Math.max(0, Math.ceil(secondsLeft));
  if (left === 0) return { text: "Kode kedaluwarsa. Tekan Kode baru.", expired: true };
  const mm = String(Math.floor(left / 60)).padStart(2, "0");
  const ss = String(left % 60).padStart(2, "0");
  return { text: `Kedaluwarsa dalam ${mm}:${ss}`, expired: false };
}

/** Daftar perangkat hanya disegarkan saat panel terlihat. */
export function pairingRefreshDue(panelOpen: boolean, shown: boolean): boolean {
  return panelOpen && shown;
}

/** Versi kebijakan di dalam payload /rules, atau null bila tidak ada. */
export function policyVersionOf(json: string): number | null {
  try {
    const value = (JSON.parse(json) as { policy_version?: unknown }).policy_version;
    return typeof value === "number" && Number.isSafeInteger(value) && value >= 0 ? value : null;
  } catch {
    return null;
  }
}

/** Versi terbaru bila payload memakai versi lama, atau null bila cocok. */
export function policyConflictVersion(json: string, latest: number): number | null {
  const version = policyVersionOf(json);
  return version !== null && version !== latest ? latest : null;
}
