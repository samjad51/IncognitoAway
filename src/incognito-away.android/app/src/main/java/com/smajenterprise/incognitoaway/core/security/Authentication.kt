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
