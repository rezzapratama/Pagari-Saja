package org.openparentalguard.agent.ui

import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.MainActivity
import org.openparentalguard.agent.R
import org.openparentalguard.agent.permission.PermissionActivity

@RunWith(AndroidJUnit4::class)
class MenuIconTest {

    private lateinit var context: Context
    private var previousOnboarding: Boolean? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val prefs = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        previousOnboarding = if (prefs.contains("seen")) prefs.getBoolean("seen", false) else null
        prefs.edit().putBoolean("seen", true).commit()
    }

    @After
    fun tearDown() {
        val prefs = context.getSharedPreferences("permission_onboarding", Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (previousOnboarding == null) remove("seen") else putBoolean("seen", previousOnboarding!!)
        }.commit()
    }

    private fun collectImageViews(root: View): List<ImageView> {
        val result = mutableListOf<ImageView>()
        fun walk(view: View) {
            if (view is ImageView && view.id != R.id.row_chevron) result.add(view)
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) walk(view.getChildAt(i))
            }
        }
        walk(root)
        return result
    }

    @Test
    fun main_menu_rows_have_24dp_icon_left_of_title() {
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
            scenario.onActivity { activity ->
                val expectedPx = activity.resources.getDimensionPixelSize(R.dimen.icon_menu)
                val icons = collectImageViews(activity.window.decorView).filter {
                    it.layoutParams?.width == expectedPx && it.layoutParams?.height == expectedPx
                }
                assertTrue("layar utama harus punya ikon menu 24 dp", icons.size >= 3)
                for (icon in icons) {
                    if (icon.importantForAccessibility == View.IMPORTANT_FOR_ACCESSIBILITY_NO) continue
                    val desc = icon.contentDescription?.toString().orEmpty()
                    assertTrue("ikon menu harus punya contentDescription", desc.isNotEmpty())
                    assertFalse(
                        "contentDescription tidak boleh nama resource",
                        desc.startsWith("ic_"),
                    )
                }
                for (icon in icons) {
                    if (icon.contentDescription.isNullOrEmpty()) {
                        assertEquals(
                            "ikon tanpa deskripsi harus dekoratif",
                            View.IMPORTANT_FOR_ACCESSIBILITY_NO,
                            icon.importantForAccessibility,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun permission_capability_rows_have_24dp_icon() {
        ActivityScenario.launch<PermissionActivity>(PermissionActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val expectedPx = activity.resources.getDimensionPixelSize(R.dimen.icon_menu)
                val icons = collectImageViews(activity.window.decorView).filter {
                    it.layoutParams?.width == expectedPx && it.layoutParams?.height == expectedPx
                }
                assertTrue("layar izin harus punya ikon 24 dp untuk kapabilitas", icons.size >= 8)
            }
        }
    }

    @Test
    fun about_menu_rows_have_24dp_icon() {
        ActivityScenario.launch<AboutActivity>(AboutActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val expectedPx = activity.resources.getDimensionPixelSize(R.dimen.icon_menu)
                val icons = collectImageViews(activity.window.decorView).filter {
                    it.layoutParams?.width == expectedPx && it.layoutParams?.height == expectedPx
                }
                assertEquals("tentang harus punya 4 ikon menu", 4, icons.size)
            }
        }
    }

    @Test
    fun every_menu_icon_is_labelled_or_decorative() {
        ActivityScenario.launch<AboutActivity>(AboutActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val expectedPx = activity.resources.getDimensionPixelSize(R.dimen.icon_menu)
                val icons = collectImageViews(activity.window.decorView).filter {
                    it.layoutParams?.width == expectedPx && it.layoutParams?.height == expectedPx
                }
                assertTrue(icons.isNotEmpty())
                for (icon in icons) {
                    val desc = icon.contentDescription?.toString().orEmpty()
                    if (desc.isEmpty()) {
                        assertEquals(
                            "ikon menu tanpa deskripsi harus dekoratif",
                            View.IMPORTANT_FOR_ACCESSIBILITY_NO,
                            icon.importantForAccessibility,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun empty_description_is_decorative() {
        var description: String? = "belum diisi"
        var important = -1
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val icon = PagariViews.icon(context, R.drawable.ic_menu_generic, "", R.color.pagari_icon_active)
            description = icon.contentDescription?.toString()
            important = icon.importantForAccessibility
        }
        assertNull(description)
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, important)
    }
}
