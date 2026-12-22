import PagariKit
import SwiftUI

/// Daftar Bantuan: laporan, bahasa, dan Tentang.
///
/// Lebar regular memakai tata letak terbelah: daftar di kiri, isi di kanan.
/// Lebar compact tetap satu kolom dengan navigasi dorong.
struct HelpView: View {
    @Environment(LanguageStore.self) private var languageStore
    @Environment(\.horizontalSizeClass) private var sizeClass
    @State private var detail: HelpDetail = .report

    let paired: Bool
    let rulesVersion: UInt64?
    let lastError: String?

    private var language: AppLanguage { languageStore.language }

    var body: some View {
        Group {
            if sizeClass == .regular {
                splitLayout
            } else {
                stackLayout
            }
        }
        .navigationTitle(HelpText.text(.helpTitle, language))
    }

    private var splitLayout: some View {
        HStack(spacing: 0) {
            List {
                Section(HelpText.text(.helpTitle, language)) {
                    detailRow(.report, HelpText.text(.reportProblem, language), "exclamationmark.bubble")
                    #if !STORE_BUILD
                    detailRow(.donation, HelpText.text(.donation, language), "heart")
                    #endif
                }
                languageSection
                aboutSection
            }
            .listStyle(.sidebar)
            .frame(minWidth: 280, idealWidth: 320, maxWidth: 360)

            Divider()

            Group {
                switch detail {
                case .report:
                    ReportView(paired: paired, rulesVersion: rulesVersion, lastError: lastError)
                #if !STORE_BUILD
                case .donation:
                    DonationView()
                #endif
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    private func detailRow(_ value: HelpDetail, _ title: String, _ symbol: String) -> some View {
        Button {
            detail = value
        } label: {
            HStack {
                Label(title, systemImage: symbol)
                Spacer()
                if detail == value {
                    Image(systemName: "checkmark")
                }
            }
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(detail == value ? .isSelected : [])
    }

    private var stackLayout: some View {
        PagariForm {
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
            languageSection
            aboutSection
        }
    }

    private var languageSection: some View {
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
    }

    private var aboutSection: some View {
        Section(HelpText.text(.about, language)) {
            LabeledContent(
                HelpText.text(.version, language).replacingOccurrences(of: " %@", with: ""),
                value: Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
            )
            LabeledContent(HelpText.text(.supportEmail, language), value: SupportContact.email)
        }
    }
}

private enum HelpDetail: Hashable {
    case report
    #if !STORE_BUILD
    case donation
    #endif
}
