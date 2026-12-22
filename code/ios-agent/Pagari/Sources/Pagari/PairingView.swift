import PagariKit
import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

@MainActor
private enum Defaults {
    static var deviceName: String {
        #if canImport(UIKit)
        UIDevice.current.name
        #else
        "Perangkat"
        #endif
    }
}

struct PairingView: View {
    @Environment(LanguageStore.self) private var languageStore
    private var language: AppLanguage { languageStore.language }
    let state: AppState

    @State private var host = ""
    @State private var port = "48219"
    @State private var code = ""
    @State private var deviceName = Defaults.deviceName
    @FocusState private var field: Field?

    private enum Field { case port, code }

    private var portValue: Int? { Int(port) }

    var body: some View {
        PagariForm {
            Section(HelpText.text(.pairingDashboard, language)) {
                TextField(HelpText.text(.pairingAddressHint, language), text: $host)
                    .autocorrectionDisabled()
                    .pagariTextInput(url: true)
                TextField(HelpText.text(.pairingPort, language), text: $port)
                    .pagariTextInput(numeric: true)
                    .focused($field, equals: .port)
            }
            Section(HelpText.text(.pairingSection, language)) {
                TextField(HelpText.text(.pairingCode, language), text: $code)
                    .pagariTextInput(caps: true)
                    .focused($field, equals: .code)
                TextField(HelpText.text(.pairingDeviceName, language), text: $deviceName)
            }
            if let message = state.message {
                Section { Text(message).font(.footnote) }
            }
            Section {
                Button {
                    guard let portValue else { return }
                    Task { await state.pair(host: host, port: portValue, code: code, deviceName: deviceName) }
                } label: {
                    HStack {
                        if state.busy { ProgressView() }
                        Text(HelpText.text(.pairButton, language))
                    }
                }
                .disabled(state.busy || host.isEmpty || code.isEmpty || portValue == nil)
            } footer: {
                Text(HelpText.text(.pairingNote, language))
            }
        }
        .toolbar {
            #if os(iOS)
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button(HelpText.text(.keyboardDone, language)) { field = nil }
            }
            #endif
        }
    }
}
