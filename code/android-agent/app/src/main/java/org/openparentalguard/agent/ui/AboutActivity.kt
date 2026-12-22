package org.openparentalguard.agent.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.R

/** AirDroid-style About surface: identity first, then support and app rows. */
class AboutActivity : PagariActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
        val padV = resources.getDimensionPixelSize(R.dimen.space_md)
        val gap = resources.getDimensionPixelSize(R.dimen.space_sm)

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            addView(TextView(this@AboutActivity).apply {
                text = "\u2039"
                textSize = 28f
                gravity = Gravity.CENTER
                minWidth = resources.getDimensionPixelSize(R.dimen.touch_target)
                minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
                setPadding(0, 0, gap, 0)
                contentDescription = getString(R.string.back)
                setOnClickListener {
                    finish()
                    navigateFade()
                }
            })
            addView(TextView(this@AboutActivity).apply {
                text = getString(R.string.help_about)
                setTextAppearance(R.style.Pagari_Text_Title)
            })
        }

        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
        val iconSize = resources.getDimensionPixelSize(R.dimen.space_2xl)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, 0, padH, padH)
        }

        column.addView(PagariViews.card(this).apply {
            setPadding(padH, padV, padH, padV)
            addView(ImageView(this@AboutActivity).apply {
                setImageResource(R.drawable.ic_pagari_symbol)
                contentDescription = null
            }, LinearLayout.LayoutParams(iconSize, iconSize).apply { bottomMargin = gap })
            addView(TextView(this@AboutActivity).apply {
                text = getString(R.string.app_name)
                setTextAppearance(R.style.Pagari_Text_Subtitle)
            })
            addView(TextView(this@AboutActivity).apply {
                text = getString(R.string.help_version, version)
                setTextAppearance(R.style.Pagari_Text_Hint)
                setTextColor(ContextCompat.getColor(this@AboutActivity, R.color.pagari_text_mute))
            })
        })

        column.addView(PagariViews.section(this, getString(R.string.section_help)))
        column.addView(PagariViews.card(this).apply {
            addView(PagariViews.row(this@AboutActivity, getString(R.string.help_report)) {
                startActivity(Intent(this@AboutActivity, ReportActivity::class.java))
                navigateFade()
            })
            addView(PagariViews.divider(this@AboutActivity))
            addView(PagariViews.row(
                this@AboutActivity,
                getString(R.string.help_support),
                getString(R.string.support_email),
            ) { emailSupport() })
            addView(PagariViews.divider(this@AboutActivity))
            addView(PagariViews.row(
                this@AboutActivity,
                getString(R.string.help_privacy),
            ) { showPrivacy() })
        })

        column.addView(PagariViews.section(this, getString(R.string.section_app)))
        column.addView(PagariViews.card(this).apply {
            addView(PagariViews.row(
                this@AboutActivity,
                getString(R.string.help_language),
                languageLabel(),
            ) { showLanguage() })
            addView(PagariViews.divider(this@AboutActivity))
            addView(PagariViews.row(this@AboutActivity, getString(R.string.about_license), "MPL-2.0"))
        })

        val content = ScrollView(this).apply { addView(column) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(toolbar)
            addView(
                PagariViews.cappedContentHost(this@AboutActivity, content),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
            )
        }
        setContentView(root)
        content.enterContent()
        applyEdgeToEdgeInsets(root)
    }

    private fun languageLabel(): String = when (LanguageStore.current(this)) {
        "en" -> getString(R.string.lang_en)
        "ms-MY" -> getString(R.string.lang_ms)
        else -> getString(R.string.lang_id)
    }

    private fun showLanguage() {
        val codes = LanguageStore.SUPPORTED
        val labels = listOf(
            getString(R.string.lang_id),
            getString(R.string.lang_en),
            getString(R.string.lang_ms),
        )
        val checked = codes.indexOf(LanguageStore.current(this)).coerceAtLeast(0)
        showPagariSheet(getString(R.string.help_language), labels, checked) { which ->
            val code = codes[which]
            if (code != LanguageStore.current(this)) {
                LanguageStore.set(this, code)
                recreate()
            }
        }
    }

    private fun emailSupport() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${getString(R.string.support_email)}"))
        try {
            startActivity(intent)
            navigateFade()
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.report_no_email), Toast.LENGTH_LONG).show()
        }
    }

    /** Kebijakan selalu terbaca dari salinan lokal, juga tanpa jaringan. */
    private fun showPrivacy() {
        val pad = resources.getDimensionPixelSize(R.dimen.space_lg)
        val text = resources.openRawResource(R.raw.privacy).bufferedReader().use { it.readText() }
        val view = ScrollView(this).apply {
            addView(TextView(this@AboutActivity).apply {
                setText(text)
                setPadding(pad, pad, pad, pad)
            })
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.help_privacy)
            .setView(view)
            .setPositiveButton(R.string.privacy_open_browser) { _, _ -> openPrivacy() }
            .setNegativeButton(R.string.privacy_close, null)
            .show()
    }

    private fun openPrivacy() {
        val url = getString(R.string.privacy_url)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            navigateFade()
        } catch (_: ActivityNotFoundException) {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("privacy", url))
            Toast.makeText(this, getString(R.string.privacy_copied), Toast.LENGTH_LONG).show()
        }
    }
}
