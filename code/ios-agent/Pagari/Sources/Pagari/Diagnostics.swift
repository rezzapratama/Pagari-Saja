import AVFoundation
import Foundation
import PagariKit
import PolicyCore
#if canImport(UIKit)
import UIKit
#endif

/// Diagnostik yang boleh masuk laporan. Tanpa nama perangkat, token, atau lokasi.
enum DeviceDiagnostics {
    static func collect(
        paired: Bool,
        language: AppLanguage,
        rulesVersion: UInt64?,
        lastError: String?
    ) -> [DiagnosticItem] {
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
        let os = ProcessInfo.processInfo.operatingSystemVersion
        let camera = cameraStatus()
        let notification = notificationStatus()
        var items = [
            DiagnosticItem(key: .appVersion, value: version),
            DiagnosticItem(key: .platform, value: "iOS"),
            DiagnosticItem(key: .osVersion, value: "\(os.majorVersion).\(os.minorVersion).\(os.patchVersion)"),
            DiagnosticItem(key: .permissionStatus, value: "camera=\(camera); notification=\(notification)"),
            DiagnosticItem(
                key: .pairingStatus,
                value: HelpText.text(paired ? .pairingPaired : .pairingUnpaired, language)
            ),
        ]
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: language.rawValue)
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        items.append(DiagnosticItem(key: .reportTime, value: formatter.string(from: Date())))
        if let rulesVersion {
            items.append(DiagnosticItem(key: .rulesVersion, value: "\(rulesVersion)"))
        }
        if let lastError, !lastError.isEmpty {
            items.append(DiagnosticItem(key: .lastError, value: String(lastError.prefix(160))))
        }
        return items
    }

    private static func cameraStatus() -> String {
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized: "on"
        case .denied, .restricted: "off"
        case .notDetermined: "unset"
        @unknown default: "unknown"
        }
    }

    private static func notificationStatus() -> String {
        #if canImport(UIKit)
        UIApplication.shared.isRegisteredForRemoteNotifications ? "on" : "off"
        #else
        "n/a"
        #endif
    }
}
