package com.smajenterprise.incognitoaway.feature.activitylog.domain

/** Something that happened in a browser, as shown on the Activity screen. */
data class EventLog(
    val type: Type,
    /** What the browser called it: a file, video or song's name. */
    val title: String,
    /** The rest of the browser's notification. For [Type.MULTIMEDIA], the site's address. */
    val body: String,
    /** Milliseconds since 1970. */
    val recordedAt: Long,
    /** The incognito tab was closed. Always false for other types. */
    val wasBlocked: Boolean = false,
    /** Set by the database. */
    val id: Long = 0
) {
    /** [id] is saved in the database and used by the website (activity-crypto.ts). */
    enum class Type(val id: String) {
        INCOGNITO_TAB("IncognitoTab"),
        DOWNLOAD("Download"),
        MULTIMEDIA("MultiMedia");

        companion object {
            fun fromId(id: String): Type = entries.first { it.id == id }
        }
    }

    /** [body] as a short address, e.g. "youtube.com". */
    val site: String get() = body.removePrefix("https://").removePrefix("http://").removePrefix("www.")
}
