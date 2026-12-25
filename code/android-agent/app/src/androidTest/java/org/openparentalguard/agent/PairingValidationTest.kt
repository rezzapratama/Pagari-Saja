package org.openparentalguard.agent

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PairingValidationTest {
    private lateinit var context: Context
    private var previousOnboarding: Boolean? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val onboarding = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        previousOnboarding = if (onboarding.contains("seen")) onboarding.getBoolean("seen", false) else null
        onboarding.edit().putBoolean("seen", true).commit()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @After
    fun tearDown() {
        val onboarding = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        onboarding.edit().apply {
            if (previousOnboarding == null) remove("seen") else putBoolean("seen", previousOnboarding!!)
        }.commit()
    }

    private fun launch(): ActivityScenario<MainActivity> =
        ActivityScenario.launch(Intent(context, MainActivity::class.java))

    @Test
    fun empty_pairing_marks_all_required_fields_and_status() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                val host = activity.findViewById<EditText>(R.id.pair_host)
                val port = activity.findViewById<EditText>(R.id.pair_port)
                val code = activity.findViewById<EditText>(R.id.pair_code)
                val name = activity.findViewById<EditText>(R.id.pair_name)
                val status = activity.findViewById<TextView>(R.id.pair_status)
                name.setText("")

                activity.findViewById<Button>(R.id.pair_submit).performClick()

                val required = activity.getString(R.string.pair_fill_all)
                assertNotNull("host kosong harus ditandai", host.error)
                assertNotNull("port kosong harus ditandai", port.error)
                assertNotNull("kode kosong harus ditandai", code.error)
                assertNotNull("nama kosong harus ditandai", name.error)
                assertEquals("status TalkBack harus teks polos", required, status.contentDescription?.toString())
                assertFalse("status TalkBack tidak boleh memuat glyph", status.contentDescription.toString().startsWith("!"))
            }
        }
    }

    @Test
    fun invalid_port_and_code_are_marked_together_and_status_has_no_glyph() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<EditText>(R.id.pair_host).setText("192.168.1.10")
                activity.findViewById<EditText>(R.id.pair_port).setText("99999")
                activity.findViewById<EditText>(R.id.pair_code).setText("12")
                activity.findViewById<EditText>(R.id.pair_name).setText("Ponsel Anak")
                val status = activity.findViewById<TextView>(R.id.pair_status)

                activity.findViewById<Button>(R.id.pair_submit).performClick()

                assertEquals(
                    activity.getString(R.string.pair_invalid_port),
                    activity.findViewById<EditText>(R.id.pair_port).error?.toString(),
                )
                assertEquals(
                    activity.getString(R.string.pair_invalid_code_length),
                    activity.findViewById<EditText>(R.id.pair_code).error?.toString(),
                )
                assertEquals(
                    "status TalkBack harus teks polos",
                    activity.getString(R.string.pair_invalid_port),
                    status.contentDescription?.toString(),
                )
                assertFalse("status TalkBack tidak boleh memuat glyph", status.contentDescription.toString().startsWith("!"))
            }
        }
    }

    @Test
    fun status_content_description_has_no_decorative_symbol_on_resume() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                val status = activity.findViewById<TextView>(R.id.pair_status)
                assertEquals(
                    activity.getString(R.string.pair_not_paired),
                    status.contentDescription?.toString(),
                )
            }
        }
    }
}
