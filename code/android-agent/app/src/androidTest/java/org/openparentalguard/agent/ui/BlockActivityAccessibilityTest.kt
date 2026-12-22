package org.openparentalguard.agent.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.R

/** Menguji properti aksesibilitas layar blokir yang dibaca TalkBack. */
@RunWith(AndroidJUnit4::class)
class BlockActivityAccessibilityTest {
    private fun launch(): ActivityScenario<BlockActivity> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return ActivityScenario.launch(
            BlockActivity.intent(context, "blocked_package", "com.example.test"),
        )
    }

    private fun walk(root: View, visit: (View) -> Unit) {
        visit(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) walk(root.getChildAt(index), visit)
        }
    }

    @Test
    fun every_clickable_view_has_a_label() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                walk(activity.window.decorView) { view ->
                    if (view.isClickable) {
                        val label = view.contentDescription?.toString().orEmpty().ifEmpty {
                            (view as? TextView)?.text?.toString().orEmpty()
                        }
                        assertTrue("klik tanpa label: ${view::class.java.simpleName}", label.isNotBlank())
                    }
                }
            }
        }
    }

    @Test
    fun title_is_a_heading_and_icon_is_decorative() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                var title: TextView? = null
                var icon: ImageView? = null
                walk(activity.window.decorView) { view ->
                    if (view is TextView && view.text.toString() == activity.getString(R.string.block_title)) {
                        title = view
                    }
                    if (view is ImageView) icon = view
                }
                assertNotNull("judul blokir tidak ditemukan", title)
                assertTrue("judul harus heading", ViewCompat.isAccessibilityHeading(title!!))
                assertNotNull("ikon blokir tidak ditemukan", icon)
                assertTrue("ikon harus dekoratif", icon!!.contentDescription == null)
            }
        }
    }

    @Test
    fun no_stop_control_exists() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                walk(activity.window.decorView) { view ->
                    val label = (
                        view.contentDescription?.toString().orEmpty() + " " +
                            ((view as? TextView)?.text?.toString().orEmpty())
                        ).lowercase()
                    assertFalse("kontrol hentikan: $label", label.contains("hentikan") || label.contains("stop"))
                }
            }
        }
    }

    @Test
    fun back_finishes_the_screen() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                activity.onBackPressedDispatcher.onBackPressed()
                assertTrue("layar blokir harus selesai setelah kembali", activity.isFinishing)
            }
        }
    }
}
