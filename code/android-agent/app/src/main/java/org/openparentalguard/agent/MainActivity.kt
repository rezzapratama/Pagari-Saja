package org.openparentalguard.agent

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.provider.Settings
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.animation.AccelerateDecelerateInterpolator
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.pairing.DeviceIdentity
import org.openparentalguard.agent.pairing.E2EPairing
import org.openparentalguard.agent.pairing.PairingClient
import org.openparentalguard.agent.pairing.PairingProtocol
import org.openparentalguard.agent.pairing.PairingResult
import org.openparentalguard.agent.pairing.QrScannerActivity
import org.openparentalguard.agent.permission.PermissionActivity
import uniffi.opg_core.PairPurpose
import uniffi.opg_core.PairUriException
import org.openparentalguard.agent.service.SyncForegroundService
import org.openparentalguard.agent.service.WebFilterService
import org.openparentalguard.agent.ui.applyEdgeToEdgeInsets
import org.openparentalguard.agent.ui.AnnouncementGate
import org.openparentalguard.agent.ui.AboutActivity
import org.openparentalguard.agent.ui.DonationLinks
import org.openparentalguard.agent.ui.LanguageStore
import org.openparentalguard.agent.ui.PagariActivity
import org.openparentalguard.agent.ui.PagariViews
import org.openparentalguard.agent.ui.enterContent
import org.openparentalguard.agent.ui.animationsEnabled
import org.openparentalguard.agent.ui.navigateFade
import org.openparentalguard.agent.ui.showLanguageSheet
import org.openparentalguard.agent.ui.ReportActivity
import org.openparentalguard.agent.sync.RemoteKeyStore
import org.openparentalguard.agent.sync.SosSender

private const val PREFS_NAME = "pairing"
private const val REQ_LOCATION = 1
private const val REQ_COMMS = 2
private const val REQ_CALL_SCREENING = 3
private const val REQ_NOTICE = 4
private const val REQ_SMS = 5
private const val REQ_VPN = 6
private const val REQ_MEDIA = 7
private const val REQ_SCAN = 8
private const val MAX_DEVICE_NAME = 64
private val COMMS_PERMISSIONS = arrayOf(
    Manifest.permission.READ_CALL_LOG,
    Manifest.permission.READ_SMS,
    Manifest.permission.READ_CONTACTS,
)

/**
 * Pairing/status screen: scan the dashboard QR, or enter its LAN address
 * and pairing code by hand. Validation of the URI stays in Rust.
 */
class MainActivity : PagariActivity() {
    private lateinit var statusView: TextView
    private lateinit var hostInput: EditText
    private lateinit var portInput: EditText
    private lateinit var codeInput: EditText
    private val permissionStatus = mutableListOf<Pair<LinearLayout, () -> Boolean?>>()
    private val statusGate = AnnouncementGate()
    private var heroAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguageStore.restore(this)
        permissionStatus.clear()

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ContextCompat.startForegroundService(this, Intent(this, SyncForegroundService::class.java))
        // sec2: from Android 13 the monitoring notice only shows in the shade once notifications are allowed.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTICE)
        }

        hostInput = EditText(this).apply {
            hint = getString(R.string.pair_host_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        portInput = EditText(this).apply {
            hint = getString(R.string.pair_port_hint)
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        codeInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
        }
        val nameInput = EditText(this).apply {
            setText(Build.MODEL)
        }
        statusView = TextView(this).apply {
            setTextAppearance(R.style.Pagari_Text_Title)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        } // text set in onResume
        val scanButton = Button(this).apply {
            text = getString(R.string.pair_scan_qr)
            setOnClickListener {
                startActivityForResult(Intent(this@MainActivity, QrScannerActivity::class.java), REQ_SCAN)
                navigateFade()
            }
        }
        val pairButton = Button(this)
        pairButton.apply {
            text = getString(R.string.pair_submit)
            setOnClickListener {
                val host = hostInput.text.toString().trim()
                val port = portInput.text.toString().trim()
                val code = codeInput.text.toString().trim()
                val deviceName = nameInput.text.toString().trim()
                if (host.isEmpty() || port.isEmpty() || code.isEmpty()) {
                    Toast.makeText(this@MainActivity, getString(R.string.pair_fill_all), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (deviceName.isEmpty() || deviceName.length > MAX_DEVICE_NAME) {
                    nameInput.error = resources.getQuantityString(R.plurals.pair_name_length, MAX_DEVICE_NAME, MAX_DEVICE_NAME)
                    renderPairState("!", getString(R.string.pair_check_name), R.color.pagari_negative_text)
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

        val sosButton = Button(this).apply {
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
        // AirDroid's home illustration loops for about six seconds; mirror that cadence.
        // Skip it when the system asks for reduced motion.
        heroAnimator = if (animationsEnabled()) {
            ObjectAnimator.ofPropertyValuesHolder(
                headerIcon,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.04f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.04f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.85f, 1f),
            ).apply {
                duration = 6000L
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                start()
            }
        } else {
            null
        }
        val iconSize = resources.getDimensionPixelSize(R.dimen.space_2xl)
        listOf(hostInput, portInput, codeInput, nameInput).forEach { input ->
            input.setTextColor(ContextCompat.getColor(this, R.color.pagari_text))
            input.setHintTextColor(ContextCompat.getColor(this, R.color.pagari_text_secondary))
            input.setBackgroundResource(R.drawable.bg_input)
            input.setPadding(padH, padV, padH, padV)
            input.layoutParams = matchWidth().apply { bottomMargin = gap }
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

        val versionView = TextView(this).apply {
            text = getString(R.string.help_version, BuildConfig.VERSION_NAME)
            setTextAppearance(R.style.Pagari_Text_Hint)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.pagari_text_mute))
            gravity = Gravity.CENTER
            setPadding(0, resources.getDimensionPixelSize(R.dimen.space_xl), 0, 0)
        }

        val lanFields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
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
                    addView(PagariViews.row(this@MainActivity, getString(R.string.pair_advanced)) {
                        val show = lanFields.visibility == View.GONE
                        lanFields.visibility = if (show) View.VISIBLE else View.GONE
                        if (show) hostInput.requestFocus()
                    })
                    addView(lanFields)
                    addView(scanButton, matchWidth().apply { topMargin = gap })
                    addView(pairButton, matchWidth().apply { topMargin = gap; bottomMargin = gap })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(PagariViews.row(this@MainActivity, getString(R.string.pair_guide_title)) {
                        showPairGuideDialog()
                    })
                })
                addView(PagariViews.section(this@MainActivity, getString(R.string.section_permissions)))
                addView(PagariViews.card(this@MainActivity).apply {
                    addView(permissionRow(R.string.perm_location, ::locationGranted) { requestLocationAccess() })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(permissionRow(R.string.perm_comms, ::commsGranted) { requestCommsAccess() })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(permissionRow(R.string.perm_calls, ::callsGranted) { requestCallScreening() })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(permissionRow(R.string.perm_media, ::mediaGranted) { requestMediaAccess() })
                })
                addView(PagariViews.section(this@MainActivity, getString(R.string.section_special_access)))
                addView(PagariViews.card(this@MainActivity).apply {
                    addView(permissionRow(R.string.perm_notifications, ::notificationsGranted) {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(permissionRow(R.string.perm_web, ::webGranted) { requestWebFilter() })
                    addView(PagariViews.divider(this@MainActivity))
                    addView(
                        PagariViews.row(
                            this@MainActivity,
                            getString(R.string.perm_health),
                            onClick = {
                                startActivity(Intent(this@MainActivity, PermissionActivity::class.java))
                            },
                        ),
                    )
                })
                addView(PagariViews.section(this@MainActivity, getString(R.string.section_actions)))
                addView(PagariViews.card(this@MainActivity).apply {
                    addView(sosButton, matchWidth().apply {
                        topMargin = gap
                        bottomMargin = gap
                    })
                })
                addView(versionView)
            })
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(toolbar)
            addView(
                PagariViews.cappedContentHost(this@MainActivity, content),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
            )
        }
        setContentView(root)
        content.enterContent()
        applyEdgeToEdgeInsets(root)
        if (savedInstanceState == null && PermissionActivity.shouldShow(this)) {
            startActivity(Intent(this, PermissionActivity::class.java))
        }
    }

    override fun onDestroy() {
        heroAnimator?.cancel()
        super.onDestroy()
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
        refreshPermissionStatus()
    }

    /** Satu keadaan pairing: simbol, kata, dan warna. Bukan warna saja. */
    private fun renderPairState(symbol: String, text: String, colorRes: Int) {
        val next = if (symbol.isEmpty()) text else "$symbol $text"
        statusView.accessibilityLiveRegion =
            if (statusGate.take(next) != null) View.ACCESSIBILITY_LIVE_REGION_POLITE
            else View.ACCESSIBILITY_LIVE_REGION_NONE
        statusView.text = next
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
                    navigateFade()
                }
                3 -> showDonationDialog()
                4 -> {
                    startActivity(Intent(this, AboutActivity::class.java))
                    navigateFade()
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
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun permissionRow(titleRes: Int, granted: () -> Boolean?, action: () -> Unit): LinearLayout {
        val state = granted()
        val row = PagariViews.row(
            this,
            getString(titleRes),
            summary = statusLabel(state),
            statusColorRes = statusColor(state),
            onClick = action,
        )
        permissionStatus += row to granted
        return row
    }

    /** Status ditulis sebagai teks. Warna hanya penguat, bukan satu-satunya penanda. */
    private fun statusLabel(granted: Boolean?): String = getString(
        when (granted) {
            true -> R.string.permission_active
            false -> R.string.permission_inactive
            null -> R.string.perm_status_unsupported
        },
    )

    private fun statusColor(granted: Boolean?): Int = when (granted) {
        true -> R.color.pagari_positive_deep
        false -> R.color.pagari_negative
        null -> R.color.pagari_text_mute
    }

    private fun refreshPermissionStatus() {
        permissionStatus.forEach { (row, granted) ->
            val state = granted()
            row.findViewById<View>(R.id.status_dot)?.let { dot ->
                (dot.background as? GradientDrawable)?.setColor(
                    ContextCompat.getColor(this, statusColor(state)),
                )
            }
            row.findViewById<TextView>(R.id.status_summary)?.text = statusLabel(state)
        }
    }

    private fun granted(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun locationGranted(): Boolean? =
        granted(Manifest.permission.ACCESS_FINE_LOCATION) || granted(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun commsGranted(): Boolean? = COMMS_PERMISSIONS.all(::granted)

    private fun callsGranted(): Boolean? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        } else {
            null
        }

    private fun mediaGranted(): Boolean? =
        granted(Manifest.permission.CAMERA) && granted(Manifest.permission.RECORD_AUDIO)

    private fun notificationsGranted(): Boolean? =
        NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

    private fun webGranted(): Boolean? = WebFilterService.isRunning

    private fun requestMediaAccess() {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, getString(R.string.perm_media_ok), Toast.LENGTH_SHORT).show()
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                REQ_MEDIA,
            )
        }
    }

    private fun requestCommsAccess() {
        val missing = COMMS_PERMISSIONS.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            Toast.makeText(this, getString(R.string.perm_comms_ok), Toast.LENGTH_SHORT).show()
        } else {
            requestPermissions(missing.toTypedArray(), REQ_COMMS)
        }
    }

    /** The call-screening role lets CallGuardService reject calls; Android asks the user to confirm. */
    private fun requestCallScreening() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(this, getString(R.string.perm_calls_needs_10), Toast.LENGTH_LONG).show()
            return
        }
        val roles = getSystemService(RoleManager::class.java)
        when {
            !roles.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) ->
                Toast.makeText(this, getString(R.string.perm_calls_unsupported), Toast.LENGTH_LONG).show()
            roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) ->
                Toast.makeText(this, getString(R.string.perm_calls_active), Toast.LENGTH_SHORT).show()
            else -> startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQ_CALL_SCREENING)
        }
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
            .setPositiveButton(R.string.sos_send) { _, _ -> sendSos() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** SOS reaches the dashboard over the sync channel; SMS is the fallback. */
    private fun sendSos() {
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.SEND_SMS), REQ_SMS)
            return
        }
        val queued = SosSender.press(this)
        Toast.makeText(
            this,
            if (queued) getString(R.string.sos_queued) else getString(R.string.sos_already),
            Toast.LENGTH_SHORT,
        ).show()
    }

    /** Asks for the one-time VPN consent, then starts the filter service. */
    private fun requestWebFilter() {
        val consent = VpnService.prepare(this)
        if (consent == null) {
            WebFilterService.start(this)
        } else {
            startActivityForResult(consent, REQ_VPN)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) WebFilterService.start(this)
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

    /** Foreground location first; Android only offers "all the time" as a second step. */
    private fun requestLocationAccess() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val background = Manifest.permission.ACCESS_BACKGROUND_LOCATION
        when {
            checkSelfPermission(fine) != PackageManager.PERMISSION_GRANTED ->
                requestPermissions(arrayOf(fine, Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                checkSelfPermission(background) != PackageManager.PERMISSION_GRANTED ->
                // On Android 11+ this opens the app's location settings page.
                requestPermissions(arrayOf(background), REQ_LOCATION)
            else -> Toast.makeText(this, getString(R.string.perm_location_ok), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Once foreground location is granted, go straight on to "all the time".
        val allGranted = grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        if (requestCode == REQ_LOCATION && allGranted) requestLocationAccess()
        if (requestCode == REQ_SMS && allGranted) sendSos()
        if (requestCode == REQ_NOTICE && allGranted) SyncForegroundService.showNotice(this)
    }
}
