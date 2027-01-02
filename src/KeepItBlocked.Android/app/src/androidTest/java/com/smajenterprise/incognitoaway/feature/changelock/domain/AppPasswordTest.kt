package com.smajenterprise.incognitoaway.feature.changelock.domain

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.KeystoreCipher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppPasswordTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs = AppPreferences(context)
    private val saved get() = context.getSharedPreferences("settings", Context.MODE_PRIVATE).all.values.joinToString()

    @After
    fun tearDown() {
        prefs.activityWebOn = false
        prefs.activityWebPassword = ""
        AppPassword.clear(context)
    }

    @Test
    fun isCheckedWithoutBeingSaved() {
        AppPassword.set(context, "long enough password")
        assertTrue(AppPassword.matches(context, "long enough password"))
        assertFalse(AppPassword.matches(context, "another password"))
        assertTrue(prefs.activityWebPasswordSuitable)
        assertEquals("", prefs.activityWebPassword)
        assertFalse("long enough password" in saved)

        AppPassword.clear(context)
        assertFalse(prefs.hasAppPassword)
        assertFalse(AppPassword.matches(context, ""))
    }

    @Test
    fun theCopyForTheWebIsEncrypted() {
        prefs.activityWebOn = true
        AppPassword.set(context, "long enough password")
        assertFalse("long enough password" in saved)
        assertEquals("long enough password", KeystoreCipher("activity_web_password").decrypt(prefs.activityWebPassword))
        assertNull(KeystoreCipher("activity_web_password").decrypt(prefs.activityWebPassword.reversed()))
    }

    @Test
    fun aNewPasswordStopsOldResetCodes() {
        val phoneId = PasswordResets(context).phoneId
        assertTrue(Regex("[A-Z2-9]{4}-[A-Z2-9]{4}").matches(phoneId))
        assertEquals(phoneId, PasswordResets(context).phoneId)
        AppPassword.set(context, "1234")
        assertNotEquals(phoneId, PasswordResets(context).phoneId)
    }
}
