package com.smajenterprise.incognitoaway.feature.changelock.domain

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Signs with the real Android Keystore and device ID; only the clock is moved. */
@RunWith(AndroidJUnit4::class)
class DelayTokensTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val now = DelayTokens.systemClock(context)

    private fun checkAfter(token: String, ms: Long) =
        DelayTokens(context) { now.copy(wall = now.wall + ms, elapsed = now.elapsed + ms) }.check(token)

    @Test
    fun tokenWorksThreeDaysLater() {
        val token = DelayTokens(context) { now }.create()!!
        assertTrue(checkAfter(token, 0) is DelayToken.Result.NotYet)
        assertEquals(DelayToken.Result.Valid, checkAfter(token, DelayToken.DELAY_MS + 1000))
        assertEquals(DelayToken.Result.Expired, checkAfter(token, DelayToken.DELAY_MS + DelayToken.VALID_MS + 1000))
    }
}
