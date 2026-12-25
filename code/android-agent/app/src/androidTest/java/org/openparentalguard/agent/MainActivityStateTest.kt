package org.openparentalguard.agent

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityStateTest {
    private lateinit var context: Context
    private var previousOnboarding: Boolean? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val onboarding = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        val seenKey = "seen"
        previousOnboarding = if (onboarding.contains(seenKey)) onboarding.getBoolean(seenKey, false) else null
        onboarding.edit().putBoolean(seenKey, true).commit()

        // Instrumentation berjalan di proses target; mencabut izin di sini mematikan runner.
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
    fun rotation_keeps_pairing_fields_and_expanded_lan_panel() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<EditText>(R.id.pair_host).setText("192.168.1.10")
                activity.findViewById<EditText>(R.id.pair_port).setText("48219")
                activity.findViewById<EditText>(R.id.pair_code).setText("123456")
                activity.findViewById<EditText>(R.id.pair_name).setText("Ponsel Anak")
                val advanced = activity.findViewById<View>(R.id.pair_advanced)
                advanced.performClick()
                assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.pair_lan_fields).visibility)
                assertEquals(
                    activity.getString(R.string.pair_advanced_expanded),
                    ViewCompat.getStateDescription(advanced),
                )
            }

            scenario.recreate()

            scenario.onActivity { activity ->
                assertEquals(
                    "192.168.1.10",
                    activity.findViewById<EditText>(R.id.pair_host).text.toString(),
                )
                assertEquals(
                    "48219",
                    activity.findViewById<EditText>(R.id.pair_port).text.toString(),
                )
                assertEquals(
                    "123456",
                    activity.findViewById<EditText>(R.id.pair_code).text.toString(),
                )
                assertEquals(
                    "Ponsel Anak",
                    activity.findViewById<EditText>(R.id.pair_name).text.toString(),
                )
                assertEquals(
                    "panel LAN harus tetap terbuka setelah rotasi",
                    View.VISIBLE,
                    activity.findViewById<View>(R.id.pair_lan_fields).visibility,
                )
                val advanced = activity.findViewById<View>(R.id.pair_advanced)
                assertEquals(
                    activity.getString(R.string.pair_advanced_expanded),
                    ViewCompat.getStateDescription(advanced),
                )
                val chevron = advanced.findViewById<ImageView>(R.id.row_chevron)
                assertEquals(90f, chevron.rotation, 0.1f)
            }
        }
    }
}
