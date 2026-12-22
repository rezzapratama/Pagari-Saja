import PagariKit
import SwiftUI

struct ContentView: View {
    @Environment(LanguageStore.self) private var languageStore
    @State private var state = AppState()

    var body: some View {
        NavigationStack {
            Group {
                if state.isPaired {
                    HomeView(state: state)
                } else {
                    PairingView(state: state)
                }
            }
            .navigationTitle(HelpText.text(.contentTitle, languageStore.language))
        }
    }
}
