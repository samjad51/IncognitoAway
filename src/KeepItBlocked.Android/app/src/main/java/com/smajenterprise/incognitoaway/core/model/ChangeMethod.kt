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
        PASSWORD -> "Instant, for anyone who knows it"
        DELAY -> "Don't give in to impulse. You have to wait 3 days to turn off protection. In a genuine hurry? You can get an instant code from ${setupFor.aContact}."
        PARTNER -> "Only a code sent to ${setupFor.aContact} works. Your password and 3-day codes won't."
    }

    /** An unlock code is needed, and the app password doesn't work instead. */
    val needsCode: Boolean get() = this != PASSWORD

    companion object {
        fun fromName(name: String?): ChangeMethod = entries.firstOrNull { it.name == name } ?: PASSWORD
    }
}
