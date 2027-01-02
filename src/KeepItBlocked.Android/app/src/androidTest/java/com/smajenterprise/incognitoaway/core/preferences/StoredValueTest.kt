package com.smajenterprise.incognitoaway.core.preferences

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoredValueTest {
    private val preferences = InstrumentationRegistry.getInstrumentation().targetContext.getSharedPreferences("StoredValueTest", Context.MODE_PRIVATE)

    private inner class Settings {
        var flag by preferences.boolean(default = true)
        var text by preferences.string()
        var names by preferences.stringSet()
        var method by preferences.enum(ChangeMethod.PASSWORD)
        var hours by preferences.map(BlockingSchedule::format, BlockingSchedule::parse)
    }

    @Before
    @After
    fun clear() {
        preferences.edit().clear().commit()
    }

    @Test
    fun startsWithTheDefaults() = with(Settings()) {
        assertTrue(flag)
        assertEquals("", text)
        assertEquals(emptySet<String>(), names)
        assertEquals(ChangeMethod.PASSWORD, method)
        assertEquals(emptyMap<String, BlockingSchedule>(), hours)
    }

    @Test
    fun readsBackWhatWasSaved() {
        val night = BlockingSchedule(21 * 60, 7 * 60)
        Settings().apply {
            flag = false
            text = "hello"
            names += "a"
            names += "b"
            method = ChangeMethod.DELAY
            hours += "site:a.com/?b=c" to night
        }
        with(Settings()) {
            assertEquals(false, flag)
            assertEquals("hello", text)
            assertEquals(setOf("a", "b"), names)
            assertEquals(ChangeMethod.DELAY, method)
            assertEquals(mapOf("site:a.com/?b=c" to night), hours)
        }
    }

    @Test
    fun ignoresValuesItCannotRead() {
        preferences.edit().putString("method", "OTHER").putStringSet("hours", setOf("a=later", "b=10:00-11:00")).commit()
        assertEquals(ChangeMethod.PASSWORD, Settings().method)
        assertEquals(setOf("b"), Settings().hours.keys)
    }
}
