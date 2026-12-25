package org.openparentalguard.agent.pairing

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.core.CameraSelector
import org.openparentalguard.agent.R
import org.openparentalguard.agent.ui.PagariActivity
import org.openparentalguard.agent.ui.PagariViews
import org.openparentalguard.agent.ui.applyEdgeToEdgeInsets
import org.openparentalguard.agent.ui.enterContent
import org.openparentalguard.agent.ui.navigateFade
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pemindai QR pairing. Mengembalikan URI mentah di [EXTRA_URI].
 *
 * Kamera hanya dipakai di perangkat anak. Bila izin ditolak, layar memberi
 * jalan kembali ke formulir manual di [org.openparentalguard.agent.MainActivity].
 */
class QrScannerActivity : PagariActivity() {

    companion object {
        const val EXTRA_URI = "pairing_uri"
        internal const val REQUEST_CAMERA = 7
    }

    private lateinit var previewView: PreviewView
    private lateinit var message: TextView
    private lateinit var retry: Button
    private lateinit var provider: ProcessCameraProvider
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val reader = MultiFormatReader().apply {
        setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)))
    }
    private val found = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        previewView = PreviewView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            // Kamera bukan konten yang berguna untuk pembaca layar; pesan di bawah menjelaskan.
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        message = TextView(this).apply {
            id = R.id.qr_message
            text = getString(R.string.qr_camera_hint)
            setTextAppearance(R.style.Pagari_Text_Hint)
            val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
            setPadding(padH, resources.getDimensionPixelSize(R.dimen.space_lg), padH, resources.getDimensionPixelSize(R.dimen.space_sm))
            accessibilityLiveRegion = android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        val manual = Button(this).apply {
            id = R.id.qr_manual
            text = getString(R.string.qr_manual)
            minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
            setBackgroundResource(R.drawable.bg_button_secondary)
            setTextColor(ContextCompat.getColor(this@QrScannerActivity, R.color.pagari_ink))
            setOnClickListener {
                finish()
                navigateFade()
            }
        }
        retry = Button(this).apply {
            id = R.id.qr_retry
            text = getString(R.string.qr_camera_retry)
            visibility = android.view.View.GONE
            minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
            setBackgroundResource(R.drawable.bg_button_primary)
            setTextColor(ContextCompat.getColor(this@QrScannerActivity, R.color.pagari_on_primary))
            setOnClickListener { retryCamera() }
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(message)
            addView(retry, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
                setMargins(padH, 0, padH, resources.getDimensionPixelSize(R.dimen.space_sm))
            })
            addView(manual, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
                setMargins(padH, 0, padH, resources.getDimensionPixelSize(R.dimen.space_lg))
            })
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(
                PagariViews.cappedBar(
                    this@QrScannerActivity,
                    PagariViews.toolbar(this@QrScannerActivity, getString(R.string.pair_scan_qr)),
                ),
            )
            addView(previewView)
            addView(
                PagariViews.cappedContentHost(this@QrScannerActivity, bottom),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        setContentView(root)
        applyEdgeToEdgeInsets(root)
        bottom.enterContent()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_CAMERA) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            retry.visibility = android.view.View.GONE
            startCamera()
        } else {
            showCameraError(getString(R.string.qr_camera_denied))
        }
    }

    @androidx.annotation.VisibleForTesting
    internal fun showCameraError(text: String) {
        message.text = text
        retry.visibility = android.view.View.VISIBLE
    }

    private fun retryCamera() {
        message.text = getString(R.string.qr_camera_hint)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            retry.visibility = android.view.View.GONE
            startCamera()
        } else {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
        }
    }

    private fun startCamera() {
        message.text = getString(R.string.qr_camera_hint)
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analysisExecutor, ::analyze)
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            } catch (_: Exception) {
                // Kamera gagal dibuka: beri tahu dan pertahankan jalur isi manual.
                showCameraError(getString(R.string.qr_camera_failed))
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun analyze(image: ImageProxy) {
        try {
            if (found.get()) return
            val width = image.width
            val height = image.height
            val plane = image.planes[0]
            val buffer = plane.buffer
            val base = buffer.position()
            val limit = buffer.limit()
            // Salin per baris. Loop per piksel terlalu lambat untuk setiap frame.
            val y = ByteArray(width * height)
            for (row in 0 until height) {
                val start = base + row * plane.rowStride
                val length = minOf(width, limit - start)
                if (length <= 0) break
                buffer.position(start)
                buffer.get(y, row * width, length)
            }
            val source = PlanarYUVLuminanceSource(y, width, height, 0, 0, width, height, false)
            val text = try {
                reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
            if (text != null && found.compareAndSet(false, true)) {
                runOnUiThread {
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_URI, text))
                    finish()
                    navigateFade()
                }
            }
        } finally {
            image.close()
        }
    }

    override fun onDestroy() {
        analysisExecutor.shutdown()
        if (::provider.isInitialized) provider.unbindAll()
        super.onDestroy()
    }
}
