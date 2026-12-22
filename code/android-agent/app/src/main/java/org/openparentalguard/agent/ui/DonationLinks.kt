package org.openparentalguard.agent.ui

/** Satu tautan donasi resmi. URL publik, bukan rahasia. */
data class DonationLink(val id: String, val label: String, val url: String)

/** Tautan donasi tetap. Jangan ambil dari masukan pengguna. */
object DonationLinks {
    const val DANA_URL =
        "https://m.dana.id/n/link/minta?full_url=https://qr.dana.id/v1/281012012020070891395810"
    const val PAYPAL_URL = "https://www.paypal.com/ncp/payment/WRXSP6NTTDZX6"

    val all: List<DonationLink> = listOf(
        DonationLink(id = "dana", label = "DANA", url = DANA_URL),
        DonationLink(id = "paypal", label = "PayPal", url = PAYPAL_URL),
    )
}
