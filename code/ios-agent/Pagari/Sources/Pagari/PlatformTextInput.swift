import SwiftUI

/// `Form` with platform behavior. On iOS the keyboard dismisses interactively while scrolling,
/// which keeps every field reachable in landscape and on iPad multitasking sizes.
struct PagariForm<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        Form { content }.pagariKeyboardDismiss()
    }
}

extension View {
    @ViewBuilder
    func pagariKeyboardDismiss() -> some View {
        #if os(iOS)
        scrollDismissesKeyboard(.interactively)
        #else
        self
        #endif
    }
}

extension View {
    /// Traits keyboard iOS saja. macOS tidak punya `keyboardType`, jadi build macOS tetap aman.
    @ViewBuilder
    func pagariTextInput(url: Bool = false, numeric: Bool = false, caps: Bool = false) -> some View {
        #if os(iOS)
        if numeric {
            keyboardType(.numberPad)
        } else if url {
            keyboardType(.URL).textInputAutocapitalization(.never)
        } else if caps {
            textInputAutocapitalization(.characters)
        } else {
            self
        }
        #else
        self
        #endif
    }
}
