package org.openparentalguard.agent

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.report.Diagnostics
import org.openparentalguard.agent.sync.Capabilities
import org.openparentalguard.agent.sync.Consent
import org.openparentalguard.agent.ui.LanguageStore
import uniffi.opg_core.DiagnosticKey

@RunWith(AndroidJUnit4::class)
class LocalizationActivityTest {
    private val base: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun systemLocale(tag: String): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList.forLanguageTags(tag))
        return base.createConfigurationContext(config)
    }

    private fun withStoredLanguage(tag: String, block: () -> Unit) {
        val prefs = base.getSharedPreferences(LanguageStore.PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getString(LanguageStore.KEY, null)
        prefs.edit().putString(LanguageStore.KEY, tag).commit()
        try {
            block()
        } finally {
            prefs.edit().apply {
                if (previous == null) remove(LanguageStore.KEY) else putString(LanguageStore.KEY, previous)
            }.commit()
        }
    }

    private fun privacyText(context: Context): String =
        context.resources.openRawResource(R.raw.privacy).bufferedReader().use { it.readText() }

    @Test
    fun consentNoticeUsesSelectedLanguage() {
        val caps = Capabilities(
            location = true,
            comms = true,
            keywords = true,
            web = true,
            notifications = true,
        )
        withStoredLanguage("id") {
            val text = Consent.notice(base, caps)
            assertEquals(
                "Orang tua dapat melihat: penggunaan aplikasi dan waktu layar, lokasi, " +
                    "log panggilan & SMS serta kontak, peringatan kata kunci, filter web, ringkasan notifikasi",
                text,
            )
            assertFalse(text.contains("Parental Guard"))
        }
        withStoredLanguage("en") {
            assertEquals(
                "Your parent can see: app use and screen time, location, call & SMS log and contacts, " +
                    "keyword alerts, web filter, notification summary",
                Consent.notice(base, caps),
            )
        }
        withStoredLanguage("ms-MY") {
            assertEquals(
                "Ibu bapa anda boleh melihat: penggunaan app dan masa skrin, lokasi, " +
                    "log panggilan & SMS serta kenalan, isyarat kata kunci, penapis web, ringkasan pemberitahuan",
                Consent.notice(base, caps),
            )
        }
    }

    @Test
    fun diagnosticsUseLocalizedServiceAndPermissionValues() {
        for (tag in listOf("id", "en", "ms-MY")) {
            withStoredLanguage(tag) {
                val strings = LanguageStore.wrap(base)
                val items = Diagnostics.collect(base)
                val service = items.first { it.key == DiagnosticKey.SERVICE_STATUS }.value
                val permissions = items.first { it.key == DiagnosticKey.PERMISSION_STATUS }.value

                assertTrue(
                    "label layanan harus mengikuti bahasa $tag: $service",
                    service.contains(strings.getString(R.string.diag_service_accessibility)),
                )
                assertTrue(
                    "nilai on/off harus mengikuti bahasa $tag: $service",
                    service.contains("=" + strings.getString(R.string.diag_on)) ||
                        service.contains("=" + strings.getString(R.string.diag_off)),
                )
                assertFalse("kunci Inggris mentah tidak boleh tampil: $service", service.contains("accessibility="))
                assertTrue(
                    "nama izin lokasi harus mengikuti bahasa $tag: $permissions",
                    permissions.contains(strings.getString(R.string.diag_perm_location)),
                )
                assertFalse("nama izin Inggris mentah tidak boleh tampil: $permissions", permissions.contains("notification="))
            }
        }
    }

    @Test
    fun privacyDocumentUsesSelectedLanguage() {
        withStoredLanguage("id") {
            val indonesian = privacyText(LanguageStore.wrap(base))
            assertTrue(indonesian.startsWith("# Kebijakan Privasi"))
            assertFalse(indonesian.contains("## English"))
        }
        withStoredLanguage("en") {
            val english = privacyText(LanguageStore.wrap(base))
            assertTrue(english.startsWith("# Privacy Policy"))
            assertFalse(english.contains("Kebijakan Privasi"))
        }
        withStoredLanguage("ms-MY") {
            val malay = privacyText(LanguageStore.wrap(base))
            assertTrue(malay.startsWith("# Dasar Privasi"))
            assertFalse(malay.contains("Kebijakan Privasi"))
        }
    }

    @Test
    fun systemFacingCopyIsLocalized() {
        withStoredLanguage("id") {
            val strings = LanguageStore.wrap(base)
            assertEquals("Batal", strings.getString(R.string.cancel))
            assertEquals(
                "Dijeda oleh orang tua melalui Pagari Saja.",
                strings.getString(R.string.device_owner_support_message),
            )
            assertEquals(
                "Situs diblokir oleh Pagari Saja: example.com",
                strings.getString(R.string.site_blocked, "example.com"),
            )
        }
        withStoredLanguage("en") {
            val strings = LanguageStore.wrap(base)
            assertEquals("Cancel", strings.getString(R.string.cancel))
            assertEquals(
                "Site blocked by Pagari Saja: example.com",
                strings.getString(R.string.site_blocked, "example.com"),
            )
        }
        withStoredLanguage("ms-MY") {
            val strings = LanguageStore.wrap(base)
            assertEquals(
                "Laman disekat oleh Pagari Saja: example.com (judi)",
                strings.getString(R.string.site_blocked_category, "example.com", "judi"),
            )
        }
    }

    @Test
    fun storedLanguageWinsForServiceLikeContext() {
        withStoredLanguage("en") {
            val systemIndonesian = systemLocale("id")
            assertEquals("Batal", systemIndonesian.getString(R.string.cancel))
            assertEquals("en", LanguageStore.current(systemIndonesian))

            val wrapped = LanguageStore.wrap(systemIndonesian)
            assertEquals("Cancel", wrapped.getString(R.string.cancel))
            assertEquals("Pagari Saja is active", wrapped.getString(R.string.sync_notice_title))

            val caps = Capabilities(location = true, comms = true, keywords = true)
            assertEquals(
                "Your parent can see: app use and screen time, location, call & SMS log and contacts, keyword alerts",
                Consent.notice(systemIndonesian, caps),
            )
            val service = Diagnostics.collect(systemIndonesian)
                .first { it.key == DiagnosticKey.SERVICE_STATUS }.value
            assertTrue("diagnostik layanan harus memakai bahasa tersimpan: $service", service.contains("Accessibility="))
        }
    }
}
