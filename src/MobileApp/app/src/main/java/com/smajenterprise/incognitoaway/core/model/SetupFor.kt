package com.smajenterprise.incognitoaway.core.model

/** Who the app is being set up for. Asked during onboarding, where it decides the setup steps and starting settings. */
enum class SetupFor(val title: String, val summary: String, val startingLoggingMode: ActivityLoggingMode) {
    SELF("For me", "I want to block content on my own phone.", ActivityLoggingMode.OFF),
    SOMEONE_ELSE("For my child or someone else", "I'm setting up a phone that they use.", ActivityLoggingMode.ALWAYS);

    companion object {
        /** People who set the app up before this was asked have nothing saved, and count as [SELF]. */
        fun fromName(name: String?): SetupFor = entries.firstOrNull { it.name == name } ?: SELF
    }
}
