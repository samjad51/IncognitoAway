package com.smajenterprise.incognitoaway.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangeMethodTest {
    @Test
    fun onlyThePasswordMethodAcceptsThePassword() {
        assertEquals(listOf(ChangeMethod.DELAY, ChangeMethod.PARTNER), ChangeMethod.entries.filter { it.needsCode })
    }
}
