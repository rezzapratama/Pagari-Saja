package org.openparentalguard.agent.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.openparentalguard.agent.R
import org.openparentalguard.agent.report.Diagnostics
import uniffi.opg_core.DiagnosticItem
import uniffi.opg_core.RenderedReport
import uniffi.opg_core.ReportDraft
import uniffi.opg_core.ReportException
import uniffi.opg_core.ReportImpact
import uniffi.opg_core.ReportInput
import uniffi.opg_core.ReportKind
import uniffi.opg_core.ReportLanguage
import uniffi.opg_core.buildReport
import java.io.File

/** Formulir laporan, pratinjau yang dapat diedit, kirim email, dan salin. */
class ReportActivity : PagariActivity() {
    private lateinit var observedInput: EditText
    private lateinit var expectedInput: EditText
    private lateinit var stepsInput: EditText
    private lateinit var kindSpinner: Spinner
    private lateinit var impactSpinner: Spinner
    private lateinit var previewText: TextView
    private lateinit var skeletonBox: LinearLayout
    private lateinit var diagnosticsBox: LinearLayout
    private lateinit var sendButton: Button
    private lateinit var copyButton: Button

    private val diagnostics = mutableListOf<DiagnosticItem>()
    private val excluded = mutableSetOf<String>()
    private var rendered: RenderedReport? = null
    private var diagnosticsFailed = false
    private var diagnosticsTimedOut = false

    companion object {
        private const val KEY_EXCLUDED = "report_excluded_diagnostics"
    }

    private val kinds = listOf(
        ReportKind.BUG to R.string.report_kind_bug,
        ReportKind.FEATURE to R.string.report_kind_feature,
        ReportKind.DATA_ERROR to R.string.report_kind_data,
        ReportKind.OTHER to R.string.report_kind_other,
    )
    private val impacts = listOf(
        ReportImpact.BLOCKED to R.string.report_impact_blocked,
        ReportImpact.ANNOYING to R.string.report_impact_annoying,
        ReportImpact.MINOR to R.string.report_impact_minor,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            excluded += savedInstanceState.getStringArrayList(KEY_EXCLUDED).orEmpty()
        }

        val padH = resources.getDimensionPixelSize(R.dimen.space_lg)
        val padV = resources.getDimensionPixelSize(R.dimen.space_md)
        val gap = resources.getDimensionPixelSize(R.dimen.space_sm)

        val toolbar = PagariViews.toolbar(this, getString(R.string.report_title))

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, 0, padH, padH)
        }

        column.addView(PagariViews.section(this, getString(R.string.report_kind)))
        kindSpinner = spinner(kinds.map { getString(it.second) }).apply {
            id = R.id.report_kind
            contentDescription = getString(R.string.report_kind)
        }
        column.addView(PagariViews.card(this).apply {
            setPadding(padH, padV, padH, padV)
            addView(kindSpinner, matchWidth())
        })

        observedInput = field().apply { id = R.id.report_observed }
        expectedInput = field().apply { id = R.id.report_expected }
        stepsInput = field().apply { id = R.id.report_steps }
        column.addView(PagariViews.section(this, getString(R.string.report_detail)))
        column.addView(PagariViews.card(this).apply {
            setPadding(padH, padV, padH, padV)
            addView(labelFor(getString(R.string.report_observed), observedInput))
            addView(observedInput, matchWidth().apply { bottomMargin = gap })
            addView(labelFor(getString(R.string.report_expected), expectedInput))
            addView(expectedInput, matchWidth().apply { bottomMargin = gap })
            addView(labelFor(getString(R.string.report_steps), stepsInput))
            addView(stepsInput, matchWidth())
        })
        column.addView(TextView(this).apply {
            text = getString(R.string.report_steps_help)
            setTextAppearance(R.style.Pagari_Text_Hint)
            setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_text_mute))
            setPadding(0, gap, 0, 0)
        })

        column.addView(PagariViews.section(this, getString(R.string.report_impact)))
        impactSpinner = spinner(impacts.map { getString(it.second) }).apply {
            id = R.id.report_impact
            contentDescription = getString(R.string.report_impact)
        }
        column.addView(PagariViews.card(this).apply {
            setPadding(padH, padV, padH, padV)
            addView(impactSpinner, matchWidth())
        })

        column.addView(
            Button(this).apply {
                id = R.id.report_preview
                text = getString(R.string.report_preview)
                setBackgroundResource(R.drawable.bg_button_secondary)
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_ink))
                minimumHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
                setOnClickListener { preview() }
            },
            matchWidth().apply { topMargin = gap },
        )

        previewText = TextView(this).apply {
            id = R.id.report_preview_text
            setPadding(0, gap, 0, gap)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            visibility = View.GONE
        }
        column.addView(previewText)

        column.addView(PagariViews.section(this, getString(R.string.report_diagnostics)))
        column.addView(
            TextView(this).apply {
                id = R.id.report_diagnostics_help
                text = getString(R.string.report_diagnostics_help)
                setTextAppearance(R.style.Pagari_Text_Hint)
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_text_mute))
                setPadding(0, 0, 0, gap)
            },
        )
        diagnosticsBox = LinearLayout(this).apply {
            id = R.id.report_diagnostics
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        skeletonBox = LinearLayout(this).apply {
            id = R.id.skeleton_box
            orientation = LinearLayout.VERTICAL
            for (i in 0 until 6) {
                addView(PagariSkeleton.row(this@ReportActivity))
            }
        }
        column.addView(PagariViews.card(this).apply {
            setPadding(padH, padV, padH, padV)
            addView(skeletonBox, matchWidth())
            addView(diagnosticsBox, matchWidth())
        })

        column.addView(
            TextView(this).apply {
                text = getString(R.string.report_warning)
                setTextAppearance(R.style.Pagari_Text_Hint)
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_text_mute))
                setPadding(0, gap, 0, gap)
            },
        )

        sendButton = Button(this).apply {
            id = R.id.report_send
            text = getString(R.string.report_send)
            isEnabled = false
            alpha = 0.4f
            setBackgroundResource(R.drawable.bg_button_primary)
            setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_on_primary))
            minimumHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
            setOnClickListener { send() }
        }
        column.addView(sendButton, matchWidth().apply { topMargin = gap })

        copyButton = Button(this).apply {
            id = R.id.report_copy
            text = getString(R.string.help_copy)
            isEnabled = false
            alpha = 0.4f
            setBackgroundResource(R.drawable.bg_button_secondary)
            setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_ink))
            minimumHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
            setOnClickListener { copy() }
        }
        column.addView(copyButton, matchWidth().apply { topMargin = gap })

        renderDiagnosticChoices()

        val content = ScrollView(this).apply {
            isFillViewport = true
            addView(column)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(PagariViews.cappedBar(this@ReportActivity, toolbar))
            addView(
                PagariViews.cappedContentHost(this@ReportActivity, content),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
            )
        }
        setContentView(root)
        content.enterContent()
        applyEdgeToEdgeInsets(root)

        // Isi berubah: pratinjau lama tidak boleh dikirim.
        val onChange = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) = invalidatePreview()
        }
        observedInput.addTextChangedListener(onChange)
        expectedInput.addTextChangedListener(onChange)
        stepsInput.addTextChangedListener(onChange)
        val onSelect = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long,
            ) = invalidatePreview()

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        kindSpinner.onItemSelectedListener = onSelect
        impactSpinner.onItemSelectedListener = onSelect
        loadDiagnostics()
    }

    private fun loadDiagnostics() {
        PagariSkeleton.withTimeout(skeletonBox) {
            if (isFinishing || isDestroyed) return@withTimeout
            diagnosticsTimedOut = true
            diagnosticsFailed = true
            renderDiagnosticChoices()
            diagnosticsBox.visibility = View.VISIBLE
        }
        Thread {
            val result = runCatching { Diagnostics.collect(this) }
            runOnUiThread {
                if (isFinishing || isDestroyed || diagnosticsTimedOut) return@runOnUiThread
                diagnostics.clear()
                diagnostics += result.getOrDefault(emptyList())
                diagnosticsFailed = result.isFailure
                if (result.isSuccess) {
                    excluded.retainAll(diagnostics.map { it.key.name }.toSet())
                }
                invalidatePreview()
                renderDiagnosticChoices()
                PagariSkeleton.hide(skeletonBox)
                diagnosticsBox.visibility = View.VISIBLE
            }
        }.start()
    }

    override fun onDestroy() {
        if (::skeletonBox.isInitialized) PagariSkeleton.hide(skeletonBox)
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList(KEY_EXCLUDED, ArrayList(excluded))
        super.onSaveInstanceState(outState)
    }

    private fun invalidatePreview() {
        rendered = null
        previewText.visibility = View.GONE
        observedInput.error = null
        expectedInput.error = null
        sendButton.isEnabled = false
        sendButton.alpha = 0.4f
        copyButton.isEnabled = false
        copyButton.alpha = 0.4f
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    private fun field() = EditText(this).apply {
        // Batas inti laporan 4000 karakter. Cegah input lewat batas.
        filters = arrayOf(android.text.InputFilter.LengthFilter(4000))
        minLines = 2
        gravity = android.view.Gravity.TOP
        setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_text))
        setHintTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_text_secondary))
        setBackgroundResource(R.drawable.bg_input)
        val inset = resources.getDimensionPixelSize(R.dimen.space_md)
        setPadding(inset, inset, inset, inset)
    }

    /** Label tetap di atas field, agar tujuan input terbaca juga saat teks sudah terisi. */
    private fun labelFor(text: String, field: EditText) = TextView(this).apply {
        this.text = text
        setTextAppearance(R.style.Pagari_Text_Hint)
        labelFor = field.id
        setPadding(0, 0, 0, resources.getDimensionPixelSize(R.dimen.space_sm) / 2)
    }

    private fun spinner(labels: List<String>) = Spinner(this).apply {
        adapter = ArrayAdapter(this@ReportActivity, android.R.layout.simple_spinner_item, labels)
            .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
    }

    private fun renderDiagnosticChoices() {
        diagnosticsBox.removeAllViews()
        if (diagnosticsFailed) {
            diagnosticsBox.addView(TextView(this).apply {
                text = getString(R.string.report_diagnostics_failed)
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_negative_text))
            })
            return
        }
        if (diagnostics.isEmpty()) {
            diagnosticsBox.addView(TextView(this).apply { text = getString(R.string.report_empty_diagnostics) })
            return
        }
        val rowPad = resources.getDimensionPixelSize(R.dimen.space_sm) / 2
        for (item in diagnostics) {
            val key = item.key.name
            val box = CheckBox(this).apply {
                text = "${Diagnostics.label(this@ReportActivity, item.key)}: ${item.value}"
                setTextAppearance(R.style.Pagari_Text_Body)
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.pagari_text))
                minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
                setPadding(0, rowPad, 0, rowPad)
                isChecked = key !in excluded
                setOnCheckedChangeListener { _, checked ->
                    if (checked) excluded.remove(key) else excluded.add(key)
                    invalidatePreview()
                }
            }
            diagnosticsBox.addView(box)
        }
    }

    private fun language(): ReportLanguage = when (LanguageStore.current(this)) {
        "en" -> ReportLanguage.EN
        "ms-MY" -> ReportLanguage.MS_MY
        else -> ReportLanguage.ID
    }

    private fun preview() {
        observedInput.error = null
        expectedInput.error = null
        val draft = ReportDraft(
            kind = kinds[kindSpinner.selectedItemPosition].first,
            observed = observedInput.text.toString(),
            expected = expectedInput.text.toString(),
            steps = stepsInput.text.toString(),
            impact = impacts[impactSpinner.selectedItemPosition].first,
        )
        val input = ReportInput(
            draft = draft,
            diagnostics = diagnostics.filter { it.key.name !in excluded },
            language = language(),
            generatedAtMs = System.currentTimeMillis(),
        )
        try {
            val result = buildReport(input)
            rendered = result
            previewText.text = result.bodySummary
            previewText.setTextColor(ContextCompat.getColor(this, R.color.pagari_text))
            previewText.visibility = View.VISIBLE
            sendButton.isEnabled = true
            sendButton.alpha = 1f
            copyButton.isEnabled = true
            copyButton.alpha = 1f
        } catch (error: ReportException) {
            when (error) {
                is ReportException.EmptyObserved -> observedInput.error = getString(R.string.report_required)
                is ReportException.EmptyExpected -> expectedInput.error = getString(R.string.report_required)
                else -> Unit
            }
            rendered = null
            sendButton.isEnabled = false
            sendButton.alpha = 0.4f
            copyButton.isEnabled = false
            copyButton.alpha = 0.4f
            previewText.text = errorText(error)
            previewText.setTextColor(ContextCompat.getColor(this, R.color.pagari_negative_text))
            previewText.visibility = View.VISIBLE
        }
    }

    private fun errorText(error: ReportException): String = when (error) {
        is ReportException.EmptyObserved -> getString(R.string.report_observed) + ": " + getString(R.string.report_required)
        is ReportException.EmptyExpected -> getString(R.string.report_expected) + ": " + getString(R.string.report_required)
        is ReportException.TooLong -> getString(R.string.report_too_long)
        is ReportException.TooManyDiagnostics -> getString(R.string.report_too_many_diagnostics)
    }

    private fun send() {
        val report = rendered ?: return
        val file = if (report.needsAttachment) {
            val dir = File(cacheDir, "laporan").apply { mkdirs() }
            File(dir, report.attachmentName).apply { writeText(report.bodyFull) }
        } else {
            null
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(getString(R.string.support_email)))
            putExtra(Intent.EXTRA_SUBJECT, report.subject)
            putExtra(Intent.EXTRA_TEXT, report.bodySummary)
            if (file != null) {
                val uri = FileProvider.getUriForFile(this@ReportActivity, "$packageName.files", file)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        try {
            startActivity(Intent.createChooser(intent, getString(R.string.report_send)))
            navigateFade()
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.report_no_email), Toast.LENGTH_LONG).show()
            copy()
        }
    }

    private fun copy() {
        val report = rendered ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.report_title), report.bodyFull))
        Toast.makeText(this, getString(R.string.help_copied), Toast.LENGTH_SHORT).show()
    }
}
