package com.smajenterprise.incognitoaway.core.util

object Hostname {
    private val PATTERN = Regex("^(?=.{4,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]{0,61}[a-z0-9]$")

    /** Whether [text] is a full domain name in lower case, such as "dns.example.com". */
    fun isValid(text: String): Boolean = PATTERN.matches(text)
}
