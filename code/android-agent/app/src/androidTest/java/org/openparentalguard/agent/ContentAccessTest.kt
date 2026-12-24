package org.openparentalguard.agent

import android.Manifest
import android.provider.Telephony
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.openparentalguard.agent.sync.CommsReader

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
}
