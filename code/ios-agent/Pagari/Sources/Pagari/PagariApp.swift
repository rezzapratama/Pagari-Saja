import SwiftUI

@main
struct PagariApp: App {
    @State private var languageStore = LanguageStore()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environment(languageStore)
                .environment(\.locale, languageStore.locale)
        }
    }
}
