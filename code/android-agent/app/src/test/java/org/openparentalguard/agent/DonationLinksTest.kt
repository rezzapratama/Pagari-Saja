package org.openparentalguard.agent.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DonationLinksTest {
    @Test
    fun linksAreFixedAndOrdered() {
        assertEquals(listOf("dana", "paypal"), DonationLinks.all.map { it.id })
        assertEquals(DonationLinks.DANA_URL, DonationLinks.all[0].url)
        assertEquals(DonationLinks.PAYPAL_URL, DonationLinks.all[1].url)
    }

    @Test
    fun linksUseHttpsAndExpectedHosts() {
        DonationLinks.all.forEach { link ->
            assertTrue(link.url, link.url.startsWith("https://"))
        }
        assertTrue(DonationLinks.DANA_URL, DonationLinks.DANA_URL.startsWith("https://m.dana.id/"))
        assertTrue(DonationLinks.PAYPAL_URL, DonationLinks.PAYPAL_URL.startsWith("https://www.paypal.com/"))
    }
}
