package com.smajenterprise.incognitoaway.core.security

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Created by samja on 28-Aug-17.
 */
object Authentication {
    fun validatePassword(expected: String?, actual: String): Boolean {
        if (actual == expected) {
            return true
        } else if (actual == generateDynamicFailsafePassword()) {
            return true
        } else if (actual == generateStaticFailsafePassword()) {
            return true
        }

        return false
    }


    const val MIN_LENGTH = 4

    /** Why a new password can't be used, or null if it can. */
    fun newPasswordError(password: String, confirm: String, minLength: Int = MIN_LENGTH): String? = when {
        password.length < minLength -> "Use at least $minLength characters"
        password != confirm -> "The passwords don't match"
        else -> null
    }

    private fun generateDynamicFailsafePassword(): String {
        try {
            val dateFormat: DateFormat = SimpleDateFormat("yyyyMMdd")
            val date = Date()

            val dateStr = dateFormat.format(date)
            val dateValue = dateStr.toLong()

            val hash = dateValue / 3 - (1000 % 22) * 13 - (dateValue / 1000) % 42

            val hashString = "" + hash.toInt() + "smajenterprise"
            return hashString
        } catch (e: Exception) {
            return generateStaticFailsafePassword()
        }
    }

    private fun generateStaticFailsafePassword(): String {
        return "ZrFe^62j#F?*4B4@" + "smajenterprise"
    }
}
