import PagariKit
import SwiftUI

/// Daftar Bantuan: laporan, bahasa, dan Tentang.
struct HelpView: View {
    @Environment(LanguageStore.self) private var languageStore
    let paired: Bool
    let rulesVersion: UInt64?
    let lastError: String?

    private var language: AppLanguage { languageStore.language }

    var body: some View {
        Form {
            Section(HelpText.text(.helpTitle, language)) {
                NavigationLink(HelpText.text(.reportProblem, language)) {
                    ReportView(paired: paired, rulesVersion: rulesVersion, lastError: lastError)
                }
                #if !STORE_BUILD
                NavigationLink(HelpText.text(.donation, language)) {
                    DonationView()
                }
                #endif
            }

            Section(HelpText.text(.language, language)) {
                Picker(HelpText.text(.language, language), selection: Binding(
                    get: { languageStore.language },
                    set: { languageStore.select($0) }
                )) {
                    ForEach(AppLanguage.allCases, id: \.self) { item in
                        Text(item.displayName).tag(item)
                    }
                }
                .pickerStyle(.inline)
                .labelsHidden()
            }

            Section(HelpText.text(.about, language)) {
                LabeledContent(
                    HelpText.text(.version, language).replacingOccurrences(of: " %@", with: ""),
                    value: Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
                )
                LabeledContent(HelpText.text(.supportEmail, language), value: SupportContact.email)
            }
        }
        .navigationTitle(HelpText.text(.helpTitle, language))
    }
}
