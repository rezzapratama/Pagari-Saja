import Foundation

/// Kunci teks Bantuan dan Laporan. Semua kunci wajib ada di tiga bahasa.
public enum HelpKey: String, CaseIterable, Sendable {
    case helpTitle
    case reportProblem
    case copyReport
    case about
    case language
    case supportEmail
    case version
    case reportTitle
    case kind
    case kindBug
    case kindFeature
    case kindData
    case kindOther
    case observed
    case expected
    case steps
    case impact
    case impactBlocked
    case impactAnnoying
    case impactMinor
    case preview
    case send
    case required
    case previewTitle
    case warning
    case noEmail
    case diagnostics
    case emptyDiagnostics
    case copied
    case copyFailed
    case tooLong
    case tooManyDiagnostics
    case pairingPaired
    case pairingPending
    case pairingUnpaired
    case remove
    case donation
    case donationHint
    case donationNoBrowser
    case donationCopy
    case donationCopied
    case donationClose
    case keyboardDone
    case homeDashboard
    case homeAddress
    case homeRules
    case homeBlockedApps
    case homeBlockedDomains
    case homeKeywords
    case homeTimeLimits
    case homeDowntime
    case homeZones
    case homeCapabilities
    case homeNoRules
    case checkDomain
    case checkDomainPlaceholder
    case check
    case checkRulesNotLoaded
    case checkBlocked
    case checkAllowed
    case refreshRules
    case unpair
    case iosLimitNote
    case pairingDashboard
    case pairingAddressHint
    case pairingPort
    case pairingSection
    case pairingCode
    case pairingDeviceName
    case pairButton
    case pairingNote
    case contentTitle
}

/// Terjemahan kecil di dalam app. Indonesia adalah sumber dan cadangan.
public enum HelpText {
    public static func text(_ key: HelpKey, _ language: AppLanguage) -> String {
        table[language]?[key] ?? table[.indonesian]?[key] ?? key.rawValue
    }

    private static let table: [AppLanguage: [HelpKey: String]] = [
        .indonesian: [
            .helpTitle: "Bantuan",
            .reportProblem: "Laporkan masalah",
            .copyReport: "Salin laporan",
            .about: "Tentang",
            .language: "Bahasa",
            .supportEmail: "Email dukungan",
            .version: "Versi %@",
            .reportTitle: "Laporkan masalah",
            .kind: "Jenis",
            .kindBug: "Bug",
            .kindFeature: "Saran fitur",
            .kindData: "Data salah",
            .kindOther: "Lainnya",
            .observed: "Apa terjadi",
            .expected: "Apa diharapkan",
            .steps: "Langkah reproduksi (opsional)",
            .impact: "Dampak",
            .impactBlocked: "Tidak bisa dipakai",
            .impactAnnoying: "Mengganggu",
            .impactMinor: "Kecil",
            .preview: "Pratinjau",
            .send: "Kirim",
            .required: "Wajib diisi",
            .previewTitle: "Pratinjau laporan",
            .warning: "Email dikirim dari akun email Anda sendiri. Periksa isi sebelum kirim.",
            .noEmail: "Tidak ada app email. Salin laporan.",
            .diagnostics: "Diagnostik",
            .emptyDiagnostics: "Tidak ada data diagnostik",
            .copied: "Laporan disalin",
            .copyFailed: "Tidak dapat menyalin laporan",
            .tooLong: "Teks terlalu panjang. Maksimum 4000 karakter.",
            .tooManyDiagnostics: "Terlalu banyak data diagnostik.",
            .pairingPaired: "Terpasang",
            .pairingPending: "Menunggu",
            .pairingUnpaired: "Belum dipasangkan",
            .remove: "Hapus",
            .homeDashboard: "Dashboard",
            .homeAddress: "Alamat",
            .homeRules: "Aturan dari dashboard",
            .homeBlockedApps: "Aplikasi diblokir",
            .homeBlockedDomains: "Domain diblokir",
            .homeKeywords: "Kata kunci",
            .homeTimeLimits: "Batas waktu",
            .homeDowntime: "Jadwal downtime",
            .homeZones: "Zona",
            .homeCapabilities: "Fitur aktif",
            .homeNoRules: "Belum ada aturan yang ditarik.",
            .checkDomain: "Periksa domain",
            .checkDomainPlaceholder: "mis. contoh.com atau https://...",
            .check: "Periksa",
            .checkRulesNotLoaded: "Aturan belum dimuat.",
            .checkBlocked: "Diblokir: %@",
            .checkAllowed: "Diizinkan: %@",
            .refreshRules: "Tarik ulang aturan",
            .unpair: "Hapus pairing di perangkat ini",
            .iosLimitNote: "iOS tidak memberi Pagari izin memblokir aplikasi lain tanpa entitlement Family Controls dari Apple.",
            .pairingDashboard: "Dashboard",
            .pairingAddressHint: "Alamat, mis. 192.168.1.5",
            .pairingPort: "Port",
            .pairingSection: "Pairing",
            .pairingCode: "Kode 6 digit",
            .pairingDeviceName: "Nama perangkat",
            .pairButton: "Pasangkan",
            .pairingNote: "Aplikasi ini belum bisa memblokir aplikasi lain di iOS. Pairing hanya menyinkronkan aturan dan status.",
            .contentTitle: "Pagari",
            .donation: "Donasi",
            .donationHint: "Sukarela. Semua fitur tetap tersedia tanpa donasi.",
            .donationNoBrowser: "Tidak ada browser. Salin tautan dan buka manual.",
            .donationCopy: "Salin tautan",
            .donationCopied: "Tautan disalin",
            .donationClose: "Tutup",
            .keyboardDone: "Selesai",
        ],
        .english: [
            .helpTitle: "Help",
            .reportProblem: "Report a problem",
            .copyReport: "Copy report",
            .about: "About",
            .language: "Language",
            .supportEmail: "Support email",
            .version: "Version %@",
            .reportTitle: "Report a problem",
            .kind: "Type",
            .kindBug: "Bug",
            .kindFeature: "Feature request",
            .kindData: "Wrong data",
            .kindOther: "Other",
            .observed: "What happened",
            .expected: "What was expected",
            .steps: "Steps to reproduce (optional)",
            .impact: "Impact",
            .impactBlocked: "Cannot be used",
            .impactAnnoying: "Annoying",
            .impactMinor: "Minor",
            .preview: "Preview",
            .send: "Send",
            .required: "Required",
            .previewTitle: "Report preview",
            .warning: "The email is sent from your own email account. Check the content before sending.",
            .noEmail: "No email app. Copy the report.",
            .diagnostics: "Diagnostics",
            .emptyDiagnostics: "No diagnostic data",
            .copied: "Report copied",
            .copyFailed: "Could not copy the report",
            .tooLong: "Text is too long. Maximum 4000 characters.",
            .tooManyDiagnostics: "Too much diagnostic data.",
            .pairingPaired: "Paired",
            .pairingPending: "Pending",
            .pairingUnpaired: "Not paired",
            .remove: "Remove",
            .homeDashboard: "Dashboard",
            .homeAddress: "Address",
            .homeRules: "Rules from dashboard",
            .homeBlockedApps: "Blocked apps",
            .homeBlockedDomains: "Blocked domains",
            .homeKeywords: "Keywords",
            .homeTimeLimits: "Time limits",
            .homeDowntime: "Downtime schedule",
            .homeZones: "Zones",
            .homeCapabilities: "Active features",
            .homeNoRules: "No rules pulled yet.",
            .checkDomain: "Check domain",
            .checkDomainPlaceholder: "e.g. example.com or https://...",
            .check: "Check",
            .checkRulesNotLoaded: "Rules not loaded yet.",
            .checkBlocked: "Blocked: %@",
            .checkAllowed: "Allowed: %@",
            .refreshRules: "Pull rules again",
            .unpair: "Remove pairing on this device",
            .iosLimitNote: "iOS does not let Pagari block other apps without Family Controls from Apple.",
            .pairingDashboard: "Dashboard",
            .pairingAddressHint: "Address, e.g. 192.168.1.5",
            .pairingPort: "Port",
            .pairingSection: "Pairing",
            .pairingCode: "6-digit code",
            .pairingDeviceName: "Device name",
            .pairButton: "Pair",
            .pairingNote: "This app cannot block other apps on iOS yet. Pairing only syncs rules and status.",
            .contentTitle: "Pagari",
            .donation: "Donate",
            .donationHint: "Optional. All features stay available without a donation.",
            .donationNoBrowser: "No browser. Copy the link and open it manually.",
            .donationCopy: "Copy link",
            .donationCopied: "Link copied",
            .donationClose: "Close",
            .keyboardDone: "Done",
        ],
        .malay: [
            .helpTitle: "Bantuan",
            .reportProblem: "Laporkan masalah",
            .copyReport: "Salin laporan",
            .about: "Tentang",
            .language: "Bahasa",
            .supportEmail: "E-mel sokongan",
            .version: "Versi %@",
            .reportTitle: "Laporkan masalah",
            .kind: "Jenis",
            .kindBug: "Pepijat",
            .kindFeature: "Cadangan ciri",
            .kindData: "Data salah",
            .kindOther: "Lain-lain",
            .observed: "Apa yang berlaku",
            .expected: "Apa yang dijangka",
            .steps: "Langkah menghasilkan semula (pilihan)",
            .impact: "Kesan",
            .impactBlocked: "Tidak boleh digunakan",
            .impactAnnoying: "Mengganggu",
            .impactMinor: "Kecil",
            .preview: "Pratonton",
            .send: "Hantar",
            .required: "Wajib diisi",
            .previewTitle: "Pratonton laporan",
            .warning: "E-mel dihantar dari akaun e-mel anda sendiri. Periksa kandungan sebelum hantar.",
            .noEmail: "Tiada app e-mel. Salin laporan.",
            .diagnostics: "Diagnostik",
            .emptyDiagnostics: "Tiada data diagnostik",
            .copied: "Laporan disalin",
            .copyFailed: "Tidak dapat menyalin laporan",
            .tooLong: "Teks terlalu panjang. Maksimum 4000 aksara.",
            .tooManyDiagnostics: "Terlalu banyak data diagnostik.",
            .pairingPaired: "Dipasangkan",
            .pairingPending: "Menunggu",
            .pairingUnpaired: "Belum dipasangkan",
            .remove: "Buang",
            .homeDashboard: "Papan pemuka",
            .homeAddress: "Alamat",
            .homeRules: "Peraturan dari papan pemuka",
            .homeBlockedApps: "App disekat",
            .homeBlockedDomains: "Domain disekat",
            .homeKeywords: "Kata kunci",
            .homeTimeLimits: "Had masa",
            .homeDowntime: "Jadual waktu henti",
            .homeZones: "Zon",
            .homeCapabilities: "Ciri aktif",
            .homeNoRules: "Belum ada peraturan ditarik.",
            .checkDomain: "Semak domain",
            .checkDomainPlaceholder: "cth. contoh.com atau https://...",
            .check: "Semak",
            .checkRulesNotLoaded: "Peraturan belum dimuat.",
            .checkBlocked: "Disekat: %@",
            .checkAllowed: "Dibenarkan: %@",
            .refreshRules: "Tarik peraturan semula",
            .unpair: "Buang pairing pada peranti ini",
            .iosLimitNote: "iOS tidak membenarkan Pagari menyekat app lain tanpa Family Controls daripada Apple.",
            .pairingDashboard: "Papan pemuka",
            .pairingAddressHint: "Alamat, cth. 192.168.1.5",
            .pairingPort: "Port",
            .pairingSection: "Pairing",
            .pairingCode: "Kod 6 digit",
            .pairingDeviceName: "Nama peranti",
            .pairButton: "Pasangkan",
            .pairingNote: "App ini belum boleh menyekat app lain di iOS. Pairing hanya menyegerakkan peraturan dan status.",
            .contentTitle: "Pagari",
            .donation: "Derma",
            .donationHint: "Sukarela. Semua ciri kekal tersedia tanpa derma.",
            .donationNoBrowser: "Tiada pelayar. Salin pautan dan buka secara manual.",
            .donationCopy: "Salin pautan",
            .donationCopied: "Pautan disalin",
            .donationClose: "Tutup",
            .keyboardDone: "Selesai",
        ],
    ]
}
