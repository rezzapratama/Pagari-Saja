//! Laporan masalah pengguna.
//!
//! Murni: tanpa I/O dan tanpa state. Kontrak ada di
//! `specs/017-help-report-menu/contracts/report-format.md`.
//! Tipe masukan hanya memuat field yang aman. Token, nama perangkat, domain,
//! isi pesan, daftar aplikasi, dan lokasi tidak dapat masuk.

/// Batas panjang body email sebelum laporan dilampirkan sebagai berkas.
pub const MAX_BODY_CHARS: usize = 1800;
/// Batas panjang satu field teks bebas.
pub const MAX_TEXT_CHARS: usize = 4000;
/// Jumlah maksimum item diagnostik.
pub const MAX_DIAGNOSTICS: usize = 10;
/// Batas panjang satu nilai diagnostik.
pub const MAX_DIAGNOSTIC_VALUE_CHARS: usize = 200;
/// Subjek email. Tetap sama di semua bahasa.
pub const REPORT_SUBJECT: &str = "[Pagari] Laporan masalah";

/// Bahasa label laporan. Mengikuti bahasa antarmuka aktif.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ReportLanguage {
    Id,
    En,
    MsMy,
}

/// Jenis laporan.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ReportKind {
    Bug,
    Feature,
    DataError,
    Other,
}

/// Dampak masalah bagi pengguna.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ReportImpact {
    Blocked,
    Annoying,
    Minor,
}

/// Kunci diagnostik yang diizinkan. Di luar daftar ini tidak dapat dikirim.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum DiagnosticKey {
    AppVersion,
    Platform,
    OsVersion,
    DeviceModel,
    ServiceStatus,
    PermissionStatus,
    RulesVersion,
    PairingStatus,
    LastError,
    ReportTime,
}

impl DiagnosticKey {
    fn order(self) -> usize {
        match self {
            Self::AppVersion => 0,
            Self::Platform => 1,
            Self::OsVersion => 2,
            Self::DeviceModel => 3,
            Self::ServiceStatus => 4,
            Self::PermissionStatus => 5,
            Self::RulesVersion => 6,
            Self::PairingStatus => 7,
            Self::LastError => 8,
            Self::ReportTime => 9,
        }
    }

    fn label(self, language: ReportLanguage) -> &'static str {
        match (language, self) {
            (ReportLanguage::Id, Self::AppVersion) => "Versi app",
            (ReportLanguage::Id, Self::Platform) => "Platform",
            (ReportLanguage::Id, Self::OsVersion) => "Versi sistem",
            (ReportLanguage::Id, Self::DeviceModel) => "Model perangkat",
            (ReportLanguage::Id, Self::ServiceStatus) => "Layanan aktif",
            (ReportLanguage::Id, Self::PermissionStatus) => "Izin",
            (ReportLanguage::Id, Self::RulesVersion) => "Versi aturan",
            (ReportLanguage::Id, Self::PairingStatus) => "Status pairing",
            (ReportLanguage::Id, Self::LastError) => "Galat terakhir",
            (ReportLanguage::Id, Self::ReportTime) => "Waktu laporan",
            (ReportLanguage::En, Self::AppVersion) => "App version",
            (ReportLanguage::En, Self::Platform) => "Platform",
            (ReportLanguage::En, Self::OsVersion) => "OS version",
            (ReportLanguage::En, Self::DeviceModel) => "Device model",
            (ReportLanguage::En, Self::ServiceStatus) => "Active services",
            (ReportLanguage::En, Self::PermissionStatus) => "Permissions",
            (ReportLanguage::En, Self::RulesVersion) => "Rules version",
            (ReportLanguage::En, Self::PairingStatus) => "Pairing status",
            (ReportLanguage::En, Self::LastError) => "Last error",
            (ReportLanguage::En, Self::ReportTime) => "Report time",
            (ReportLanguage::MsMy, Self::AppVersion) => "Versi app",
            (ReportLanguage::MsMy, Self::Platform) => "Platform",
            (ReportLanguage::MsMy, Self::OsVersion) => "Versi sistem",
            (ReportLanguage::MsMy, Self::DeviceModel) => "Model peranti",
            (ReportLanguage::MsMy, Self::ServiceStatus) => "Perkhidmatan aktif",
            (ReportLanguage::MsMy, Self::PermissionStatus) => "Kebenaran",
            (ReportLanguage::MsMy, Self::RulesVersion) => "Versi peraturan",
            (ReportLanguage::MsMy, Self::PairingStatus) => "Status pairing",
            (ReportLanguage::MsMy, Self::LastError) => "Ralat terakhir",
            (ReportLanguage::MsMy, Self::ReportTime) => "Masa laporan",
        }
    }
}

/// Isi laporan yang diketik pengguna.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ReportDraft {
    pub kind: ReportKind,
    pub observed: String,
    pub expected: String,
    pub steps: String,
    pub impact: ReportImpact,
}

/// Satu fakta diagnostik yang diizinkan.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct DiagnosticItem {
    pub key: DiagnosticKey,
    pub value: String,
}

/// Masukan lengkap untuk [`build_report`].
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ReportInput {
    pub draft: ReportDraft,
    pub diagnostics: Vec<DiagnosticItem>,
    pub language: ReportLanguage,
    pub generated_at_ms: i64,
}

/// Laporan siap dikirim.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct RenderedReport {
    pub subject: String,
    pub body_summary: String,
    pub body_full: String,
    pub attachment_name: String,
    pub needs_attachment: bool,
}

/// Kesalahan laporan.
#[derive(Debug, thiserror::Error, uniffi::Error, PartialEq, Eq)]
pub enum ReportError {
    #[error("isi apa yang terjadi")]
    EmptyObserved,
    #[error("isi apa yang diharapkan")]
    EmptyExpected,
    #[error("teks terlalu panjang, maksimum {MAX_TEXT_CHARS} karakter")]
    TooLong,
    #[error("terlalu banyak data diagnostik")]
    TooManyDiagnostics,
}

/// Susun laporan terredaksi dari masukan yang aman.
#[uniffi::export]
pub fn build_report(input: ReportInput) -> Result<RenderedReport, ReportError> {
    let observed = valid_text(&input.draft.observed, Some(ReportError::EmptyObserved))?;
    let expected = valid_text(&input.draft.expected, Some(ReportError::EmptyExpected))?;
    let steps = valid_text(&input.draft.steps, None)?;

    if input.diagnostics.len() > MAX_DIAGNOSTICS {
        return Err(ReportError::TooManyDiagnostics);
    }
    let diagnostics = clean_diagnostics(&input.diagnostics);
    let stamp = format_utc(input.generated_at_ms);
    let language = input.language;

    let mut body = String::new();
    body.push_str(REPORT_SUBJECT);
    body.push_str("\n\n");
    line(
        &mut body,
        label_kind(language),
        kind_name(input.draft.kind, language),
    );
    line(
        &mut body,
        label_impact(language),
        impact_name(input.draft.impact, language),
    );
    line(&mut body, label_language(language), language_name(language));
    line(&mut body, label_time(language), &format!("{stamp} UTC"));
    body.push('\n');
    section(&mut body, label_observed(language), &observed);
    section(&mut body, label_expected(language), &expected);
    section(
        &mut body,
        label_steps(language),
        if steps.is_empty() {
            label_empty(language)
        } else {
            &steps
        },
    );

    body.push_str(label_diagnostics(language));
    body.push('\n');
    for item in &diagnostics {
        line(
            &mut body,
            &format!("- {}", item.key.label(language)),
            &item.value,
        );
    }

    let body_full = body.trim_end().to_string();
    let needs_attachment = body_full.chars().count() > MAX_BODY_CHARS;
    let body_summary = if needs_attachment {
        let summary = summary_body(&input, &observed, &stamp, language);
        truncate_chars(&summary, MAX_BODY_CHARS)
    } else {
        body_full.clone()
    };

    Ok(RenderedReport {
        subject: REPORT_SUBJECT.to_string(),
        body_summary,
        body_full,
        attachment_name: format!("laporan-pagari-{}.txt", stamp_compact(&stamp)),
        needs_attachment,
    })
}

fn valid_text(value: &str, empty: Option<ReportError>) -> Result<String, ReportError> {
    let text = value.trim().to_string();
    if text.is_empty() {
        if let Some(error) = empty {
            return Err(error);
        }
    }
    if text.chars().count() > MAX_TEXT_CHARS {
        return Err(ReportError::TooLong);
    }
    Ok(text)
}

fn clean_diagnostics(items: &[DiagnosticItem]) -> Vec<DiagnosticItem> {
    let mut sorted: Vec<DiagnosticItem> = Vec::new();
    for item in items {
        let value = sanitize(&item.value);
        if value.is_empty() || sorted.iter().any(|kept| kept.key == item.key) {
            continue;
        }
        sorted.push(DiagnosticItem {
            key: item.key,
            value,
        });
    }
    sorted.sort_by_key(|item| item.key.order());
    sorted
}

/// Buang karakter kontrol, rapikan spasi, dan batasi panjang.
fn sanitize(value: &str) -> String {
    let cleaned: String = value
        .chars()
        .map(|c| if c.is_control() { ' ' } else { c })
        .collect::<String>()
        .split_whitespace()
        .collect::<Vec<_>>()
        .join(" ");
    truncate_chars(&cleaned, MAX_DIAGNOSTIC_VALUE_CHARS)
}

fn truncate_chars(value: &str, max: usize) -> String {
    if value.chars().count() <= max {
        return value.to_string();
    }
    let mut out: String = value.chars().take(max.saturating_sub(1)).collect();
    out.push('…');
    out
}

fn line(out: &mut String, label: &str, value: &str) {
    out.push_str(label);
    out.push_str(": ");
    out.push_str(value);
    out.push('\n');
}

fn section(out: &mut String, label: &str, value: &str) {
    out.push_str(label);
    out.push('\n');
    out.push_str(value);
    out.push_str("\n\n");
}

fn summary_body(
    input: &ReportInput,
    observed: &str,
    stamp: &str,
    language: ReportLanguage,
) -> String {
    let mut out = String::new();
    out.push_str(REPORT_SUBJECT);
    out.push_str("\n\n");
    line(
        &mut out,
        label_kind(language),
        kind_name(input.draft.kind, language),
    );
    line(
        &mut out,
        label_impact(language),
        impact_name(input.draft.impact, language),
    );
    line(&mut out, label_time(language), &format!("{stamp} UTC"));
    out.push('\n');
    let brief = observed.lines().take(10).collect::<Vec<_>>().join("\n");
    section(&mut out, label_observed_brief(language), &brief);
    out.push_str(label_attachment_note(language));
    out.push('\n');
    out
}

fn language_name(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Indonesia",
        ReportLanguage::En => "Inggris",
        ReportLanguage::MsMy => "Melayu Malaysia",
    }
}

fn kind_name(kind: ReportKind, language: ReportLanguage) -> &'static str {
    match (language, kind) {
        (ReportLanguage::Id, ReportKind::Bug) => "Bug",
        (ReportLanguage::Id, ReportKind::Feature) => "Saran fitur",
        (ReportLanguage::Id, ReportKind::DataError) => "Data salah",
        (ReportLanguage::Id, ReportKind::Other) => "Lainnya",
        (ReportLanguage::En, ReportKind::Bug) => "Bug",
        (ReportLanguage::En, ReportKind::Feature) => "Feature request",
        (ReportLanguage::En, ReportKind::DataError) => "Wrong data",
        (ReportLanguage::En, ReportKind::Other) => "Other",
        (ReportLanguage::MsMy, ReportKind::Bug) => "Pepijat",
        (ReportLanguage::MsMy, ReportKind::Feature) => "Cadangan ciri",
        (ReportLanguage::MsMy, ReportKind::DataError) => "Data salah",
        (ReportLanguage::MsMy, ReportKind::Other) => "Lain-lain",
    }
}

fn impact_name(impact: ReportImpact, language: ReportLanguage) -> &'static str {
    match (language, impact) {
        (ReportLanguage::Id, ReportImpact::Blocked) => "Tidak bisa dipakai",
        (ReportLanguage::Id, ReportImpact::Annoying) => "Mengganggu",
        (ReportLanguage::Id, ReportImpact::Minor) => "Kecil",
        (ReportLanguage::En, ReportImpact::Blocked) => "Cannot be used",
        (ReportLanguage::En, ReportImpact::Annoying) => "Annoying",
        (ReportLanguage::En, ReportImpact::Minor) => "Minor",
        (ReportLanguage::MsMy, ReportImpact::Blocked) => "Tidak boleh digunakan",
        (ReportLanguage::MsMy, ReportImpact::Annoying) => "Mengganggu",
        (ReportLanguage::MsMy, ReportImpact::Minor) => "Kecil",
    }
}

fn label_kind(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Jenis",
        ReportLanguage::En => "Type",
        ReportLanguage::MsMy => "Jenis",
    }
}

fn label_impact(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Dampak",
        ReportLanguage::En => "Impact",
        ReportLanguage::MsMy => "Kesan",
    }
}

fn label_language(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Bahasa app",
        ReportLanguage::En => "App language",
        ReportLanguage::MsMy => "Bahasa app",
    }
}

fn label_time(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Waktu",
        ReportLanguage::En => "Time",
        ReportLanguage::MsMy => "Masa",
    }
}

fn label_observed(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Apa terjadi:",
        ReportLanguage::En => "What happened:",
        ReportLanguage::MsMy => "Apa yang berlaku:",
    }
}

fn label_observed_brief(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Apa terjadi (ringkas):",
        ReportLanguage::En => "What happened (brief):",
        ReportLanguage::MsMy => "Apa yang berlaku (ringkas):",
    }
}

fn label_expected(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Apa diharapkan:",
        ReportLanguage::En => "What was expected:",
        ReportLanguage::MsMy => "Apa yang dijangka:",
    }
}

fn label_steps(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Langkah reproduksi:",
        ReportLanguage::En => "Steps to reproduce:",
        ReportLanguage::MsMy => "Langkah menghasilkan semula:",
    }
}

fn label_diagnostics(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Diagnostik:",
        ReportLanguage::En => "Diagnostics:",
        ReportLanguage::MsMy => "Diagnostik:",
    }
}

fn label_empty(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Tidak diisi",
        ReportLanguage::En => "Not filled",
        ReportLanguage::MsMy => "Tidak diisi",
    }
}

fn label_attachment_note(language: ReportLanguage) -> &'static str {
    match language {
        ReportLanguage::Id => "Laporan lengkap ada di lampiran berkas teks.",
        ReportLanguage::En => "The full report is in the attached text file.",
        ReportLanguage::MsMy => "Laporan penuh ada dalam lampiran fail teks.",
    }
}

/// Ubah epoch milidetik menjadi `YYYY-MM-DD HH:MM` UTC.
fn format_utc(ms: i64) -> String {
    let secs = ms.div_euclid(1000);
    let days = secs.div_euclid(86_400);
    let rem = secs.rem_euclid(86_400);
    let (year, month, day) = civil_from_days(days);
    let hour = rem / 3600;
    let minute = (rem % 3600) / 60;
    format!("{year:04}-{month:02}-{day:02} {hour:02}:{minute:02}")
}

/// Algoritma Howard Hinnant: hari sejak 1970-01-01 ke tanggal sipil.
fn civil_from_days(days: i64) -> (i64, u32, u32) {
    let z = days + 719_468;
    let era = if z >= 0 { z } else { z - 146_096 } / 146_097;
    let doe = z - era * 146_097;
    let yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365;
    let year = yoe + era * 400;
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    let mp = (5 * doy + 2) / 153;
    let day = (doy - (153 * mp + 2) / 5 + 1) as u32;
    let month = if mp < 10 { mp + 3 } else { mp - 9 } as u32;
    (if month <= 2 { year + 1 } else { year }, month, day)
}

/// `YYYYMMDD-HHMM` dari stempel `YYYY-MM-DD HH:MM`.
fn stamp_compact(stamp: &str) -> String {
    let digits: String = stamp.chars().filter(char::is_ascii_digit).collect();
    // Tahun negatif atau sangat besar menghasilkan digit lebih sedikit/lebih
    // banyak; potong dengan aman daripada panik.
    let (date, time) = digits.split_at(digits.len().min(8));
    let time = &time[..time.len().min(4)];
    format!("{date}-{time}")
}

#[cfg(test)]
mod tests {
    use super::*;

    fn draft(observed: &str, expected: &str, steps: &str) -> ReportDraft {
        ReportDraft {
            kind: ReportKind::Bug,
            observed: observed.into(),
            expected: expected.into(),
            steps: steps.into(),
            impact: ReportImpact::Annoying,
        }
    }

    fn input(observed: &str, expected: &str, steps: &str) -> ReportInput {
        ReportInput {
            draft: draft(observed, expected, steps),
            diagnostics: vec![],
            language: ReportLanguage::Id,
            generated_at_ms: 1_766_397_600_000, // 2025-12-22 10:00 UTC
        }
    }

    #[test]
    fn empty_observed_is_rejected() {
        assert_eq!(
            build_report(input("  ", "x", "")).unwrap_err(),
            ReportError::EmptyObserved
        );
    }

    #[test]
    fn empty_expected_is_rejected() {
        assert_eq!(
            build_report(input("x", "  ", "")).unwrap_err(),
            ReportError::EmptyExpected
        );
    }

    #[test]
    fn overlong_text_is_rejected() {
        let long = "a".repeat(MAX_TEXT_CHARS + 1);
        assert_eq!(
            build_report(input(&long, "x", "")).unwrap_err(),
            ReportError::TooLong
        );
        assert_eq!(
            build_report(input("x", "x", &long)).unwrap_err(),
            ReportError::TooLong
        );
    }

    #[test]
    fn too_many_diagnostics_is_rejected() {
        let mut report = input("x", "y", "");
        report.diagnostics = (0..=MAX_DIAGNOSTICS)
            .map(|_| DiagnosticItem {
                key: DiagnosticKey::Platform,
                value: "a".into(),
            })
            .collect();
        assert_eq!(
            build_report(report).unwrap_err(),
            ReportError::TooManyDiagnostics
        );
    }

    #[test]
    fn duplicate_keys_keep_first_and_order_is_fixed() {
        let mut report = input("x", "y", "");
        report.diagnostics = vec![
            DiagnosticItem {
                key: DiagnosticKey::RulesVersion,
                value: "r1".into(),
            },
            DiagnosticItem {
                key: DiagnosticKey::AppVersion,
                value: "0.1.0".into(),
            },
            DiagnosticItem {
                key: DiagnosticKey::RulesVersion,
                value: "r2".into(),
            },
        ];
        let body = build_report(report).unwrap().body_full;
        assert_eq!(body.matches("Versi aturan").count(), 1);
        assert!(body.contains("r1"));
        assert!(!body.contains("r2"));
        assert!(body.find("Versi app").unwrap() < body.find("Versi aturan").unwrap());
    }

    #[test]
    fn control_characters_are_cleaned() {
        let mut report = input("x", "y", "");
        report.diagnostics = vec![DiagnosticItem {
            key: DiagnosticKey::LastError,
            value: "E42\n\r\tinput\u{0007}rusak".into(),
        }];
        let body = build_report(report).unwrap().body_full;
        assert!(body.contains("Galat terakhir: E42 input rusak"));
        assert!(!body.contains('\u{0007}'));
    }

    #[test]
    fn diagnostic_value_is_capped() {
        let mut report = input("x", "y", "");
        report.diagnostics = vec![DiagnosticItem {
            key: DiagnosticKey::PermissionStatus,
            value: "a".repeat(MAX_DIAGNOSTIC_VALUE_CHARS + 50),
        }];
        let body = build_report(report).unwrap().body_full;
        let value = body.lines().find(|l| l.starts_with("- Izin: ")).unwrap();
        assert_eq!(
            value.chars().count(),
            "- Izin: ".chars().count() + MAX_DIAGNOSTIC_VALUE_CHARS
        );
    }

    #[test]
    fn long_report_needs_attachment_and_keeps_full_body() {
        let mut report = input(&"baris teks\n".repeat(300), "y", "");
        report.diagnostics = (0..MAX_DIAGNOSTICS)
            .map(|i| DiagnosticItem {
                key: [
                    DiagnosticKey::AppVersion,
                    DiagnosticKey::Platform,
                    DiagnosticKey::OsVersion,
                    DiagnosticKey::DeviceModel,
                    DiagnosticKey::ServiceStatus,
                    DiagnosticKey::PermissionStatus,
                    DiagnosticKey::RulesVersion,
                    DiagnosticKey::PairingStatus,
                    DiagnosticKey::LastError,
                    DiagnosticKey::ReportTime,
                ][i],
                value: format!("nilai {i}"),
            })
            .collect();
        let rendered = build_report(report).unwrap();
        assert!(rendered.needs_attachment);
        assert!(rendered.body_summary.chars().count() <= MAX_BODY_CHARS);
        assert!(rendered.body_full.chars().count() > MAX_BODY_CHARS);
        assert!(rendered.body_summary.contains("lampiran"));
        assert_eq!(rendered.attachment_name, "laporan-pagari-20251222-1000.txt");
    }

    #[test]
    fn short_report_has_no_attachment() {
        let rendered = build_report(input("tombol macet", "tombol jalan", "1. tekan")).unwrap();
        assert!(!rendered.needs_attachment);
        assert_eq!(rendered.body_summary, rendered.body_full);
        assert_eq!(rendered.subject, REPORT_SUBJECT);
    }

    #[test]
    fn subject_is_the_same_in_every_language() {
        for language in [ReportLanguage::Id, ReportLanguage::En, ReportLanguage::MsMy] {
            let mut report = input("x", "y", "");
            report.language = language;
            assert_eq!(build_report(report).unwrap().subject, REPORT_SUBJECT);
        }
    }

    #[test]
    fn labels_follow_language() {
        let mut report = input("x", "y", "");
        report.language = ReportLanguage::En;
        let body = build_report(report).unwrap().body_full;
        assert!(body.contains("What happened:"));
        assert!(body.contains("Diagnostics:"));
        assert!(!body.contains("Apa terjadi:"));
    }

    #[test]
    fn empty_steps_show_placeholder() {
        let body = build_report(input("x", "y", " ")).unwrap().body_full;
        assert!(body.contains("Langkah reproduksi:\nTidak diisi"));
    }

    #[test]
    fn diagnostic_keys_are_an_allowlist_without_sensitive_names() {
        let keys = [
            DiagnosticKey::AppVersion,
            DiagnosticKey::Platform,
            DiagnosticKey::OsVersion,
            DiagnosticKey::DeviceModel,
            DiagnosticKey::ServiceStatus,
            DiagnosticKey::PermissionStatus,
            DiagnosticKey::RulesVersion,
            DiagnosticKey::PairingStatus,
            DiagnosticKey::LastError,
            DiagnosticKey::ReportTime,
        ];
        for key in keys {
            let name = format!("{key:?}").to_lowercase();
            for banned in [
                "token",
                "passphrase",
                "child",
                "device_name",
                "domain",
                "message",
                "location",
                "installed",
            ] {
                assert!(!name.contains(banned), "{name} memuat {banned}");
            }
        }
    }

    #[test]
    fn civil_date_conversion_is_correct() {
        assert_eq!(civil_from_days(0), (1970, 1, 1));
        assert_eq!(civil_from_days(20_444), (2025, 12, 22));
        assert_eq!(format_utc(0), "1970-01-01 00:00");
    }
}
