import Foundation
import Observation
import PagariKit

/// Preferensi bahasa: simpan di UserDefaults, terapkan langsung.
@MainActor
@Observable
final class LanguageStore {
    private let defaults: UserDefaults
    var language: AppLanguage

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        language = LanguagePreference.resolve(
            stored: defaults.string(forKey: LanguagePreference.storageKey),
            system: Locale.preferredLanguages.first
        )
    }

    var locale: Locale { Locale(identifier: language.rawValue) }

    func select(_ newLanguage: AppLanguage) {
        language = newLanguage
        defaults.set(newLanguage.rawValue, forKey: LanguagePreference.storageKey)
    }
}
