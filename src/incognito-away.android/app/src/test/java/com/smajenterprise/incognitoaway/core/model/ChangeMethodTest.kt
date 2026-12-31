package com.smajenterprise.incognitoaway.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangeMethodTest {
    @Test
    fun onlyThePasswordMethodAcceptsThePassword() {
        assertEquals(listOf(ChangeMethod.DELAY, ChangeMethod.PARTNER), ChangeMethod.entries.filter { it.needsCode })
    }

    @Test
    fun savedNamesStillLoad() {
        ChangeMethod.entries.forEach { assertEquals(it, ChangeMethod.fromName(it.name)) }
        assertEquals(ChangeMethod.PASSWORD, ChangeMethod.fromName(null))
    }
}
