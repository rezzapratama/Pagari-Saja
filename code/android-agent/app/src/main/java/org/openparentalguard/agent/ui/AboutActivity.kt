package org.openparentalguard.agent.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.BuildConfig
import org.openparentalguard.agent.R

/** AirDroid-style About surface: identity first, then support and app rows. */
class AboutActivity : PagariActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
        val padV = resources.getDimensionPixelSize(R.dimen.space_md)
        val gap = resources.getDimensionPixelSize(R.dimen.space_sm)

        val toolbar = PagariViews.toolbar(this, getString(R.string.help_about))

        val version = BuildConfig.VERSION_NAME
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
            addView(PagariViews.row(this@AboutActivity, getString(R.string.help_report),
                iconRes = R.drawable.ic_about_report,
                iconTintRes = R.color.pagari_icon_active) {
                startActivity(Intent(this@AboutActivity, ReportActivity::class.java))
                navigateFade()
            })
            addView(PagariViews.divider(this@AboutActivity))
            addView(PagariViews.row(
                this@AboutActivity,
                getString(R.string.help_support),
                getString(R.string.support_email),
                iconRes = R.drawable.ic_about_support,
                iconTintRes = R.color.pagari_icon_active,
            ) { emailSupport() })
            addView(PagariViews.divider(this@AboutActivity))
            addView(PagariViews.row(
                this@AboutActivity,
                getString(R.string.help_privacy),
                iconRes = R.drawable.ic_about_privacy,
                iconTintRes = R.color.pagari_icon_active,
            ) { showPrivacy() })
        })

        column.addView(PagariViews.section(this, getString(R.string.section_app)))
        column.addView(PagariViews.card(this).apply {
            addView(PagariViews.row(
                this@AboutActivity,
                getString(R.string.help_language),
                languageLabel(),
                iconRes = R.drawable.ic_about_language,
                iconTintRes = R.color.pagari_icon_active,
            ) { showLanguageSheet() })
        })

        val content = ScrollView(this).apply { addView(column) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(PagariViews.cappedBar(this@AboutActivity, toolbar))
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

    private fun emailSupport() {
        val address = getString(R.string.support_email)
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address"))
        try {
            startActivity(intent)
            navigateFade()
        } catch (_: ActivityNotFoundException) {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText(address, address))
            Toast.makeText(this, getString(R.string.support_copied), Toast.LENGTH_LONG).show()
        }
    }

    /** Kebijakan selalu terbaca dari salinan lokal, juga tanpa jaringan. */
    private fun showPrivacy() {
        val pad = resources.getDimensionPixelSize(R.dimen.space_lg)
        val raw = resources.openRawResource(R.raw.privacy).bufferedReader().use { it.readText() }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        val blocks = privacyBlocks(raw)
        blocks.forEachIndexed { index, block ->
            column.addView(
                TextView(this@AboutActivity).apply {
                    text = block.text
                    setTextAppearance(R.style.Pagari_Text_Body)
                    setTextColor(
                        ContextCompat.getColor(
                            this@AboutActivity,
                            if (block.kind == PrivacyBlockKind.SECTION) R.color.pagari_text
                            else R.color.pagari_text_secondary,
                        ),
                    )
                    if (block.kind == PrivacyBlockKind.SECTION) {
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    }
                    if (index > 0) {
                        setPadding(0, resources.getDimensionPixelSize(R.dimen.space_sm), 0, 0)
                    }
                },
            )
        }
        val view = ScrollView(this).apply { addView(column) }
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
