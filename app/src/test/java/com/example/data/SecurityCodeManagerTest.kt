package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityCodeManagerTest {

    @Test
    fun setAndVerifySecurityCode_storesSaltedHashNeverPlaintext() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = SecurityCodeManager(context)
        val uid = "user_pin_test_1"
        val secretPin = "4829"

        assertFalse(manager.isEnabled(uid))

        manager.setSecurityCode(uid, secretPin)
        assertTrue(manager.isEnabled(uid))
        assertTrue(manager.verifySecurityCode(uid, secretPin))
        assertFalse(manager.verifySecurityCode(uid, "0000"))
        assertFalse(manager.verifySecurityCode("other_user", secretPin))

        // Confirm plaintext PIN is nowhere inside the DataStore file
        val dsFile = File(context.filesDir, "datastore/relation_mg_security_code.preferences_pb")
        assertTrue(dsFile.exists())
        val rawContents = dsFile.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(rawContents.contains(secretPin))

        manager.clearSecurityCode(uid)
        assertFalse(manager.isEnabled(uid))
        assertFalse(manager.verifySecurityCode(uid, secretPin))
    }
}
