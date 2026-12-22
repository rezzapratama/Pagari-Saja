import assert from "node:assert/strict";
import test from "node:test";
import { SUPPORT_EMAIL } from "./config.ts";
import { isFormValid, mailtoUrl, reportBlob } from "./help-report.ts";

test("formulir wajib memuat apa terjadi dan apa diharapkan", () => {
  const base = { kind: "bug", steps: "", impact: "annoying" };
  assert.equal(isFormValid({ ...base, observed: "x", expected: "y" }), true);
  assert.equal(isFormValid({ ...base, observed: "  ", expected: "y" }), false);
  assert.equal(isFormValid({ ...base, observed: "x", expected: "" }), false);
});

test("tautan email memuat tujuan, subjek, dan body terenkode", () => {
  const url = mailtoUrl({ subject: "[Pagari] Laporan masalah", body_summary: "baris satu\nbaris dua & lebih" });
  assert.ok(url.startsWith(`mailto:${SUPPORT_EMAIL}?`));
  assert.ok(url.includes("subject=%5BPagari%5D+Laporan+masalah"));
  assert.ok(url.includes("body=baris+satu%0Abaris+dua+%26+lebih"));
});

test("berkas laporan berisi body lengkap", async () => {
  const blob = reportBlob({ body_full: "laporan lengkap" });
  assert.equal(blob.type, "text/plain;charset=utf-8");
  assert.equal(await blob.text(), "laporan lengkap");
});
