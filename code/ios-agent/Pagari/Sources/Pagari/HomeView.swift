import Foundation
import PagariKit
import SwiftUI
import PolicyCore

struct HomeView: View {
    @Environment(LanguageStore.self) private var languageStore
    private var language: AppLanguage { languageStore.language }
    let state: AppState
    @State private var domain = ""
    @State private var domainResult: String?

    var body: some View {
        PagariForm {
            if let endpoint = state.endpoint {
                Section(HelpText.text(.homeDashboard, language)) {
                    LabeledContent(HelpText.text(.homeAddress, language), value: "\(endpoint.host):\(endpoint.port)")
                }
            }
            Section(HelpText.text(.homeRules, language)) {
                if let summary = state.summary {
                    row(HelpText.text(.homeBlockedApps, language), summary.blockedPackages)
                    row(HelpText.text(.homeBlockedDomains, language), summary.blockedDomains)
                    row(HelpText.text(.homeKeywords, language), summary.keywords)
                    row(HelpText.text(.homeTimeLimits, language), summary.timeLimits)
                    row(HelpText.text(.homeDowntime, language), summary.downtimeWindows)
                    row(HelpText.text(.homeZones, language), summary.zones)
                    if !summary.capabilitiesOn.isEmpty {
                        LabeledContent(HelpText.text(.homeCapabilities, language), value: summary.capabilitiesOn.joined(separator: ", "))
                    }
                } else {
                    Text(HelpText.text(.homeNoRules, language)).font(.footnote)
                }
            }
            Section(HelpText.text(.checkDomain, language)) {
                TextField(HelpText.text(.checkDomainPlaceholder, language), text: $domain)
                    .autocorrectionDisabled()
                    .pagariTextInput(url: true)
                Button(HelpText.text(.check, language)) {
                    guard let decision = state.checkDomain(domain) else {
                        domainResult = HelpText.text(.checkRulesNotLoaded, language)
                        return
                    }
                    if decision.blocked {
                        domainResult = String(format: HelpText.text(.checkBlocked, language), decision.matchedDomain ?? decision.host)
                    } else {
                        domainResult = String(format: HelpText.text(.checkAllowed, language), decision.host)
                    }
                }
                .disabled(domain.isEmpty)
                if let domainResult {
                    Text(domainResult).font(.footnote)
                }
            }
            if let message = state.message {
                Section { Text(message).font(.footnote) }
            }
            Section(HelpText.text(.helpTitle, languageStore.language)) {
                NavigationLink(HelpText.text(.helpTitle, languageStore.language)) {
                    HelpView(
                        paired: state.isPaired,
                        rulesVersion: state.summary?.policyVersion,
                        lastError: state.message
                    )
                }
            }
            Section {
                Button(HelpText.text(.refreshRules, language)) { Task { await state.refresh() } }
                    .disabled(state.busy)
                Button(HelpText.text(.unpair, language), role: .destructive) { state.unpair() }
            } footer: {
                Text(HelpText.text(.iosLimitNote, language))
            }
        }
        .task { await state.refresh() }
        .refreshable { await state.refresh() }
    }

    private func row(_ title: String, _ value: Int) -> some View {
        LabeledContent(title, value: "\(value)")
    }
}
