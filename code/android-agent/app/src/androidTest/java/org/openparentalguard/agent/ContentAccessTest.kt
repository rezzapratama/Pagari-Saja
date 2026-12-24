package org.openparentalguard.agent

import android.Manifest
import android.provider.Telephony
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.sync.CommsReader
import org.openparentalguard.agent.sync.NotificationContentStore
import org.openparentalguard.agent.sync.RulesStore
import uniffi.opg_core.RecordInput
import uniffi.opg_core.RecordKind

/** The real SMS provider path: the newest inbox row is read by id, and only the body asked for. */
@RunWith(AndroidJUnit4::class)
class ContentAccessTest {
    @Before
    fun grantSmsPermission() = grantRuntimePermission(Manifest.permission.READ_SMS)

    @Test
    fun readsOneSmsBodyById() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY),
            null,
            null,
            "${Telephony.Sms.DATE} DESC",
        )
        assertTrue("provider harus dapat dibaca", cursor != null)
        cursor!!.use {
            Assume.assumeTrue("inbox harus berisi minimal satu SMS", it.moveToFirst())
            val id = it.getLong(0).toString()
            assertEquals(it.getString(1), CommsReader.readMessageBody(context, "sms:$id"))
        }
        assertNull(CommsReader.readMessageBody(context, "sms:not-a-number"))
        assertNull(CommsReader.readMessageBody(context, "ntf:com.example:1"))
    }

    @Test
    fun notificationContentFallsBackToNewestMessageForTheSamePackage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = RulesStore.sharedStorage(context)!!
        val now = System.currentTimeMillis()
        val id = NotificationContentStore.recordId("com.example.t042", now)
        val payload = JSONObject()
            .put("package", "com.example.t042")
            .put("time_ms", now)
            .put("body", "isi uji")
            .toString()
        storage.append(
            RecordInput(id, RecordKind.NOTIFICATION_RECORD, "android", now.toULong(), payload),
        )
        try {
            assertEquals("isi uji", NotificationContentStore.read(context, id))
            assertEquals("isi uji", NotificationContentStore.read(context, "ntf:com.example.t042:${now + 1}"))
            assertNull(NotificationContentStore.read(context, "ntf:com.example.lain:$now"))
        } finally {
            storage.delete(id)
        }
    }
}
