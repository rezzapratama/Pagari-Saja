package org.openparentalguard.agent.ui

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Bahasa antarmuka: pilihan tersimpan menang, lalu bahasa sistem, lalu Indonesia.
 * Lihat specs/017-help-report-menu/contracts/language-preference.md.
 */
object LanguageStore {
    const val PREFS = "pagari_ui"
    const val KEY = "ui_language"
    const val DEFAULT = "id"
    val SUPPORTED = listOf("id", "en", "ms-MY")

    fun normalize(tag: String?): String? {
        val value = tag?.trim()?.replace('_', '-')?.lowercase() ?: return null
        if (value.isEmpty()) return null
        return when {
            value == "id" || value.startsWith("id-") || value == "in" || value.startsWith("in-") -> "id"
            value == "en" || value.startsWith("en-") -> "en"
            value == "ms" || value.startsWith("ms-") -> "ms-MY"
            else -> null
        }
    }

    fun resolve(stored: String?, systemTag: String?): String =
        normalize(stored) ?: normalize(systemTag) ?: DEFAULT

    fun stored(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)

    fun current(context: Context): String =
        resolve(stored(context), LocaleListCompat.getDefault().toLanguageTags())

    fun set(context: Context, code: String) {
        val normalized = normalize(code) ?: DEFAULT
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, normalized)
            .apply()
        apply(normalized)
    }

    fun apply(code: String) {
        val locales = LocaleListCompat.forLanguageTags(code)
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    /** Dipanggil saat start. Tidak mengubah apa pun bila belum ada pilihan. */
    fun restore(context: Context) {
        stored(context)?.let { apply(resolve(it, null)) }
    }

    /** Bungkus context aktivitas dengan locale pilihan pengguna. */
    fun wrap(base: Context): Context {
        val locales = LocaleList.forLanguageTags(current(base))
        val config = Configuration(base.resources.configuration)
        config.setLocales(locales)
        return base.createConfigurationContext(config)
    }
}
