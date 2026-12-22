#if !STORE_BUILD
import PagariKit
import SwiftUI
#if canImport(UIKit)
import UIKit
#else
import AppKit
#endif

/// Layar donasi: dua tautan resmi. App tidak memproses pembayaran.
struct DonationView: View {
    @Environment(LanguageStore.self) private var languageStore
    @Environment(\.openURL) private var openURL
    @State private var failedURL: URL?
    @State private var status: String?

    private var language: AppLanguage { languageStore.language }

    var body: some View {
        PagariForm {
            Section(HelpText.text(.donation, language)) {
                Text(HelpText.text(.donationHint, language))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                ForEach(DonationLink.allCases) { link in
                    Button {
                        open(link.url)
                    } label: {
                        HStack {
                            Text(link.label)
                            Spacer()
                            Image(systemName: "arrow.up.right.square")
                                .accessibilityHidden(true)
                        }
                    }
                }
                if let status {
                    Text(status)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
        }
        .navigationTitle(HelpText.text(.donation, language))
        .alert(
            HelpText.text(.donationNoBrowser, language),
            isPresented: Binding(
                get: { failedURL != nil },
                set: { if !$0 { failedURL = nil } }
            )
        ) {
            Button(HelpText.text(.donationCopy, language)) { copyFailedLink() }
            Button(HelpText.text(.donationClose, language), role: .cancel) { failedURL = nil }
        }
    }

    private func open(_ url: URL) {
        status = nil
        openURL(url) { accepted in
            if !accepted { failedURL = url }
        }
    }

    private func copyFailedLink() {
        guard let url = failedURL else { return }
        #if canImport(UIKit)
        UIPasteboard.general.string = url.absoluteString
        #else
        NSPasteboard.general.clearContents()
        NSPasteboard.general.setString(url.absoluteString, forType: .string)
        #endif
        status = HelpText.text(.donationCopied, language)
        failedURL = nil
    }
}
#endif
