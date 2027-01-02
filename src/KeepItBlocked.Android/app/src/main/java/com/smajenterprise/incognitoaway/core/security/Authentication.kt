package com.smajenterprise.incognitoaway.core.security

object Authentication {
    const val MIN_LENGTH = 4

    /** Why a new password can't be used, or null if it can. */
    fun newPasswordError(password: String, confirm: String, minLength: Int = MIN_LENGTH): String? = when {
        password.length < minLength -> "Use at least $minLength characters"
        password != confirm -> "The passwords don't match"
        else -> null
    }
}
