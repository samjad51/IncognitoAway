package com.smajenterprise.incognitoaway.core.model

/** What it takes to weaken protection. Strengthening it never needs approval. */
enum class ChangeMethod {
    PASSWORD, DELAY, PARTNER;

    fun title(setupFor: SetupFor): String = when (this) {
        PASSWORD -> "Password"
        DELAY -> "3-day delay"
        PARTNER -> "${setupFor.contactTitle} only"
    }

    fun summary(setupFor: SetupFor): String = when (this) {
        PASSWORD -> "Enter a password to turn off or unblock anything."
        DELAY -> "Create an unlock code, then wait 3 days before you can turn off or unblock anything, so that you don't turn off a setting under impulse. Or get an instant code from ${setupFor.aContact}. Your password won't skip the wait."
        PARTNER -> "Only a code sent to your ${setupFor.contact} lets you turn off or unblock anything. Your password and 3-day codes won't work."
    }

    /** An unlock code is needed, and the app password doesn't work instead. */
    val needsCode: Boolean get() = this != PASSWORD

    companion object {
        fun fromName(name: String?): ChangeMethod = entries.firstOrNull { it.name == name } ?: PASSWORD
    }
}
