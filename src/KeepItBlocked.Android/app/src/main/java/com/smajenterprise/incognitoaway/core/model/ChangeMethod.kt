package com.smajenterprise.incognitoaway.core.model

/** What it takes to weaken protection. Strengthening it never needs approval. */
enum class ChangeMethod(val title: String, val summary: String) {
    PASSWORD("App password", "Enter your app password to turn off or unblock anything."),
    DELAY("3-day delay", "Create an unlock code, then wait 3 days before you can turn off or unblock anything. Or get a code from an accountability partner. Your password won't skip the wait."),
    PARTNER("Accountability partner only", "Only a code sent to your accountability partner lets you turn off or unblock anything. Your password and 3-day codes won't work.");

    /** An unlock code is needed, and the app password doesn't work instead. */
    val needsCode: Boolean get() = this != PASSWORD

    companion object {
        fun fromName(name: String?): ChangeMethod = entries.firstOrNull { it.name == name } ?: PASSWORD
    }
}
