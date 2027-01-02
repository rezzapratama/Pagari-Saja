package org.openparentalguard.agent.pairing

import android.os.Handler
import android.os.Looper
import org.openparentalguard.agent.report.LastErrorStore
import org.openparentalguard.agent.sync.failureSummary
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * [releaseCode]: the secret that lets this dashboard, and only it, end the Device Owner tier (DeviceOwnerTier).
 * [remoteHost] and [remoteAuthKey]: the optional tailnet path, when the parent configured one.
 */
data class PairingResult(
    val success: Boolean,
    val token: String?,
    val message: String,
    val releaseCode: String? = null,
    val certPin: String? = null,
    val remoteHost: String? = null,
    val remoteAuthKey: String? = null,
)

/**
 * Talks to desktop-dashboard's pairing HTTP server over the LAN.
 * No JSON library: the request/response shape is two fixed fields.
 */
object PairingClient {
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** [requiredPin]: the cert the dashboard must present (PairingProtocol.pinForPairing), null on first pairing. */
    fun pair(host: String, port: String, code: String, deviceName: String, childId: String, requiredPin: String?, callback: (PairingResult) -> Unit) {
        Thread {
            val result = try {
                doPair(host, port.toInt(), code, deviceName, childId, requiredPin)
            } catch (e: javax.net.ssl.SSLHandshakeException) {
                LastErrorStore.record(e.javaClass.simpleName)
                if (requiredPin == null) PairingResult(false, null, "tls_failed")
                else PairingResult(false, null, "this phone is paired with another dashboard. Unpair it there first")
            } catch (e: Exception) {
                LastErrorStore.record(e.javaClass.simpleName)
                PairingResult(false, null, "connection failed (${failureSummary(e)})")
            }
            mainHandler.post { callback(result) }
        }.start()
    }

    internal fun doPair(host: String, port: Int, code: String, deviceName: String, childId: String, requiredPin: String?): PairingResult {
        val url = URL("https://$host:$port/pair")
        val conn = url.openConnection() as HttpURLConnection
        val captured = StringBuilder()
        TlsPinning.applyPairing(conn, captured, requiredPin)
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        conn.setRequestProperty("Content-Type", "application/json")

        OutputStreamWriter(conn.outputStream).use { it.write(PairingProtocol.requestBody(code, deviceName, childId)) }

        val responseCode = conn.responseCode
        val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
        val response = stream.bufferedReader().use { it.readText() }

        val result = PairingProtocol.parseResponse(response)
        return if (result.success) result.copy(certPin = captured.toString()) else result
    }
}
