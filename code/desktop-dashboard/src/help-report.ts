import { SUPPORT_EMAIL } from "./config.ts";

export interface ReportDiagnostic {
  index: number;
  key: string;
  value: string;
}

export interface ReportReply {
  subject: string;
  body_summary: string;
  body_full: string;
  attachment_name: string;
  needs_attachment: boolean;
  diagnostics: ReportDiagnostic[];
}

export interface ReportForm {
  kind: string;
  observed: string;
  expected: string;
  steps: string;
  impact: string;
}

export function isFormValid(form: ReportForm): boolean {
  return form.observed.trim().length > 0 && form.expected.trim().length > 0;
}

/** Tautan email terisi. Body ringkas dipakai agar tetap di bawah batas mailto. */
export function mailtoUrl(report: Pick<ReportReply, "subject" | "body_summary">): string {
  const query = new URLSearchParams({ subject: report.subject, body: report.body_summary });
  return `mailto:${SUPPORT_EMAIL}?${query.toString()}`;
}

/** Berkas laporan lengkap untuk diunduh. */
export function reportBlob(report: Pick<ReportReply, "body_full">): Blob {
  return new Blob([report.body_full], { type: "text/plain;charset=utf-8" });
}
