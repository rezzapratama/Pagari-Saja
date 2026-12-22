#if !STORE_BUILD
import Foundation

/// Tautan donasi resmi. URL publik, bukan rahasia.
enum DonationLink: String, CaseIterable, Identifiable {
    case dana
    case paypal

    var id: String { rawValue }

    var label: String {
        switch self {
        case .dana: "DANA"
        case .paypal: "PayPal"
        }
    }

    var url: URL {
        switch self {
        case .dana:
            URL(string: "https://m.dana.id/n/link/minta?full_url=https://qr.dana.id/v1/281012012020070891395810")!
        case .paypal:
            URL(string: "https://www.paypal.com/ncp/payment/WRXSP6NTTDZX6")!
        }
    }
}
#endif
