package com.smajenterprise.incognitoaway.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupForTest {
    @Test
    fun loggingStartsOffOnlyForSelf() {
        assertEquals(ActivityLoggingMode.OFF, SetupFor.SELF.startingLoggingMode)
        assertEquals(ActivityLoggingMode.ALWAYS, SetupFor.SOMEONE_ELSE.startingLoggingMode)
    }

    @Test
    fun savedNamesAreRead() {
        SetupFor.entries.forEach { assertEquals(it, SetupFor.fromName(it.name)) }
    }

    @Test
    fun missingOrUnknownMeansSelf() {
        assertEquals(SetupFor.SELF, SetupFor.fromName(null))
        assertEquals(SetupFor.SELF, SetupFor.fromName("OTHER"))
    }
}
