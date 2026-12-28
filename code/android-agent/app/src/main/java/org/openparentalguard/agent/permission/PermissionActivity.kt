package org.openparentalguard.agent.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.openparentalguard.agent.R
import org.openparentalguard.agent.service.WebFilterService
import org.openparentalguard.agent.ui.PagariActivity
import org.openparentalguard.agent.ui.PagariViews
import org.openparentalguard.agent.ui.PagariOptimistic
import org.openparentalguard.agent.ui.applyEdgeToEdgeInsets
import org.openparentalguard.agent.ui.enterContent
import org.openparentalguard.agent.ui.navigateFade
import uniffi.opg_core.HealthOverall
import uniffi.opg_core.PermissionStatus
import uniffi.opg_core.capabilities as opgCapabilities
import uniffi.opg_core.overall as opgOverall

/**
 * Satu checklist izin, dipakai saat onboarding dan dari layar utama.
 * Hanya menampilkan status. Aturan inti dan ringkasan ada di opg-core.
 */
class PermissionActivity : PagariActivity() {
    private lateinit var list: LinearLayout
    private lateinit var banner: TextView
    private lateinit var done: Button
    private lateinit var skip: Button
    private lateinit var catalog: PermissionCatalog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = PermissionCatalog(AndroidPermissionStatusReader(this))

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        scroll.addView(list)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(20))
        }
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        done = Button(this).apply {
            id = R.id.perm_done
            text = getString(R.string.perm_done)
            setBackgroundResource(R.drawable.bg_button_primary)
            setTextColor(ContextCompat.getColor(this@PermissionActivity, R.color.pagari_on_primary))
            setOnClickListener {
                finishOnboarding()
                finish()
                navigateFade()
            }
        }
        buttons.addView(
            done,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) },
        )
        skip = Button(this).apply {
            id = R.id.perm_skip
            text = getString(R.string.perm_skip)
            setBackgroundResource(R.drawable.bg_button_secondary)
            setTextColor(ContextCompat.getColor(this@PermissionActivity, R.color.pagari_ink))
            setOnClickListener {
                finishOnboarding()
                finish()
                navigateFade()
            }
        }
        buttons.addView(
            skip,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        actions.addView(buttons)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(actions)
        }
        val root = PagariViews.cappedContentHost(this, column)
        setContentView(root)
        applyEdgeToEdgeInsets(root)
        scroll.enterContent()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    private fun render() {
        val states = catalog.states()
        val overall = opgOverall(states)
        val firstRun = shouldShow(this)
        skip.visibility = if (firstRun) View.VISIBLE else View.GONE
        list.removeAllViews()
        list.addView(title(getString(if (firstRun) R.string.perm_first_run_title else R.string.perm_health)))
        if (firstRun) list.addView(body(getString(R.string.perm_first_run_body)))
        val byId = states.associateBy { it.capabilityId }
        // Yang belum aktif tampil lebih dulu; yang tidak didukung paling bawah.
        val ordered = opgCapabilities().sortedBy {
            statusPriority(byId[it.id]?.status ?: PermissionStatus.INACTIVE)
        }
        banner = body(
            inactiveCoreCapabilities(states)
                .mapNotNull { titleRes(it)?.let(::getString) }
                .takeIf { it.isNotEmpty() }
                ?.let { getString(R.string.perm_limited_banner_named, it.joinToString(", ")) }
                ?: getString(R.string.perm_limited_banner),
        ).apply {
            setTextColor(ContextCompat.getColor(this@PermissionActivity, R.color.pagari_negative_text))
            accessibilityLiveRegion = android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
            visibility = if (overall == HealthOverall.COMPLETE) TextView.GONE else TextView.VISIBLE
        }
        list.addView(banner)
        // Satu langkah terpandu: buka kapabilitas pertama yang belum aktif.
        val next = ordered.firstOrNull { byId[it.id]?.status == PermissionStatus.INACTIVE }
        val nextLabel = next?.let { cap -> titleRes(cap.id)?.let(::getString) }
        if (next != null && nextLabel != null) {
            list.addView(
                Button(this).apply {
                    id = R.id.perm_next
                    text = getString(R.string.perm_next, nextLabel)
                    setBackgroundResource(R.drawable.bg_button_primary)
                    setTextColor(ContextCompat.getColor(this@PermissionActivity, R.color.pagari_on_primary))
                    minimumHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
                    setOnClickListener {
                        // Optimistic UI: perubahan visual instan ≤ 100 ms.
                        PagariOptimistic.begin(
                            immediateAction = {
                                text = getString(R.string.action_saving)
                                isEnabled = false
                            },
                            onConfirmed = {
                                text = getString(R.string.perm_next, nextLabel)
                                isEnabled = true
                            },
                            onRollback = {
                                text = getString(R.string.perm_next, nextLabel)
                                isEnabled = true
                            },
                        )
                        openScreen(next.id)
                        // Beri satu frame agar status "Menyimpan…" sempat tampil sebelum dipulihkan.
                        postDelayed({ PagariOptimistic.confirm() }, 120L)
                    }
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(8); bottomMargin = dp(8) },
            )
        }
        for (cap in ordered) {
            val title = titleRes(cap.id) ?: continue
            val status = byId[cap.id]?.status ?: PermissionStatus.INACTIVE
            val impact = impactRes(cap.id)
            val statusText = getString(statusRes(status))
            list.addView(
                PagariViews.row(
                    this,
                    getString(title),
                    // Status ditulis, bukan hanya titik berwarna.
                    summary = listOfNotNull(statusText, impact?.let { getString(it) })
                        .joinToString(" · "),
                    iconRes = iconRes(cap.id),
                    statusColorRes = colorRes(status),
                    onClick = { openScreen(cap.id) },
                ),
            )
        }
        list.addView(PagariViews.section(this, getString(R.string.section_device_permissions)))
        list.addView(PagariViews.card(this).apply {
            addView(deviceRow(R.string.perm_comms, commsGranted(), ::requestCommsAccess))
            addView(PagariViews.divider(this@PermissionActivity))
            addView(deviceRow(R.string.perm_calls, callsGranted(), ::requestCallScreening))
            addView(PagariViews.divider(this@PermissionActivity))
            addView(deviceRow(R.string.perm_media, mediaGranted(), ::requestMediaAccess))
        })
    }

    private fun deviceRow(titleRes: Int, granted: Boolean?, action: () -> Unit): LinearLayout {
        val status = when (granted) {
            true -> PermissionStatus.ACTIVE
            false -> PermissionStatus.INACTIVE
            null -> PermissionStatus.UNSUPPORTED
        }
        return PagariViews.row(
            this,
            getString(titleRes),
            summary = getString(statusRes(status)),
            iconRes = deviceIconRes(titleRes),
            statusColorRes = colorRes(status),
            onClick = action,
        )
    }

    private fun granted(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun commsGranted(): Boolean? = COMMS_PERMISSIONS.all(::granted)

    private fun callsGranted(): Boolean? =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            getSystemService(android.app.role.RoleManager::class.java)
                ?.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING) == true
        } else {
            null
        }

    private fun mediaGranted(): Boolean? =
        granted(Manifest.permission.CAMERA) && granted(Manifest.permission.RECORD_AUDIO)

    private fun requestMediaAccess() {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            android.widget.Toast.makeText(this, getString(R.string.perm_media_ok), android.widget.Toast.LENGTH_SHORT).show()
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
            android.widget.Toast.makeText(this, getString(R.string.perm_comms_ok), android.widget.Toast.LENGTH_SHORT).show()
        } else {
            requestPermissions(missing.toTypedArray(), REQ_COMMS)
        }
    }

    /** Role penyaring panggilan dipakai CallGuardService; Android meminta konfirmasi pengguna. */
    private fun requestCallScreening() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            android.widget.Toast.makeText(this, getString(R.string.perm_calls_needs_10), android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val roles = getSystemService(android.app.role.RoleManager::class.java)
        when {
            !roles.isRoleAvailable(android.app.role.RoleManager.ROLE_CALL_SCREENING) ->
                android.widget.Toast.makeText(this, getString(R.string.perm_calls_unsupported), android.widget.Toast.LENGTH_LONG).show()
            roles.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING) ->
                android.widget.Toast.makeText(this, getString(R.string.perm_calls_active), android.widget.Toast.LENGTH_SHORT).show()
            else -> {
                startActivityForResult(
                    roles.createRequestRoleIntent(android.app.role.RoleManager.ROLE_CALL_SCREENING),
                    REQ_CALL_SCREENING,
                )
                navigateFade()
            }
        }
    }

    private fun openScreen(id: String) {
        when (id) {
            "app_limit" -> if (!Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"),
                    ),
                )
                navigateFade()
            } else {
                showAccessibilityGuide()
            }
            "usage_access" -> {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                navigateFade()
            }
            "notification_access" -> {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                navigateFade()
            }
            "location" -> if (hasLocation()) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                navigateFade()
            } else {
                requestPermissions(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                    REQ_LOCATION,
                )
            }
            "battery_optimization" -> {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                navigateFade()
            }
            "website_restriction" ->
                if (AndroidPermissionStatusReader(this).read("accessibility") == PermissionStatus.ACTIVE) {
                    requestWebFilter()
                } else {
                    showAccessibilityGuide()
                }
            else -> showAccessibilityGuide()
        }
    }

    private fun requestWebFilter() {
        val consent = android.net.VpnService.prepare(this)
        if (consent == null) {
            WebFilterService.start(this)
        } else {
            startActivityForResult(consent, REQ_VPN)
            navigateFade()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) WebFilterService.start(this)
        if (requestCode == REQ_CALL_SCREENING) render()
    }

    private fun showAccessibilityGuide() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.perm_cap_accessibility)
            .setMessage(R.string.perm_accessibility_guide)
            .setPositiveButton(R.string.perm_open_settings) { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                navigateFade()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun hasLocation(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun title(text: String) = TextView(this).apply {
        id = R.id.perm_title
        this.text = text
        setTextAppearance(R.style.Pagari_Text_Title)
        setTextColor(ContextCompat.getColor(context, R.color.pagari_text))
        setPadding(0, 0, 0, dp(8))
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            androidx.core.view.ViewCompat.setAccessibilityHeading(this, true)
        }
    }

    private fun body(text: String) = TextView(this).apply {
        this.text = text
        setTextAppearance(R.style.Pagari_Text_Body)
        setTextColor(ContextCompat.getColor(context, R.color.pagari_text_mute))
        setPadding(0, 0, 0, dp(12))
    }

    private fun dp(value: Int) = PagariViews.dp(this, value)

    private fun statusRes(status: PermissionStatus) = when (status) {
        PermissionStatus.ACTIVE -> R.string.perm_status_active
        PermissionStatus.INACTIVE -> R.string.perm_status_inactive
        PermissionStatus.UNSUPPORTED -> R.string.perm_status_unsupported
    }

    private fun colorRes(status: PermissionStatus) = statusTintRes(status)

    private fun titleRes(id: String): Int? = when (id) {
        "accessibility" -> R.string.perm_cap_accessibility
        "app_limit" -> R.string.perm_cap_app_limit
        "usage_access" -> R.string.perm_cap_usage_access
        "notification_access" -> R.string.perm_cap_notification_access
        "location" -> R.string.perm_cap_location
        "social_detection" -> R.string.perm_cap_social_detection
        "website_restriction" -> R.string.perm_cap_website_restriction
        "battery_optimization" -> R.string.perm_cap_battery_optimization
        else -> null
    }

    private fun impactRes(id: String): Int? = when (id) {
        "accessibility" -> R.string.perm_impact_accessibility
        "app_limit" -> R.string.perm_impact_app_limit
        "usage_access" -> R.string.perm_impact_usage_access
        "notification_access" -> R.string.perm_impact_notification_access
        "location" -> R.string.perm_impact_location
        "social_detection" -> R.string.perm_impact_social_detection
        "website_restriction" -> R.string.perm_impact_website_restriction
        "battery_optimization" -> R.string.perm_impact_battery_optimization
        else -> null
    }

    private fun iconRes(id: String): Int = when (id) {
        "accessibility" -> R.drawable.ic_perm_accessibility
        "app_limit" -> R.drawable.ic_perm_app_limit
        "usage_access" -> R.drawable.ic_perm_usage
        "notification_access" -> R.drawable.ic_perm_notification
        "location" -> R.drawable.ic_perm_location
        "social_detection" -> R.drawable.ic_perm_social
        "website_restriction" -> R.drawable.ic_perm_website
        "battery_optimization" -> R.drawable.ic_perm_battery
        else -> R.drawable.ic_menu_generic
    }

    private fun deviceIconRes(titleResId: Int): Int = when (titleResId) {
        R.string.perm_comms -> R.drawable.ic_perm_comms
        R.string.perm_calls -> R.drawable.ic_perm_calls
        R.string.perm_media -> R.drawable.ic_perm_media
        else -> R.drawable.ic_menu_generic
    }

    private fun finishOnboarding() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SEEN, true).apply()
    }

    companion object {
        private const val PREFS = "permission_onboarding"
        private const val KEY_SEEN = "seen"
        private const val REQ_LOCATION = 20
        private const val REQ_VPN = 21
        private const val REQ_COMMS = 22
        private const val REQ_CALL_SCREENING = 23
        private const val REQ_MEDIA = 24
        private val COMMS_PERMISSIONS = arrayOf(
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_CONTACTS,
        )

        internal fun statusPriority(status: PermissionStatus): Int = when (status) {
            PermissionStatus.INACTIVE -> 0
            PermissionStatus.ACTIVE -> 1
            PermissionStatus.UNSUPPORTED -> 2
        }

        /** Warna tint ikon sesuai status: hijau aktif, merah nonaktif, abu-abu tidak didukung. */
        internal fun statusTintRes(status: PermissionStatus): Int = when (status) {
            PermissionStatus.ACTIVE -> R.color.pagari_positive_deep
            PermissionStatus.INACTIVE -> R.color.pagari_negative
            PermissionStatus.UNSUPPORTED -> R.color.pagari_text_mute
        }

        /** True bila checklist belum pernah diselesaikan atau dilewati. */
        fun shouldShow(context: Context): Boolean =
            !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_SEEN, false)
    }
}
