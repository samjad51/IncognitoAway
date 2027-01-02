package com.smajenterprise.incognitoaway.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthenticationTest {
    @Test
    fun newPasswordMustBeLongEnoughAndMatch() {
        assertNull(Authentication.newPasswordError("1234", "1234"))
        assertEquals("Use at least 4 characters", Authentication.newPasswordError("123", "123"))
        assertEquals("Use at least 12 characters", Authentication.newPasswordError("12345678901", "12345678901", minLength = 12))
        assertNull(Authentication.newPasswordError("123456789012", "123456789012", minLength = 12))
        assertEquals("The passwords don't match", Authentication.newPasswordError("1234", "1235"))
    }
}
