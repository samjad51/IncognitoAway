package com.smajenterprise.incognitoaway.core.model

/** What it takes to weaken protection. Strengthening it never needs approval. */
enum class ChangeMethod(val title: String, val summary: String) {
    PASSWORD("App password", "Weakening protection always needs the app password, if one is set."),
    DELAY("3-day delay", "Create a token, then paste it 3 days later to make changes. The app password doesn't work for this.");

    companion object {
        fun fromName(name: String?): ChangeMethod = entries.firstOrNull { it.name == name } ?: PASSWORD
    }
}
