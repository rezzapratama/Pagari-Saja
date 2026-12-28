package org.openparentalguard.agent.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.R
import org.openparentalguard.agent.sync.ExceptionRequests
import org.openparentalguard.agent.sync.FocusStore
import org.openparentalguard.agent.sync.RulesStore
import uniffi.opg_core.focusEffectiveNow
import uniffi.opg_core.focusRemainingMs
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.util.Date
import java.util.Locale

/**
 * Halaman blokir: menjelaskan kategori yang diblokir dan menyediakan tombol
 * permintaan pengecualian yang dikirim ke orang tua lewat sync.
 */
class BlockActivity : PagariActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var focusReason = false
    private var blockPackage = ""
    private lateinit var messageView: TextView
    private lateinit var rootScroll: ScrollView
    private var focusLanguage = LanguageStore.DEFAULT
    private val focusCheck = Runnable { recheckFocus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reason = intent.getStringExtra(EXTRA_REASON).orEmpty()
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val language = LanguageStore.current(this)
        focusReason = reason == "focus"
        focusLanguage = language
        blockPackage = packageName
        val requestOffered = packageName.isNotEmpty() && offersExceptionRequest(reason)
        if (focusReason && !focusStillActive()) {
            finishAndRemoveTask()
            return
        }

        val title = TextView(this).apply {
            text = getString(R.string.block_title)
            setTextAppearance(R.style.Pagari_Text_Title)
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
            }
        }
        messageView = TextView(this).apply {
            id = R.id.block_message
            text = when {
                reason == "focus" -> focusMessage(this@BlockActivity, language)
                reason == "blocked_package" -> getString(R.string.block_reason_blocked_package)
                else -> messageFor(reason, language)
            }
            setTextAppearance(R.style.Pagari_Text_Subtitle)
            gravity = Gravity.CENTER
        }
        val hint = TextView(this).apply {
            text = getString(R.string.block_hint)
            setTextAppearance(R.style.Pagari_Text_Hint)
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val request = Button(this).apply {
            text = getString(R.string.block_request_exception)
            contentDescription = getString(R.string.block_request_exception_description)
            minHeight = dp(48)
            setBackgroundResource(R.drawable.bg_button_primary)
            setTextColor(ContextCompat.getColor(this@BlockActivity, R.color.pagari_on_primary))
            if (!requestOffered) visibility = View.GONE
            setOnClickListener {
                // Optimistic UI: respons visual segera ≤ 100 ms.
                text = getString(R.string.block_request_sent)
                contentDescription = getString(R.string.block_request_sent)
                isEnabled = false
                hint.text = getString(R.string.block_request_sent_hint)
                PagariOptimistic.begin(
                    immediateAction = {},
                    onConfirmed = {},
                    onRollback = {
                        text = getString(R.string.block_request_exception)
                        contentDescription = getString(R.string.block_request_exception_description)
                        isEnabled = true
                        hint.text = getString(R.string.block_hint)
                        val message = PagariOptimistic.getErrorMessage()
                        if (!message.isNullOrEmpty()) {
                            android.widget.Toast.makeText(this@BlockActivity, message, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                )
                try {
                    ExceptionRequests.add(this@BlockActivity, packageName, reason)
                    PagariOptimistic.confirm()
                } catch (_: RuntimeException) {
                    PagariOptimistic.fail(getString(R.string.action_failed))
                }
            }
        }
        if (!requestOffered) hint.visibility = View.GONE
        val home = Button(this).apply {
            text = getString(R.string.block_home)
            minHeight = dp(48)
            setOnClickListener { leaveToHomeAnimated() }
        }
        home.setBackgroundResource(R.drawable.bg_button_secondary)
        home.setTextColor(ContextCompat.getColor(this, R.color.pagari_ink))
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_pagari_symbol)
            contentDescription = null // Decorative: the title explains the screen.
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(ContextCompat.getColor(this@BlockActivity, R.color.pagari_page))
            // Cap the reading column on tablets; phones keep the plain 24 dp inset.
            val screenPx = (resources.configuration.screenWidthDp * resources.displayMetrics.density).toInt()
            val side = dp(24) + maxOf(0, (screenPx - PagariViews.cappedContentWidth(this@BlockActivity)) / 2)
            setPadding(side, dp(24), side, dp(24))
            addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                bottomMargin = dp(16)
                gravity = Gravity.CENTER_HORIZONTAL
            })
            addView(title, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(messageView, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16) })
            addView(hint, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16) })
            addView(request, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                topMargin = dp(24)
            })
            addView(home, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                topMargin = dp(16)
            })
        }
        rootScroll = ScrollView(this).apply {
            isFillViewport = true
            addView(layout)
        }
        setContentView(rootScroll)
        applyEdgeToEdgeInsets(rootScroll)
        rootScroll.enterContent()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Jangan biarkan tombol kembali membuka aplikasi yang diblokir di belakang.
                leaveToHomeAnimated()
            }
        })
        if (focusReason) {
            activeFocus = WeakReference(this)
            recheckFocus()
        }
    }

    override fun onResume() {
        super.onResume()
        if (focusReason) recheckFocus()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(focusCheck)
        if (activeFocus?.get() === this) activeFocus = null
        super.onDestroy()
    }

    private fun focusStillActive(): Boolean {
        val prefs = FocusStore.android(this)
        val wall = System.currentTimeMillis().toULong()
        val elapsed = SystemClock.elapsedRealtime().toULong()
        if (FocusStore.remainingMs(prefs, wall, elapsed) <= 0L) return false
        if (RulesStore.policy == null) return true
        return FocusStore.focusBlocksPackage(prefs, blockPackage, wall, elapsed, LocalDateTime.now())
    }

    internal fun recheckFocus() {
        if (!focusReason || isFinishing || isDestroyed) return
        mainHandler.removeCallbacks(focusCheck)
        val prefs = FocusStore.android(this)
        val wall = System.currentTimeMillis().toULong()
        val elapsed = SystemClock.elapsedRealtime().toULong()
        val remaining = FocusStore.remainingMs(prefs, wall, elapsed)
        val policyBlocks = RulesStore.policy == null ||
            FocusStore.focusBlocksPackage(prefs, blockPackage, wall, elapsed, LocalDateTime.now())
        if (remaining <= 0L || !policyBlocks) {
            closeBlockScreen()
            return
        }
        messageView.text = focusMessage(this, focusLanguage)
        // Periksa ulang tiap detik agar perubahan jam perangkat tetap terdeteksi.
        mainHandler.postDelayed(focusCheck, minOf(remaining, 1_000L))
    }

    private fun closeBlockScreen() {
        mainHandler.removeCallbacks(focusCheck)
        if (!isFinishing && !isDestroyed) finishAndRemoveTask()
    }

    private fun leaveToHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        closeBlockScreen()
        navigateFade()
    }

    private fun leaveToHomeAnimated() {
        if (isFinishing) return
        if (!::rootScroll.isInitialized) {
            leaveToHome()
            return
        }
        rootScroll.exitContent { leaveToHome() }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_REASON = "reason"
        const val EXTRA_PACKAGE = "package"
        @Volatile private var activeFocus: WeakReference<BlockActivity>? = null

        /** Tutup layar blokir fokus yang sedang tampil setelah sesi berubah atau berakhir. */
        fun dismissActiveFocus() {
            val activity = activeFocus?.get() ?: return
            val close = { activity.closeBlockScreen() }
            if (Looper.myLooper() == Looper.getMainLooper()) close() else Handler(Looper.getMainLooper()).post(close)
        }

        /** Periksa ulang layar fokus aktif setelah aturan berubah, tanpa menutup bila masih sah. */
        fun recheckActiveFocus() {
            val activity = activeFocus?.get() ?: return
            val check = { activity.recheckFocus() }
            if (Looper.myLooper() == Looper.getMainLooper()) check() else Handler(Looper.getMainLooper()).post(check)
        }

        fun intent(context: Context, reason: String, packageName: String = ""): Intent =
            Intent(context, BlockActivity::class.java)
                .putExtra(EXTRA_REASON, reason)
                .putExtra(EXTRA_PACKAGE, packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        /** Sisa waktu dan jam selesai sesi fokus; null bila sesi tidak terbaca. */
        private fun focusMessage(activity: Activity, language: String): String {
            val prefs = FocusStore.android(activity)
            val session = FocusStore.load(prefs) ?: return messageFor("focus", language)
            val startedElapsed = FocusStore.startedElapsedMs(prefs).toULong()
            val elapsed = SystemClock.elapsedRealtime().toULong()
            val nowMs = focusEffectiveNow(session, System.currentTimeMillis().toULong(), startedElapsed, elapsed)
            val remainingMs = focusRemainingMs(session, nowMs, startedElapsed, elapsed).toLong()
            val end = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(System.currentTimeMillis() + remainingMs))
            return focusMessage(remainingMs, end, language)
        }

        fun focusMessage(remainingMs: Long, endTime: String, language: String): String {
            val totalSeconds = (remainingMs.coerceAtLeast(0) + 999) / 1000
            val remaining = String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
            return when (language) {
                "en" -> "Focus mode is on. $remaining left, ends at $endTime."
                "ms-MY" -> "Mod fokus aktif. Baki $remaining, tamat pukul $endTime."
                else -> "Mode fokus aktif. Sisa $remaining, berakhir pukul $endTime."
            }
        }

        fun messageFor(reason: String): String = messageFor(reason, LanguageStore.DEFAULT)

        fun messageFor(reason: String, english: Boolean): String =
            messageFor(reason, if (english) "en" else LanguageStore.DEFAULT)

        /** Blokir total tidak dapat dikecualikan; kontrol permintaan tidak ditawarkan. */
        fun offersExceptionRequest(reason: String): Boolean = reason != "blocked_package"

        /** Pesan mengikuti bahasa pilihan pengguna, bukan bahasa sistem. */
        fun messageFor(reason: String, language: String): String = when (language) {
            "en" -> when (reason) {
                "time_limit_exceeded" -> "This app's time for today is used up."
                "downtime" -> "This app is outside the allowed hours."
                "blocked_package" -> "This app is fully blocked by a parent and cannot be excluded."
                else -> "A parent limits this access."
            }
            "ms-MY" -> when (reason) {
                "time_limit_exceeded" -> "Masa penggunaan app ini hari ini sudah habis."
                "downtime" -> "App ini di luar waktu penggunaan."
                "blocked_package" -> "App ini disekat sepenuhnya oleh ibu bapa dan tidak boleh dikecualikan."
                else -> "Akses ini dihadkan oleh ibu bapa."
            }
            else -> when (reason) {
                "time_limit_exceeded" -> "Waktu pemakaian aplikasi ini hari ini sudah habis."
                "downtime" -> "Aplikasi ini sedang di luar jam pemakaian."
                "blocked_package" -> "Aplikasi ini diblokir total oleh orang tua dan tidak dapat dikecualikan."
                else -> "Akses ini dibatasi oleh orang tua."
            }
        }
    }
}
