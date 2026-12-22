import Foundation

/// Bahasa antarmuka yang didukung. Indonesia adalah default.
public enum AppLanguage: String, CaseIterable, Sendable {
    case indonesian = "id"
    case english = "en"
    case malay = "ms-MY"

    /// Nama bahasa selalu ditulis dalam bahasa itu sendiri.
    public var displayName: String {
        switch self {
        case .indonesian: "Indonesia"
        case .english: "English"
        case .malay: "Bahasa Melayu"
        }
    }
}

/// Aturan prioritas bahasa: pilihan tersimpan, lalu bahasa sistem, lalu Indonesia.
/// Lihat specs/017-help-report-menu/contracts/language-preference.md.
public enum LanguagePreference {
    public static let storageKey = "ui_language"

    public static func normalize(_ tag: String?) -> AppLanguage? {
        guard let raw = tag?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased(),
              !raw.isEmpty else { return nil }
        let value = raw.replacingOccurrences(of: "_", with: "-")
        if value == "id" || value.hasPrefix("id-") || value == "in" || value.hasPrefix("in-") {
            return .indonesian
        }
        if value == "en" || value.hasPrefix("en-") {
            return .english
        }
        if value == "ms" || value.hasPrefix("ms-") {
            return .malay
        }
        return nil
    }

    public static func resolve(stored: String?, system: String?) -> AppLanguage {
        normalize(stored) ?? normalize(system) ?? .indonesian
    }
}
