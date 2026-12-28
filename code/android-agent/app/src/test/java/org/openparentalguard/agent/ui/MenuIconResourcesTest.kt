package org.openparentalguard.agent.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuIconResourcesTest {

    private val drawableDir: File = listOf(
        File(System.getProperty("user.dir"), "app/src/main/res/drawable"),
        File(System.getProperty("user.dir"), "src/main/res/drawable"),
    ).firstOrNull { it.exists() } ?: File(System.getProperty("user.dir"), "app/src/main/res/drawable")

    @Test
    fun all_menu_icon_drawables_exist() {
        val expected = listOf(
            "ic_menu_home", "ic_menu_pairing", "ic_menu_permissions", "ic_menu_actions",
            "ic_menu_report", "ic_menu_about", "ic_menu_settings", "ic_menu_advanced",
            "ic_menu_sos", "ic_menu_generic",
            "ic_perm_accessibility", "ic_perm_app_limit", "ic_perm_usage", "ic_perm_notification",
            "ic_perm_location", "ic_perm_social", "ic_perm_website", "ic_perm_battery",
            "ic_perm_comms", "ic_perm_calls", "ic_perm_media",
            "ic_about_report", "ic_about_support", "ic_about_privacy", "ic_about_language",
        )
        for (name in expected) {
            val file = File(drawableDir, "$name.xml")
            assertTrue("drawable $name.xml harus ada", file.exists())
            val xml = file.readText()
            assertTrue("$name harus lebar 24dp", xml.contains("android:width=\"24dp\""))
            assertTrue("$name harus tinggi 24dp", xml.contains("android:height=\"24dp\""))
        }
    }

    @Test
    fun drawable_count_includes_all_menu_icons() {
        val xmlFiles = drawableDir.listFiles()?.filter { it.name.endsWith(".xml") } ?: emptyList()
        assertTrue("jumlah drawable XML minimal 38 (13 lama + 25 menu)", xmlFiles.size >= 38)
    }
}
