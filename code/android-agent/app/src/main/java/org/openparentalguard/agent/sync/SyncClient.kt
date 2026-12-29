package org.openparentalguard.agent.sync

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import java.io.IOException
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject
import org.openparentalguard.agent.pairing.DeviceIdentity
import org.openparentalguard.agent.permission.PermissionHealthStore
import org.openparentalguard.agent.permission.PermissionMonitor
import uniffi.opg_core.PermissionAlert
import org.openparentalguard.agent.pairing.TlsPinning
import org.openparentalguard.agent.remote.AudioClip
import org.openparentalguard.agent.remote.CameraSnapshot
import org.openparentalguard.agent.remote.RemoteSessionNotice
import org.openparentalguard.agent.remote.chooseFailureReason
import org.openparentalguard.agent.report.LastErrorStore
import org.openparentalguard.agent.service.AppMonitorAccessibilityService
import org.openparentalguard.agent.service.SyncForegroundService
import org.openparentalguard.agent.service.WebFilterService
import org.openparentalguard.agent.ui.BlockActivity
import uniffi.opg_core.ReleaseReason
import uniffi.opg_core.ReleaseReport
import uniffi.opg_core.focusAnchorOnReceipt
import uniffi.opg_core.digestAuditEntries
import uniffi.opg_core.encodeReleaseReport

private const val PREFS_NAME = "pairing"
private const val KEY_RELEASE_CODE = "release_code"
// Parent-provisioned remote path. The host stays in prefs; the auth key lives
// wrapped in RemoteKeyStore and is discarded after the first join.
private const val KEY_REMOTE_HOST = "remote_host"
// Legacy plain value, migrated into RemoteKeyStore on the next tick.
private const val KEY_REMOTE_AUTH_KEY = "remote_authkey"
private const val TAG = "SyncClient"
private const val POLL_INTERVAL_MS = 30_000L
// Short slice so a permission change can wake the loop before the full poll.
private const val PERMISSION_CHECK_MS = 5_000L
private const val MAX_REMOTE_BYTES = 512 * 1024

/** Hostname of the embedded node; the tailnet stores it on first join. */
private fun remoteHostname(): String {
    val model = android.os.Build.MODEL.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
    return "pagari-" + model.ifEmpty { "android" }
}

/**
 * Periodically pushes this device's status and pulls the blocked-app list
 * from the desktop dashboard, over the same LAN pairing connection. Runs on
 * a plain background thread for the process's lifetime — not a foreground
 * service, so polling stops if Android kills the process while backgrounded.
 */
object SyncClient {
    @Volatile private var started = false
    private var pushes = 0 // only the sync thread touches it
    private val remote = RemoteSupervisor() // only the sync thread touches it

    @Volatile private var watching = false

    /**
     * Poll status izin tiap 5 detik. Saat berubah, kirim status segera.
     * Ini menjaga keterlambatan dashboard di bawah 10 detik tanpa
     * memperpendek siklus sinkronisasi penuh.
     */
    fun watchPermissionChanges(context: Context) {
        if (watching) return
        watching = true
        val app = context.applicationContext
        Thread {
            var last = PermissionHealthStore.latest(app) ?: ""
            while (true) {
                try {
                    val health = PermissionMonitor.check(app)
                    if (health.snapshot != null && health.snapshot != last) {
                        last = health.snapshot
                        pushStatusNow(app, health)
                    }
                } catch (e: Exception) {
                    // Satu kegagalan tidak boleh mematikan pemantau permanen.
                    LastErrorStore.record(e.javaClass.simpleName)
                    Log.w(TAG, "Permission watcher failed", e)
                }
                try {
                    Thread.sleep(5_000)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    watching = false
                    break
                }
            }
        }.start()
    }

    /** Kirim status sekali dengan pengaturan yang tersimpan. */
    private fun pushStatusNow(context: Context, permission: PermissionMonitor.Result) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString("token", null) ?: return
        val host = prefs.getString("host", null) ?: return
        val port = prefs.getString("port", null)?.toIntOrNull() ?: return
        val pin = prefs.getString("cert_pin", null)?.takeIf { TlsPinning.pinnedSyncAllowed(it) } ?: return
        val hasReleaseCode = prefs.getString(KEY_RELEASE_CODE, null) != null
        try {
            pushStatus(host, port, token, pin, context, DeviceOwnerTier.tier(context, hasReleaseCode), permission)
        } catch (e: Exception) {
            Log.w(TAG, "Immediate permission push failed", e)
        }
    }

    fun isPaired(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString("token", null) != null

    fun start(context: Context) {
        loadCachedRules(context)
        if (started) return
        started = true
        val app = context.applicationContext
        // Every fix feeds the local zone evaluator; queued events ride the next push.
        LocationTracker.onFix = { fix -> GeofenceStore.evaluate(app, fix) }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Retensi bukti obrolan: sekali per proses, di luar thread sync.
        Thread { ChatEvidenceStore.prune(app) }.start()
        Thread {
            while (true) {
                var policiesApplied = false
                // Before the push and whether or not the dashboard is reachable: a matched
                // SMS waits in the alert queue until a push gets through. Caught on its own,
                // so a provider failure can't stop the sync that carries every other rule.
                try {
                    KeywordAlerts.report(
                        context,
                        SmsKeywordScanner.scan(context, RulesStore.keywords, RulesStore.rulesLoaded),
                    )
                } catch (e: Exception) {
                    LastErrorStore.record(e.javaClass.simpleName)
                    Log.w(TAG, "SMS keyword scan failed", e)
                }
                val token = prefs.getString("token", null)
                val host = prefs.getString("host", null)
                val port = prefs.getString("port", null)?.toIntOrNull()
                val hasReleaseCode = prefs.getString(KEY_RELEASE_CODE, null) != null
                val pin = prefs.getString("cert_pin", null)
                // Fail closed: only sync once a cert is pinned, never over an unpinned (accept-any) connection.
                val pinned = pin?.takeIf { TlsPinning.pinnedSyncAllowed(it) }
                val remoteHost = prefs.getString(KEY_REMOTE_HOST, null)
                prefs.getString(KEY_REMOTE_AUTH_KEY, null)?.let {
                    // Hapus salinan lama hanya setelah kunci tersimpan di Keystore.
                    if (RemoteKeyStore.save(context, it)) {
                        prefs.edit().remove(KEY_REMOTE_AUTH_KEY).apply()
                    }
                }
                val remoteKey = RemoteKeyStore.load(context)
                // Stored node state works after onboarding discards the single-use key.
                val remoteEnabled = remoteHost != null && remoteHostValid(remoteHost) &&
                    (remoteKey != null || RemoteNode.hasState(context))
                if (token != null && pinned == null) {
                    Log.w(TAG, "Paired before sec1 (no pinned cert) — re-pair to enable encrypted sync")
                }
                var lanOk: Boolean? = null
                if (token != null && host != null && port != null && pinned != null) {
                    lanOk = try {
                        // Rules first: their answer is where an unpaired phone learns it was released.
                        if (pullRules(host, port, token, pinned, context)) {
                            // Before the push, so the status names what this tick's rules paused.
                            applyDeviceOwnerPolicies(context)
                            policiesApplied = true
                            pushStatus(host, port, token, pinned, context, DeviceOwnerTier.tier(context, hasReleaseCode))
                            syncFocus(context)
                        }
                        true
                    } catch (e: Exception) {
                        LastErrorStore.record(e.javaClass.simpleName)
                        // LAN hiccup or dashboard offline; the remote path may cover it.
                        // Logged, because a bug in building the push lands here too.
                        Log.w(TAG, "LAN sync failed; retrying next tick", e)
                        // Data could not get through: text the parent's number once per SOS.
                        SosSender.sendSmsFallback(context)
                        false
                    }
                }
                if (lanOk == true) remote.lanSucceeded() else if (lanOk == false) remote.lanFailed()

                // The node is a fallback, not the default: it starts after repeated LAN
                // failure or urgent work, and sleeps after idle. Starting joins the
                // tailnet and blocks for seconds; acceptable on the sync thread.
                val urgent =
                    SosSender.pending(context).isNotEmpty() || KeywordAlerts.pending(context).isNotEmpty() ||
                        ExceptionRequests.pending(context).isNotEmpty()
                val online = NetworkState.isOnline(context)
                when (remote.tick(remoteEnabled, urgent, online, RemoteNode.status() != "off")) {
                    RemoteSupervisor.Action.START -> {
                        val started = RemoteNode.start(context, remoteKey.orEmpty(), remoteHostname())
                        remote.onStartResult(started)
                        // The key is single use; stored state now authenticates the node.
                        if (started) RemoteKeyStore.discardKey(context)
                    }
                    RemoteSupervisor.Action.STOP -> RemoteNode.stop()
                    RemoteSupervisor.Action.NONE -> {}
                }
                // LAN was just tried, so retry over the tailnet in the same tick.
                val retry = remoteRetryTarget(lanOk, remote.isUp, remoteHost, token, port, pinned)
                if (retry != null) {
                    try {
                        if (pullRules(retry.host, retry.port, retry.token, retry.pin, context, viaNode = true)) {
                            applyDeviceOwnerPolicies(context)
                            policiesApplied = true
                            pushStatus(retry.host, retry.port, retry.token, retry.pin, context, DeviceOwnerTier.tier(context, hasReleaseCode), viaNode = true)
                            syncFocus(context)
                        }
                        remote.remoteTrafficOk()
                    } catch (e: Exception) {
                        LastErrorStore.record(e.javaClass.simpleName)
                        Log.w(TAG, "Remote sync failed", e)
                    }
                }
                // Also with the dashboard unreachable: limits still run out and Accessibility can still go off.
                if (!policiesApplied) applyDeviceOwnerPolicies(context)
                FocusNotice.update(context)
                var waited = 0L
                while (waited < POLL_INTERVAL_MS) {
                    Thread.sleep(PERMISSION_CHECK_MS)
                    waited += PERMISSION_CHECK_MS
                    // Wake early so a revoked permission reaches the parent within 10 s.
                    if (token != null && PermissionMonitor.hasChanged(context)) break
                }
            }
        }.start()
    }

    /**
     * Menyalin sesi fokus dari aturan terakhir ke penyimpanan lokal.
     * Sesi yang dihapus orang tua juga dihapus di sini.
     */
    private fun syncFocus(context: Context) {
        val prefs = FocusStore.android(context)
        val session = RulesStore.focus
        val stored = FocusStore.load(prefs)
        if (session == null) {
            if (stored != null) {
                FocusStore.clear(prefs)
                BlockActivity.dismissActiveFocus()
            }
            return
        }
        if (stored == session) return
        val now = System.currentTimeMillis().toULong()
        // Sesi pertama yang tiba terlambat (ponsel offline saat mulai) dihitung dari waktu tiba.
        val effective = if (stored == null) focusAnchorOnReceipt(session, now) else session
        FocusStore.save(prefs, effective, SystemClock.elapsedRealtime())
        if (stored != null) BlockActivity.dismissActiveFocus()
    }

    /**
     * Starts the DNS filter when the parent turned web on and consent exists,
     * and keeps [WebFilterState] honest when it cannot run.
     */
    private fun applyWebFilter(context: Context, caps: Capabilities) {
        if (!caps.web) {
            WebFilterState.set(WebFilterState.OFF)
            WebFilterService.stop(context)
            return
        }
        if (VpnService.prepare(context) != null) {
            WebFilterState.set(WebFilterState.CONSENT_REVOKED)
            return
        }
        WebFilterService.start(context)
    }

    private fun alertJson(alert: PermissionAlert): JSONObject = JSONObject()
        .put("child_id", alert.childId)
        .put(
            "changes",
            JSONArray().apply {
                alert.changes.forEach { change ->
                    put(
                        JSONObject()
                            .put("capability_id", change.capabilityId)
                            .put("from", change.from.name.lowercase())
                            .put("to", change.to.name.lowercase()),
                    )
                }
            },
        )
        .put("window_start_ms", alert.windowStartMs.toLong())
        .put("dedupe_key", alert.dedupeKey)

    private fun pushStatus(
        host: String,
        port: Int,
        token: String,
        pin: String,
        context: Context,
        tier: String,
        permission: PermissionMonitor.Result? = null,
        viaNode: Boolean = false,
    ) {
        val accessibilityOn = AppMonitorAccessibilityService.isOn(context)
        if (accessibilityOn) EnforcementFailures.resolve("accessibility_off")
        else EnforcementFailures.report("accessibility_off")
        val conn = if (viaNode) null else (URL("https://$host:$port/status").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Content-Type", "application/json")
        }
        if (conn != null) {
            TlsPinning.applyPinned(conn, pin)
            // Fail here while the dashboard is unreachable (the phone is away from home),
            // before reading usage stats and the call/SMS/contact providers for nothing.
            conn.connect()
        }
        val fg = RulesStore.lastForegroundPackage ?: ""
        val usageMs = UsageStatsReader.todayTotalForegroundMs(context)
        val weekly = UsageStatsReader.last7DaysUsage(context)
        val caps = RulesStore.capabilities
        if (caps.location) LocationTracker.ensureStarted(context) else LocationTracker.stop(context)
        applyWebFilter(context, caps)
        // Off means nothing waits for delivery; the listener also stops recording.
        // Only once rules are known: before that, caps reads as all-off.
        if (RulesStore.rulesLoaded && !caps.notifications) NotificationMetaStore.clear(context)
        val comms = if (Consent.commsDue(pushes, caps)) CommsReader.read(context) else null
        val alerts = KeywordAlerts.pending(context)
        val exceptionRequests = ExceptionRequests.pending(context)
        val blockedCategories = BlockedCategories.pending(context)
        // Present (even empty) while location is on: tells the dashboard the phone
        // evaluates zones itself. Null keeps the old dashboard-side evaluation.
        val geofence = if (caps.location) GeofenceStore.pending(context) else null
        // SOS is safety, not a monitored feature: it rides every push.
        val sos = SosSender.pending(context).map { SosEvent(it.id, it.timeMs, it.lat, it.lon) }
        // Only while the parent has both web and history on.
        val visits = if (caps.web && caps.webHistory) DomainHistoryStore.pending(context) else null
        val notifications = if (caps.notifications) NotificationMetaStore.pending(context) else null
        val contentResult = revealContent(context)
        val blockedAttempts = BlockedAttemptStore.pending(context)
        val remoteFrame = remoteFrame(context)
        BypassMonitor.check(context)
        TamperMonitor.check(context)
        val health = permission ?: PermissionMonitor.check(context)
        val body = SyncProtocol.statusBody(
            token, fg, System.currentTimeMillis() / 1000, usageMs, weekly,
            Consent.location(LocationTracker.lastFix, caps),
            if (caps.location) LocationTracker.availability(context) else null,
            geofence, sos, comms, alerts, tier,
            accessibilityOn, DeviceOwnerTier.paused(context), EnforcementFailures.snapshot(),
            webStatus = WebFilterState.status,
            domainVisits = visits,
            notificationMeta = notifications,
            exceptionRequests = exceptionRequests,
            dataUsage = if (caps.dataUsage) DataUsageReader.today(context) else emptyList(),
            blockedCategories = blockedCategories,
            contentResult = contentResult,
            blockedAttempts = blockedAttempts,
            remoteFrame = remoteFrame,
            rulesVersion = RulesStore.rulesVersion,
            permissionHealth = health.snapshot?.let { JSONObject(it) },
            permissionAlert = health.alert?.let { alertJson(it) },
        )
        if (viaNode) {
            val reply = RemoteNode.request("POST", "https://$host:$port/status", body, "application/json", pin)
            if (reply.status !in 200..299) throw IOException("dashboard returned ${reply.status}")
        } else {
            OutputStreamWriter(conn!!.outputStream).use { it.write(body) }
            conn.inputStream.use { it.readBytes() }
        }
        // Counted only once the dashboard took it: a failed comms push (e.g. network
        // not up yet right after boot) is retried next tick, not 5 minutes later.
        pushes++
        // Same for alerts. If the response is lost after the dashboard stored them,
        // they are resent; the dashboard drops the duplicates.
        KeywordAlerts.delivered(context, alerts)
        ExceptionRequests.delivered(context, exceptionRequests)
        BlockedCategories.delivered(context, blockedCategories)
        if (geofence != null) GeofenceStore.delivered(context, geofence.size)
        SosSender.delivered(context, sos.size)
        if (visits != null) DomainHistoryStore.delivered(context, visits)
        if (notifications != null) NotificationMetaStore.delivered(context, notifications)
        if (contentResult != null) RulesStore.markContentAnswered(contentResult.id)
        if (blockedAttempts.isNotEmpty()) BlockedAttemptStore.delivered(context, blockedAttempts)
        if (remoteFrame != null) RulesStore.markRemoteAnswered(remoteFrame.id)
    }

    /**
     * Answers the one pending remote session request with one still.
     * Media lives only in this value until the push finishes.
     */
    private fun remoteFrame(context: Context): RemoteFrame? {
        val request = RulesStore.remoteRequest ?: return null
        val isCamera = request.kind == "camera_front" || request.kind == "camera_back"
        val cameraGranted = !isCamera ||
            context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        // Setiap jalur galat lewat satu fungsi murni (FR-006), agar urutan alasan tetap.
        fun refused(
            consent: Boolean = true,
            expired: Boolean = false,
            notice: RemoteSessionNotice.Outcome = RemoteSessionNotice.Outcome.SHOWN,
            captured: Boolean = true,
            tooLarge: Boolean = false,
        ) = RemoteFrame(
            request.id,
            request.kind,
            "",
            "",
            0,
            false,
            chooseFailureReason(
                consent = consent,
                expired = expired,
                appAllowed = notice != RemoteSessionNotice.Outcome.APP_OFF,
                channelOn = notice != RemoteSessionNotice.Outcome.CHANNEL_OFF,
                cameraGranted = cameraGranted,
                captured = captured,
                tooLarge = tooLarge,
            ),
        )
        if (!RulesStore.remoteSessionConsent) return refused(consent = false)
        if (request.expiresAtMs <= System.currentTimeMillis()) return refused(expired = true)
        val notice = RemoteSessionNotice.show(context, request.kind)
        if (notice != RemoteSessionNotice.Outcome.SHOWN) return refused(notice = notice)
        val media = try {
            when (request.kind) {
                "camera_front", "camera_back" -> CameraSnapshot.capture(context, request.kind == "camera_front")
                "microphone" -> AudioClip.capture(context)
                "screen" -> AppMonitorAccessibilityService.instance?.captureScreenJpeg()
                else -> null
            }
        } finally {
            RemoteSessionNotice.hide(context)
        } ?: return refused(captured = false)
        if (media.size > MAX_REMOTE_BYTES) return refused(tooLarge = true)
        val mime = if (request.kind == "microphone") "audio/wav" else "image/jpeg"
        val data = Base64.encodeToString(media, Base64.NO_WRAP)
        return RemoteFrame(request.id, request.kind, mime, data, media.size.toLong(), true)
    }

    /**
     * Answers the one pending reveal request. The body lives only in this
     * value, never on disk beyond the encrypted notification store.
     */
    private fun revealContent(context: Context): ContentResult? {
        val request = RulesStore.contentRequest
        val result = SyncProtocol.revealResult(
            request,
            RulesStore.messageContentConsent,
            System.currentTimeMillis(),
        ) { pending ->
            when (pending.kind) {
                "sms" -> CommsReader.readMessageBody(context, pending.recordId)
                "notification" -> NotificationContentStore.read(context, pending.recordId)
                else -> null
            }
        }
        return result
    }

    /**
     * Applies the last rules pulled before this process started, so blocks, limits
     * and call rules hold after a restart away from the dashboard. No-op once rules
     * are known.
     */
    @Synchronized
    fun loadCachedRules(context: Context) {
        if (RulesStore.rulesLoaded) return
        val json = RulesStore.loadRules(context) ?: return
        // Cache is the last accepted snapshot; its policy_version was the old engine's, so don't compare it.
        if (!applyRules(json, context, versioned = false)) {
            Log.w(TAG, "Ignoring unreadable cached rules; waiting for the next sync")
        }
    }

    /** False once the dashboard has released this phone (the parent unpaired it). */
    // Caught on its own so a policy error can't stop syncing.
    private fun applyDeviceOwnerPolicies(context: Context) {
        try {
            val hasReleaseCode = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_RELEASE_CODE, null) != null
            val failed = DeviceOwnerTier.enforce(context, hasReleaseCode)
            EnforcementFailures.retain("suspend_refused", failed)
            failed.forEach { EnforcementFailures.report("suspend_refused", it) }
            EnforcementFailures.resolve("suspend_error")
        } catch (e: Exception) {
            LastErrorStore.record(e.javaClass.simpleName)
            EnforcementFailures.report("suspend_error")
            Log.w(TAG, "Device Owner policies failed; retrying next tick", e)
        }
    }

    private fun pullRules(
        host: String,
        port: Int,
        token: String,
        pin: String,
        context: Context,
        viaNode: Boolean = false,
    ): Boolean {
        // token is server-generated hex (gen_token), so it needs no query escaping.
        val url = "https://$host:$port/rules?token=$token"
        val status: Int
        val body: String
        if (viaNode) {
            val reply = RemoteNode.request("GET", url, "", "", pin)
            status = reply.status
            body = reply.body
        } else {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            TlsPinning.applyPinned(conn, pin)
            status = conn.responseCode
            body = if (status == HttpURLConnection.HTTP_GONE) {
                conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            } else {
                conn.inputStream.bufferedReader().use { it.readText() }
            }
        }
        if (status == HttpURLConnection.HTTP_GONE) {
            val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_RELEASE_CODE, null)
            if (SyncProtocol.isRelease(body, code) && code != null) {
                // Jangan hapus apa pun sebelum dashboard mengonfirmasi laporan.
                if (ReleaseGate.mayWipe(reportRelease(host, port, token, code, pin, context, viaNode))) {
                    unpairedByParent(context)
                    return false
                }
                return true
            }
            throw IOException("dashboard returned $status")
        }
        if (status !in 200..299) throw IOException("dashboard returned $status")
        if (applyRules(body, context)) {
            RulesStore.saveRules(context, body)
        }
        return true
    }

    /**
     * Kirim laporan terakhir ke dashboard. True hanya bila dashboard menyimpannya.
     * Gagal berarti data tetap utuh dan sinkronisasi berikutnya mencoba lagi.
     */
    private fun reportRelease(
        host: String,
        port: Int,
        token: String,
        code: String,
        pin: String,
        context: Context,
        viaNode: Boolean = false,
    ): Boolean {
        return try {
            val report = ReleaseReport(
                childId = DeviceIdentity.childId(context),
                releasedAtMs = System.currentTimeMillis().toULong(),
                policyVersion = RulesStore.rulesVersion,
                auditDigest = digestAuditEntries(ByteArray(0)),
                reason = ReleaseReason.OWNER_RELEASE,
            )
            val body = encodeReleaseReport(report)
            val url = "https://$host:$port/release?token=$token&code=$code"
            val ok = if (viaNode) {
                RemoteNode.request("POST", url, body.toString(Charsets.UTF_8), "application/json", pin).status == HttpURLConnection.HTTP_OK
            } else {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Content-Type", "application/json")
                }
                TlsPinning.applyPinned(conn, pin)
                conn.outputStream.use { it.write(body) }
                conn.responseCode == HttpURLConnection.HTTP_OK
            }
            if (!ok) Log.w(TAG, "Release report refused")
            ok
        } catch (e: Exception) {
            LastErrorStore.record(e.javaClass.simpleName)
            Log.w(TAG, "Release report failed; keeping data for a retry", e)
            false
        }
    }

    /** Gives the phone back: no Device Owner tier, no rules, no pairing, no alerts left for a future dashboard. */
    private fun unpairedByParent(context: Context) {
        DeviceOwnerTier.release(context)
        RemoteNode.clear(context)
        RemoteKeyStore.clear(context)
        FocusStore.clear(FocusStore.android(context))
        BlockActivity.dismissActiveFocus()
        remote.reset()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        RulesStore.clear()
        RulesStore.rulesLoaded = true
        GeofenceStore.clear(context)
        SosSender.clear(context)
        KeywordAlerts.delivered(context, KeywordAlerts.pending(context))
        ExceptionRequests.clear(context)
        BlockedCategories.clear(context)
        ChatEvidenceStore.deleteAll(context)
        NotificationContentStore.deleteAll(context)
        PermissionHealthStore.deleteAll(context)
        // Wipe last: the deleteAll helpers reopen the shared store if it is gone.
        RulesStore.wipe(context)
        Log.i(TAG, "Unpaired by the parent: rules lifted, Device Owner tier released")
    }

    /**
     * Hands one payload to the shared engine. Returns false when the payload is
     * invalid: the last good rules stay in force and the caller must not cache it.
     */
    @Synchronized
    private fun applyRules(json: String, context: Context, versioned: Boolean = true): Boolean {
        val wasLoaded = RulesStore.rulesLoaded
        val before = RulesStore.capabilities
        val contentBefore = RulesStore.messageContentConsent
        val expected = if (versioned) SyncProtocol.parseExpectedVersion(json) else null
        val accepted = RulesStore.replace(json, expected)
        if (!accepted) {
            Log.w(TAG, "Rules rejected; keeping the last good set")
            EnforcementFailures.report("rules_rejected")
            return false
        }
        EnforcementFailures.resolve("rules_rejected")
        RulesStore.rulesLoaded = true
        ChatEvidenceStore.deleteBefore(context, RulesStore.chatEvidenceWipeBeforeMs)
        if (contentBefore && !RulesStore.messageContentConsent) NotificationContentStore.deleteAll(context)
        if (!wasLoaded || RulesStore.capabilities != before) SyncForegroundService.showNotice(context)
        BlockActivity.recheckActiveFocus()
        return true
    }
}
