package com.smajenterprise.incognitoaway.core.model

/** What it takes to weaken protection. Strengthening it never needs approval. */
enum class ChangeMethod(val title: String, val summary: String) {
    PASSWORD("App password", "Enter your app password to turn off or unblock anything."),
    DELAY("3-day delay", "Create an unlock code, then wait 3 days before you can turn off or unblock anything. Your password won't skip the wait.");

    companion object {
        fun fromName(name: String?): ChangeMethod = entries.firstOrNull { it.name == name } ?: PASSWORD
    }
}
