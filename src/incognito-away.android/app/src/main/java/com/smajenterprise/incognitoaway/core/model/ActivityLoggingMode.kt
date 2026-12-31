package com.smajenterprise.incognitoaway.core.model

/** When browser activity is recorded. */
enum class ActivityLoggingMode(val title: String, val summary: String) {
    ALWAYS("Always", "Keeping history on media, downloads and incognito tabs"),
    /** Follows the tab blocking schedule. Without a schedule, this is the same as [ALWAYS]. */
    SCHEDULED("During scheduled hours only", "Recording during scheduled hours"),
    OFF("Never", "No history is being recorded.")
}
