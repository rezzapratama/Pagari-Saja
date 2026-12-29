package org.openparentalguard.agent

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import org.openparentalguard.agent.pairing.DeviceIdentity
import org.openparentalguard.agent.pairing.E2EPairing
import org.openparentalguard.agent.pairing.PairingClient
import org.openparentalguard.agent.pairing.PairingProtocol
import org.openparentalguard.agent.pairing.PairingResult
import org.openparentalguard.agent.pairing.QrScannerActivity
import org.openparentalguard.agent.permission.AndroidPermissionStatusReader
import org.openparentalguard.agent.permission.PermissionActivity
import org.openparentalguard.agent.permission.PermissionCatalog
import uniffi.opg_core.HealthOverall
import uniffi.opg_core.PairPurpose
import uniffi.opg_core.PairUriException
import uniffi.opg_core.PermissionState
import uniffi.opg_core.PermissionStatus
import uniffi.opg_core.overall as opgOverall
import org.openparentalguard.agent.service.SyncForegroundService
import org.openparentalguard.agent.ui.applyEdgeToEdgeInsets
import org.openparentalguard.agent.ui.AnnouncementGate
import org.openparentalguard.agent.ui.AboutActivity
import org.openparentalguard.agent.ui.DonationLinks
import org.openparentalguard.agent.ui.LanguageStore
import org.openparentalguard.agent.ui.PagariActivity
import org.openparentalguard.agent.ui.PagariViews
import org.openparentalguard.agent.ui.PagariSkeleton
import org.openparentalguard.agent.ui.OptimisticState
import org.openparentalguard.agent.ui.PagariOptimistic
import org.openparentalguard.agent.ui.ConflictResolution
import org.openparentalguard.agent.ui.showConflictDialog
import org.openparentalguard.agent.ui.enterContent
import org.openparentalguard.agent.ui.animationsEnabled
import org.openparentalguard.agent.ui.navigateSlide
import org.openparentalguard.agent.ui.exitContent
import org.openparentalguard.agent.ui.showLanguageSheet
import org.openparentalguard.agent.ui.ReportActivity
import org.openparentalguard.agent.sync.RemoteKeyStore
import org.openparentalguard.agent.sync.SosSender

private const val PREFS_NAME = "pairing"
private const val REQ_NOTICE = 4
private const val REQ_SMS = 5
private const val REQ_SCAN = 8
private const val MAX_DEVICE_NAME = 64
private const val KEY_HOST = "ui_pair_host"
private const val KEY_PORT = "ui_pair_port"
private const val KEY_CODE = "ui_pair_code"
private const val KEY_NAME = "ui_pair_name"
private const val KEY_LAN_EXPANDED = "ui_pair_lan_expanded"

/**
 * Pairing/status screen: scan the dashboard QR, or enter its LAN address
 * and pairing code by hand. Validation of the URI stays in Rust.
 */
class MainActivity : PagariActivity() {
    private lateinit var statusView: TextView
    private lateinit var hostInput: EditText
    private lateinit var portInput: EditText
    private lateinit var codeInput: EditText
    private lateinit var nameInput: EditText
    private lateinit var advancedRow: LinearLayout
    private lateinit var lanFields: LinearLayout
    private lateinit var permissionSummary: LinearLayout
    private lateinit var sosButton: Button
    private var lastPermissionSummary: String? = null
    private var permissionLoadGeneration = 0
    private val statusGate = AnnouncementGate()
    private var lanExpanded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageStore.restore(this)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ContextCompat.startForegroundService(this, Intent(this, SyncForegroundService::class.java))
        // sec2: from Android 13 the monitoring notice only shows in the shade once notifications are allowed.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTICE)
        }

        hostInput = EditText(this).apply {
            id = R.id.pair_host
            hint = getString(R.string.pair_host_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        portInput = EditText(this).apply {
            id = R.id.pair_port
            hint = getString(R.string.pair_port_hint)
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        codeInput = EditText(this).apply {
            id = R.id.pair_code
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
            filters = arrayOf(InputFilter.LengthFilter(6))
        }
        nameInput = EditText(this).apply {
            id = R.id.pair_name
            setText(Build.MODEL)
        }
        if (savedInstanceState != null) {
            hostInput.setText(savedInstanceState.getString(KEY_HOST).orEmpty())
            portInput.setText(savedInstanceState.getString(KEY_PORT).orEmpty())
            codeInput.setText(savedInstanceState.getString(KEY_CODE).orEmpty())
            nameInput.setText(savedInstanceState.getString(KEY_NAME) ?: Build.MODEL)
            lanExpanded = savedInstanceState.getBoolean(KEY_LAN_EXPANDED, false)
        }
        statusView = TextView(this).apply {
            id = R.id.pair_status
            setTextAppearance(R.style.Pagari_Text_Title)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        } // text set in onResume
        val scanButton = Button(this).apply {
            id = R.id.pair_scan
            text = getString(R.string.pair_scan_qr)
            setOnClickListener {
                startActivityForResult(Intent(this@MainActivity, QrScannerActivity::class.java), REQ_SCAN)
                navigateSlide()
            }
        }
        val pairButton = Button(this)
        pairButton.apply {
            id = R.id.pair_submit
            text = getString(R.string.pair_submit)
            setOnClickListener {
                val host = hostInput.text.toString().trim()
                val port = portInput.text.toString().trim()
                val code = codeInput.text.toString().trim()
                val deviceName = nameInput.text.toString().trim()
                hostInput.error = null
                portInput.error = null
                codeInput.error = null
                nameInput.error = null
                var statusError: String? = null
                fun fail(field: EditText, message: String, status: String = message) {
                    field.error = message
                    if (statusError == null) statusError = status
                }
                if (host.isEmpty()) fail(hostInput, getString(R.string.pair_fill_all))
                val portNumber = port.toIntOrNull()
                if (port.isEmpty()) {
                    fail(portInput, getString(R.string.pair_fill_all))
                } else if (portNumber == null || portNumber !in 1..65535) {
                    fail(portInput, getString(R.string.pair_invalid_port))
                }
                if (code.isEmpty()) {
                    fail(codeInput, getString(R.string.pair_fill_all))
                } else if (code.length != 6) {
                    fail(codeInput, getString(R.string.pair_invalid_code_length))
                }
                if (deviceName.isEmpty() || deviceName.length > MAX_DEVICE_NAME) {
                    fail(
                        nameInput,
                        resources.getQuantityString(R.plurals.pair_name_length, MAX_DEVICE_NAME, MAX_DEVICE_NAME),
                        getString(R.string.pair_check_name),
                    )
                }
                val validationError = statusError
                if (validationError != null) {
                    renderPairState("!", validationError, R.color.pagari_negative_text)
                    return@setOnClickListener
                }
                pairButton.isEnabled = false
                renderPairState("…", getString(R.string.pair_waiting), R.color.pagari_text_secondary)
                // Read now, not at creation: the dashboard can release the phone while this screen is open.
                val requiredPin = PairingProtocol.pinForPairing(prefs.getString("token", null), prefs.getString("cert_pin", null))
                PairingClient.pair(host, port, code, deviceName, DeviceIdentity.childId(this@MainActivity), requiredPin) { result ->
                    pairButton.isEnabled = true
                    if (result.success) {
                        askParentConsent(host, port, result) { approved ->
                            if (!approved) {
                                PairingClient.cancel(host, port, result)
                                renderPairState("!", getString(R.string.pair_cancelled), R.color.pagari_warning_deep)
                                return@askParentConsent
                            }
                            prefs.edit()
                                .putString("token", result.token)
                                .putString("host", host)
                                .putString("port", port)
                                .putString("device_name", deviceName)
                                .putString("release_code", result.releaseCode)
                                .putString("cert_pin", result.certPin)
                                .apply()
                            // The dashboard is authoritative for the remote path: drop
                            // the old one, then take what this pairing brought.
                            RemoteKeyStore.clear(this@MainActivity)
                            prefs.edit().remove("remote_host").apply()
                            result.remoteHost?.let { prefs.edit().putString("remote_host", it).apply() }
                            result.remoteAuthKey?.let { RemoteKeyStore.save(this@MainActivity, it) }
                            renderPairState("✓", getString(R.string.pair_paired, host), R.color.pagari_positive_deep)
                        }
                    } else {
                        renderPairFailure(result)
                    }
                }
            }
        }

        sosButton = Button(this).apply {
            text = getString(R.string.perm_sos)
            setOnClickListener { confirmSos() }
        }

        val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
        val padV = resources.getDimensionPixelSize(R.dimen.space_md)
        val gap = resources.getDimensionPixelSize(R.dimen.space_sm)
        val headerIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_pagari_symbol)
            contentDescription = null // Decorative: the status text follows it.
        }
        val iconSize = resources.getDimensionPixelSize(R.dimen.space_2xl)
        listOf(hostInput, portInput, codeInput, nameInput).forEach { input ->
            input.setTextColor(ContextCompat.getColor(this, R.color.pagari_text))
            input.setHintTextColor(ContextCompat.getColor(this, R.color.pagari_text_secondary))
            input.setBackgroundResource(R.drawable.bg_input)
            input.setPadding(padH, padV, padH, padV)
            input.layoutParams = matchWidth().apply { bottomMargin = gap }
            input.doAfterTextChanged { input.error = null }
        }

        scanButton.setBackgroundResource(R.drawable.bg_button_secondary)
        scanButton.setTextColor(ContextCompat.getColor(this, R.color.pagari_ink))
        scanButton.minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
        pairButton.setBackgroundResource(R.drawable.bg_button_primary)
        pairButton.setTextColor(ContextCompat.getColor(this, R.color.pagari_on_primary))
        pairButton.minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
        sosButton.setBackgroundResource(R.drawable.bg_button_danger)
        sosButton.setTextColor(android.graphics.Color.WHITE)
        sosButton.minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            addView(TextView(this@MainActivity).apply {
                text = getString(R.string.app_name)
                setTextAppearance(R.style.Pagari_Text_Title)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
                }
            })
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_more_vert)
                contentDescription = getString(R.string.more_options)
                scaleType = ImageView.ScaleType.CENTER
                val out = TypedValue()
                theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, out, true)
                setBackgroundResource(out.resourceId)
                setOnClickListener { showOverflowMenu(it) }
            }, LinearLayout.LayoutParams(
                resources.getDimensionPixelSize(R.dimen.touch_target),
                resources.getDimensionPixelSize(R.dimen.touch_target),
            ))
        }

        lanFields = LinearLayout(this).apply {
            id = R.id.pair_lan_fields
            orientation = LinearLayout.VERTICAL
            visibility = if (lanExpanded) View.VISIBLE else View.GONE
            addView(hostInput)
            addView(portInput)
        }

        val content = ScrollView(this).apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(padH, padV, padH, padH)
                addView(PagariViews.card(this@MainActivity).apply {
                    setPadding(padH, padV, padH, padV)
                    addView(headerIcon, LinearLayout.LayoutParams(iconSize, iconSize).apply { bottomMargin = gap })
                    addView(statusView)
                })
                addView(PagariViews.section(this@MainActivity, getString(R.string.section_pairing)))
                addView(PagariViews.card(this@MainActivity).apply {
                    addView(fieldLabel(getString(R.string.pair_code_hint), codeInput))
                    addView(codeInput)
                    addView(fieldLabel(getString(R.string.pair_device_name_hint), nameInput))
                    addView(nameInput)
                    advancedRow = PagariViews.row(this@MainActivity, getString(R.string.pair_advanced),
                        iconRes = R.drawable.ic_menu_advanced,
                        iconTintRes = R.color.pagari_icon_active) {
                        applyLanPanel(!lanExpanded)
                        if (lanExpanded) hostInput.requestFocus()
                    }
                    advancedRow.id = R.id.pair_advanced
                    addView(advancedRow)
                    addView(lanFields)
                    applyLanPanel(lanExpanded)
                    addView(scanButton, matchWidth().apply { topMargin = gap })
                    addView(pairButton, matchWidth().apply { topMargin = gap; bottomMargin = gap })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(PagariViews.row(this@MainActivity, getString(R.string.pair_guide_title),
                        iconRes = R.drawable.ic_menu_pairing,
                        iconTintRes = R.color.pagari_icon_active) {
                        showPairGuideDialog()
                    })
                })
                addView(PagariViews.section(this@MainActivity, getString(R.string.section_permissions)))
                addView(PagariViews.card(this@MainActivity).apply {
                    permissionSummary = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                    }
                    addView(permissionSummary)
                })
                addView(PagariViews.section(this@MainActivity, getString(R.string.section_actions)))
                addView(PagariViews.card(this@MainActivity).apply {
                    addView(PagariViews.icon(this@MainActivity, R.drawable.ic_menu_sos, getString(R.string.icon_desc_sos), R.color.pagari_icon_active).apply {
                        // Dekoratif: tombol SOS di bawahnya sudah punya label yang sama.
                        contentDescription = null
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    })
                    addView(sosButton, matchWidth().apply {
                        topMargin = gap
                        bottomMargin = gap
                    })
                })
            })
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(PagariViews.cappedBar(this@MainActivity, toolbar))
            addView(
                PagariViews.cappedContentHost(this@MainActivity, content),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
            )
        }
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isFinishing) return
                findViewById<View>(android.R.id.content)?.exitContent { finish() }
            }
        })
        content.enterContent()
        applyEdgeToEdgeInsets(root)
        if (savedInstanceState == null && PermissionActivity.shouldShow(this)) {
            startActivity(Intent(this, PermissionActivity::class.java))
            navigateSlide()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_HOST, hostInput.text.toString())
        outState.putString(KEY_PORT, portInput.text.toString())
        outState.putString(KEY_CODE, codeInput.text.toString())
        outState.putString(KEY_NAME, nameInput.text.toString())
        outState.putBoolean(KEY_LAN_EXPANDED, lanExpanded)
        super.onSaveInstanceState(outState)
    }

    private fun applyLanPanel(expanded: Boolean) {
        lanExpanded = expanded
        lanFields.visibility = if (expanded) View.VISIBLE else View.GONE
        advancedRow.findViewById<ImageView>(R.id.row_chevron)?.rotation =
            if (expanded) 90f else 0f
        androidx.core.view.ViewCompat.setStateDescription(
            advancedRow,
            getString(
                if (expanded) R.string.pair_advanced_expanded
                else R.string.pair_advanced_collapsed,
            ),
        )
    }

    override fun onResume() {
        super.onResume()
        // Here, not only at creation: the dashboard can unpair the phone while this screen is open.
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val host = prefs.getString("host", null)
        if (prefs.getString("token", null) != null && host != null) {
            renderPairState("✓", getString(R.string.pair_paired, host), R.color.pagari_positive_deep)
        } else {
            renderPairState("", getString(R.string.pair_not_paired), R.color.pagari_text)
        }
        loadPermissionSummary()
    }

    /** Satu keadaan pairing: simbol, kata, dan warna. Bukan warna saja. */
    private fun renderPairState(symbol: String, text: String, colorRes: Int) {
        val next = if (symbol.isEmpty()) text else "$symbol $text"
        statusView.accessibilityLiveRegion =
            if (statusGate.take(text) != null) View.ACCESSIBILITY_LIVE_REGION_POLITE
            else View.ACCESSIBILITY_LIVE_REGION_NONE
        statusView.text = next
        statusView.contentDescription = text
        statusView.setTextColor(ContextCompat.getColor(this, colorRes))
        if (animationsEnabled()) {
            statusView.alpha = 0.4f
            statusView.animate().alpha(1f).setDuration(640L).start()
        } else {
            statusView.alpha = 1f
        }
    }

    private fun renderPairFailure(result: PairingResult) {
        when {
            result.message == "locked_try_later" ->
                renderPairState("!", getString(R.string.pair_locked), R.color.pagari_warning_deep)
            result.message == "invalid_code" ->
                renderPairState("×", getString(R.string.pair_invalid_code), R.color.pagari_negative_text)
            result.message == "expired" ->
                renderPairState("!", getString(R.string.pair_expired), R.color.pagari_warning_deep)
            result.message.contains("another dashboard") ->
                renderPairState("!", result.message, R.color.pagari_warning_deep)
            result.message == "tls_failed" ->
                renderPairState("×", getString(R.string.pair_tls_failed), R.color.pagari_negative_text)
            result.message == "wrong_purpose" ->
                renderPairState("×", getString(R.string.pair_wrong_purpose), R.color.pagari_negative_text)
            else ->
                renderPairState("×", getString(R.string.pair_unreachable), R.color.pagari_negative_text)
        }
    }

    /** Identitas orang tua harus terlihat sebelum kepercayaan disimpan. */
    private fun askParentConsent(host: String, port: String, result: PairingResult, onChoice: (Boolean) -> Unit) {
        if (isFinishing || isDestroyed) {
            onChoice(false)
            return
        }
        val identity = PairingProtocol.parentIdentityLabel(host, port, result.certPin)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.pair_consent_title))
            .setMessage(getString(R.string.pair_consent_message, identity))
            .setPositiveButton(getString(R.string.pair_consent_approve)) { _, _ -> onChoice(true) }
            .setNegativeButton(getString(R.string.pair_consent_reject)) { _, _ -> onChoice(false) }
            .setCancelable(false)
            .show()
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    /** Label tetap di atas field, agar tujuan input terbaca juga saat teks sudah terisi. */
    private fun fieldLabel(text: String, field: EditText): TextView {
        if (field.id == View.NO_ID) field.id = View.generateViewId()
        return TextView(this).apply {
            this.text = text
            setTextAppearance(R.style.Pagari_Text_Hint)
            setPadding(0, 0, 0, resources.getDimensionPixelSize(R.dimen.space_sm))
            labelFor = field.id
        }
    }

    private fun showOverflowMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, getString(R.string.help_language))
        popup.menu.add(0, 2, 1, getString(R.string.help_report))
        if (BuildConfig.SHOW_DONATION) popup.menu.add(0, 3, 2, getString(R.string.donation))
        popup.menu.add(0, 4, 3, getString(R.string.help_about))
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> showLanguageSheet()
                2 -> {
                    startActivity(Intent(this, ReportActivity::class.java))
                    navigateSlide()
                }
                3 -> showDonationDialog()
                4 -> {
                    startActivity(Intent(this, AboutActivity::class.java))
                    navigateSlide()
                }
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        popup.show()
    }

    private fun showPairGuideDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.pair_guide_title)
            .setMessage(R.string.pair_guide_body)
            .setPositiveButton(R.string.pair_guide_scan) { _, _ ->
                startActivityForResult(Intent(this, QrScannerActivity::class.java), REQ_SCAN)
                navigateSlide()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Satu baris status izin, dengan tautan ke layar Izin lengkap. */
    private fun loadPermissionSummary() {
        if (!::permissionSummary.isInitialized) return
        val generation = ++permissionLoadGeneration
        permissionSummary.removeAllViews()
        val skeleton = PagariSkeleton.container(this, 2)
        permissionSummary.addView(skeleton)
        PagariSkeleton.withTimeout(skeleton) {
            if (generation == permissionLoadGeneration) renderPermissionSummaryError()
        }
        Thread {
            val result = runCatching {
                PermissionCatalog(AndroidPermissionStatusReader(this)).states()
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (generation != permissionLoadGeneration) return@runOnUiThread
                PagariSkeleton.hide(skeleton)
                result.fold(
                    onSuccess = { states -> renderPermissionSummary(states) },
                    onFailure = { renderPermissionSummaryError() },
                )
            }
        }.start()
    }

    private fun renderPermissionSummaryError() {
        if (!::permissionSummary.isInitialized) return
        permissionSummary.removeAllViews()
        permissionSummary.addView(TextView(this).apply {
            id = R.id.permission_summary_error
            text = getString(R.string.perm_summary_failed)
            setTextAppearance(R.style.Pagari_Text_Hint)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.pagari_negative_text))
        })
    }

    private fun renderPermissionSummary(states: List<PermissionState>, allowConflictPrompt: Boolean = true) {
        if (!::permissionSummary.isInitialized) return
        val overall = opgOverall(states)
        val active = states.count { it.status == PermissionStatus.ACTIVE }
        val limited = overall != HealthOverall.COMPLETE
        val summaryText = getString(
            if (limited) R.string.perm_limited_summary else R.string.perm_progress,
            active,
            states.size,
        )
        val previous = lastPermissionSummary
        if (allowConflictPrompt && previous != null && previous != summaryText &&
            PagariOptimistic.handleConflict(previous, summaryText) == ConflictResolution.ASK_USER
        ) {
            lastPermissionSummary = summaryText
            showConflictDialog(
                this,
                getString(R.string.conflict_keep_local),
                getString(R.string.conflict_use_latest),
            ) { useLatest ->
                lastPermissionSummary = if (useLatest) summaryText else previous
                renderPermissionSummary(states, allowConflictPrompt = false)
            }
            return
        }
        lastPermissionSummary = summaryText
        permissionSummary.removeAllViews()
        permissionSummary.addView(
            PagariViews.row(
                this,
                getString(R.string.perm_health),
                summary = summaryText,
                iconRes = R.drawable.ic_menu_permissions,
                statusColorRes = if (limited) R.color.pagari_negative else R.color.pagari_positive_deep,
                onClick = {
                    startActivity(Intent(this, PermissionActivity::class.java))
                    navigateSlide()
                },
            ),
        )
    }

    /** Menampilkan pilihan donasi. Tidak ada data pembayaran yang diproses app. */
    private fun showDonationDialog() {
        val padH = resources.getDimensionPixelSize(R.dimen.space_3xl)
        val padV = resources.getDimensionPixelSize(R.dimen.space_md)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
        }
        content.addView(TextView(this).apply { text = getString(R.string.donation_hint) })
        var dialog: AlertDialog? = null
        DonationLinks.all.forEach { link ->
            content.addView(Button(this).apply {
                text = link.label
                setOnClickListener {
                    dialog?.dismiss()
                    openDonation(link.url)
                }
            })
        }
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.donation)
            .setView(content)
            .setNegativeButton(R.string.donation_close, null)
            .show()
    }

    private fun openDonation(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            AlertDialog.Builder(this)
                .setMessage(R.string.donation_no_browser)
                .setPositiveButton(R.string.donation_copy) { _, _ -> copyDonationLink(url) }
                .setNegativeButton(R.string.donation_close, null)
                .show()
        }
    }

    private fun copyDonationLink(url: String) {
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.donation), url))
            Toast.makeText(this, getString(R.string.donation_copied), Toast.LENGTH_SHORT).show()
        } catch (_: RuntimeException) {
            Toast.makeText(this, getString(R.string.donation_copy_failed), Toast.LENGTH_SHORT).show()
        }
    }

    /** SOS memicu alarm di dashboard. Konfirmasi dulu agar tidak terkirim tidak sengaja. */
    private fun confirmSos() {
        AlertDialog.Builder(this)
            .setTitle(R.string.perm_sos)
            .setMessage(R.string.sos_confirm)
            .setPositiveButton(R.string.sos_send) { _, _ -> startOptimisticSos() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Optimistic UI: respons visual segera ≤ 100 ms sebelum sistem memproses. */
    private fun startOptimisticSos() {
        if (PagariOptimistic.currentState() == OptimisticState.PENDING) return
        PagariOptimistic.begin(
            immediateAction = {
                sosButton.text = getString(R.string.sos_sending)
                sosButton.isEnabled = false
            },
            onConfirmed = {
                // SosSender.press hanya memasukkan ke antrean; status terkirim menunggu handover.
                sosButton.text = getString(R.string.sos_queued_state)
                sosButton.isEnabled = true
            },
            onRollback = {
                sosButton.text = getString(R.string.perm_sos)
                sosButton.isEnabled = true
                val message = PagariOptimistic.getErrorMessage()
                if (!message.isNullOrEmpty()) {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            },
        )
        sendSos()
    }

    /** SOS reaches the dashboard over the sync channel; SMS is the fallback. */
    private fun sendSos() {
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.SEND_SMS), REQ_SMS)
            PagariOptimistic.fail(getString(R.string.sos_permission_needed))
            return
        }
        val queued = SosSender.press(this)
        if (queued) {
            PagariOptimistic.confirm()
        } else {
            PagariOptimistic.fail(getString(R.string.sos_already))
        }
        Toast.makeText(
            this,
            if (queued) getString(R.string.sos_queued) else getString(R.string.sos_already),
            Toast.LENGTH_SHORT,
        ).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_SCAN && resultCode == RESULT_OK) {
            val uri = data?.getStringExtra(QrScannerActivity.EXTRA_URI)
            if (uri == null) {
                renderPairState("×", getString(R.string.qr_empty), R.color.pagari_negative_text)
                return
            }
            try {
                val parsed = E2EPairing.parsePairUri(uri)
                hostInput.setText(parsed.host)
                portInput.setText(parsed.port.toString())
                codeInput.setText(parsed.code)
                if (parsed.purpose == PairPurpose.CHILD) {
                    renderPairState("✓", getString(R.string.qr_ok), R.color.pagari_positive_deep)
                } else {
                    renderPairState("!", getString(R.string.qr_parent), R.color.pagari_warning_deep)
                }
            } catch (_: PairUriException) {
                renderPairState("×", getString(R.string.qr_broken), R.color.pagari_negative_text)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val allGranted = grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        if (requestCode == REQ_SMS) {
            if (allGranted) {
                startOptimisticSos()
            } else {
                Toast.makeText(this, getString(R.string.sos_permission_needed), Toast.LENGTH_SHORT).show()
            }
        }
        if (requestCode == REQ_NOTICE && allGranted) SyncForegroundService.showNotice(this)
    }
}
