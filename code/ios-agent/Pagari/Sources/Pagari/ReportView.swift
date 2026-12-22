import PagariKit
import PolicyCore
import SwiftUI
#if canImport(UIKit)
import UIKit
#else
import AppKit
#endif

/// Formulir laporan, pratinjau yang dapat diedit, kirim, dan salin.
struct ReportView: View {
    @Environment(LanguageStore.self) private var languageStore
    let paired: Bool
    let rulesVersion: UInt64?
    let lastError: String?

    @State private var kind: ReportKind = .bug
    @State private var impact: ReportImpact = .annoying
    @State private var observed = ""
    @State private var expected = ""
    @State private var steps = ""
    @State private var excluded: Set<Int> = []
    @State private var rendered: RenderedReport?
    @State private var errorText: String?
    @State private var showShare = false
    @State private var shareItems: [Any] = []
    @State private var shareSubject = ""

    private var language: AppLanguage { languageStore.language }
    private var diagnostics: [DiagnosticItem] {
        DeviceDiagnostics.collect(
            paired: paired,
            language: language,
            rulesVersion: rulesVersion,
            lastError: lastError
        )
    }

    var body: some View {
        PagariForm {
            Section(HelpText.text(.reportTitle, language)) {
                Picker(HelpText.text(.kind, language), selection: $kind) {
                    Text(HelpText.text(.kindBug, language)).tag(ReportKind.bug)
                    Text(HelpText.text(.kindFeature, language)).tag(ReportKind.feature)
                    Text(HelpText.text(.kindData, language)).tag(ReportKind.dataError)
                    Text(HelpText.text(.kindOther, language)).tag(ReportKind.other)
                }
                TextField(HelpText.text(.observed, language), text: $observed, axis: .vertical)
                    .lineLimit(3...6)
                TextField(HelpText.text(.expected, language), text: $expected, axis: .vertical)
                    .lineLimit(3...6)
                TextField(HelpText.text(.steps, language), text: $steps, axis: .vertical)
                    .lineLimit(2...4)
                Picker(HelpText.text(.impact, language), selection: $impact) {
                    Text(HelpText.text(.impactBlocked, language)).tag(ReportImpact.blocked)
                    Text(HelpText.text(.impactAnnoying, language)).tag(ReportImpact.annoying)
                    Text(HelpText.text(.impactMinor, language)).tag(ReportImpact.minor)
                }
            }

            Section(HelpText.text(.diagnostics, language)) {
                if diagnostics.isEmpty {
                    Text(HelpText.text(.emptyDiagnostics, language))
                }
                ForEach(Array(diagnostics.enumerated()), id: \.offset) { index, item in
                    Toggle(
                        "\(String(describing: item.key)): \(item.value)",
                        isOn: Binding(
                            get: { !excluded.contains(index) },
                            set: { on in
                                if on { excluded.remove(index) } else { excluded.insert(index) }
                            }
                        )
                    )
                }
            }

            Section {
                Text(HelpText.text(.warning, language))
                    .font(.footnote)
                Button(HelpText.text(.preview, language)) { preview() }
                if let errorText {
                    Text(errorText).foregroundStyle(.red)
                }
                if let rendered {
                    Text(rendered.bodySummary)
                        .font(.footnote.monospaced())
                }
                Button(HelpText.text(.send, language)) { send() }
                    .disabled(rendered == nil)
                Button(HelpText.text(.copyReport, language)) { copy() }
                    .disabled(rendered == nil)
            }
        }
        .navigationTitle(HelpText.text(.reportTitle, language))
        .onChange(of: observed) { _, _ in invalidatePreview() }
        .onChange(of: expected) { _, _ in invalidatePreview() }
        .onChange(of: steps) { _, _ in invalidatePreview() }
        .onChange(of: kind) { _, _ in invalidatePreview() }
        .onChange(of: impact) { _, _ in invalidatePreview() }
        .onChange(of: excluded) { _, _ in invalidatePreview() }
        .sheet(isPresented: $showShare) {
            #if canImport(UIKit)
            ShareSheet(items: shareItems, subject: shareSubject)
            #else
            EmptyView()
            #endif
        }
    }

    private func preview() {
        do {
            rendered = try buildReport(input: makeInput())
            errorText = nil
        } catch let error as ReportError {
            rendered = nil
            errorText = message(for: error)
        } catch {
            rendered = nil
            errorText = error.localizedDescription
        }
    }

    /// Isi berubah: pratinjau lama tidak boleh dikirim.
    private func invalidatePreview() {
        rendered = nil
        errorText = nil
    }

    private func makeInput() -> ReportInput {
        ReportInput(
            draft: ReportDraft(
                kind: kind,
                observed: observed,
                expected: expected,
                steps: steps,
                impact: impact
            ),
            diagnostics: diagnostics.enumerated()
                .filter { !excluded.contains($0.offset) }
                .map(\.element),
            language: language.reportLanguage,
            generatedAtMs: Int64(Date().timeIntervalSince1970 * 1000)
        )
    }

    private func message(for error: ReportError) -> String {
        switch error {
        case .EmptyObserved:
            "\(HelpText.text(.observed, language)): \(HelpText.text(.required, language))"
        case .EmptyExpected:
            "\(HelpText.text(.expected, language)): \(HelpText.text(.required, language))"
        case .TooLong:
            HelpText.text(.tooLong, language)
        case .TooManyDiagnostics:
            HelpText.text(.tooManyDiagnostics, language)
        }
    }

    private func send() {
        guard let report = rendered else { return }
        var items: [Any] = [report.bodySummary]
        if report.needsAttachment {
            let url = FileManager.default.temporaryDirectory
                .appendingPathComponent(report.attachmentName)
            // Gagal menulis berkas tidak menghalangi ringkasan terkirim.
            if (try? report.bodyFull.write(to: url, atomically: true, encoding: .utf8)) != nil {
                items.append(url)
            }
        }
        shareItems = items
        shareSubject = report.subject
        showShare = true
    }

    private func copy() {
        guard let report = rendered else { return }
        #if canImport(UIKit)
        UIPasteboard.general.string = report.bodyFull
        #else
        NSPasteboard.general.clearContents()
        NSPasteboard.general.setString(report.bodyFull, forType: .string)
        #endif
    }
}

extension AppLanguage {
    var reportLanguage: ReportLanguage {
        switch self {
        case .indonesian: .id
        case .english: .en
        case .malay: .msMy
        }
    }
}

/// Share sheet sistem. Subjek diisi lewat kunci `subject` milik UIActivityViewController.
#if canImport(UIKit)
struct ShareSheet: UIViewControllerRepresentable {
    let items: [Any]
    let subject: String

    func makeUIViewController(context: Context) -> UIActivityViewController {
        let controller = UIActivityViewController(activityItems: items, applicationActivities: nil)
        controller.setValue(subject, forKey: "subject")
        return controller
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}
#endif
