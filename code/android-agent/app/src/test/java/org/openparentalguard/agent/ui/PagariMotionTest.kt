package org.openparentalguard.agent.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PagariMotionTest {

    private val animDir: File = listOf(
        File(System.getProperty("user.dir"), "app/src/main/res/anim"),
        File(System.getProperty("user.dir"), "src/main/res/anim"),
    ).firstOrNull { it.exists() } ?: File(System.getProperty("user.dir"), "app/src/main/res/anim")

    @Test
    fun transition_durations_do_not_exceed_300ms() {
        assertTrue(PagariMotion.NAV_FADE_MS <= 300L)
        assertTrue(PagariMotion.CONTENT_SCALE_MS <= 300L)
        assertTrue(PagariMotion.SLIDE_MS <= 300L)
        assertTrue(PagariMotion.MAX_TRANSITION_MS <= 300L)
    }

    @Test
    fun all_anim_xml_files_use_duration_at_most_300ms() {
        val files = animDir.listFiles()?.filter { it.name.endsWith(".xml") } ?: emptyList()
        assertTrue("harus ada file animasi XML", files.isNotEmpty())
        for (file in files) {
            val xml = file.readText()
            val pattern = Regex("android:duration=\"(\\d+)\"")
            val durations = pattern.findAll(xml).map { it.groupValues[1].toInt() }
            for (d in durations) {
                assertTrue("${file.name} durasi $d ms harus ≤ 300", d <= 300)
            }
        }
    }

    @Test
    fun transition_animations_use_ease_out_interpolator() {
        val files = animDir.listFiles()?.filter { it.name.endsWith(".xml") } ?: emptyList()
        assertTrue("harus ada file animasi XML", files.isNotEmpty())
        for (file in files) {
            val xml = file.readText()
            assertTrue(
                "${file.name} harus memakai decelerate (ease-out)",
                xml.contains("decelerate_interpolator"),
            )
        }
    }

    @Test
    fun enter_and_exit_animation_files_exist() {
        val expected = listOf(
            "pagari_fade_in.xml", "pagari_fade_out.xml",
            "pagari_slide_in.xml", "pagari_slide_out.xml",
        )
        for (name in expected) {
            assertTrue("$name harus ada", File(animDir, name).exists())
        }
    }

    @Test
    fun reduced_motion_zeroes_enter_and_exit_duration() {
        assertEquals(0L, PagariMotion.animatedDuration(false, PagariMotion.CONTENT_SCALE_MS))
        assertEquals(0L, PagariMotion.animatedDuration(false, PagariMotion.SLIDE_MS))
        assertEquals(
            PagariMotion.CONTENT_SCALE_MS,
            PagariMotion.animatedDuration(true, PagariMotion.CONTENT_SCALE_MS),
        )
    }
}
