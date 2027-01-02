package com.smajenterprise.incognitoaway.feature.partneralerts.domain

import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.core.model.DnsProvider
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Something the accountability partner is emailed about. [category] and [detail] must match the enums in the API's
 * SyncDeviceRequest.cs, which refuses check-ins with any others. Never add sites or apps
 * that the user chose: those stay on the phone. Only the app's own settings, such as [MediaBlock], can be named.
 */
enum class PartnerEvent(val category: String, val detail: String) {
    NOTIFICATION_ACCESS_LOST("protectionStopped", "notificationAccess"),
    BROWSER_SILENCED("protectionStopped", "browserSilenced"),
    WEB_FILTER_STOPPED("protectionStopped", "webFilterStopped"),
    APP_BLOCKING_STOPPED("protectionStopped", "appBlockingStopped"),
    STRICT_INCOMPLETE("protectionStopped", "strictIncomplete"),
    UNINSTALL_PROTECTION_STOPPED("protectionStopped", "uninstallProtection"),

    WEB_FILTER_TURNED_OFF("protectionReduced", "webFilterOff"),
    SITE_UNBLOCKED("protectionReduced", "siteUnblocked"),
    REDDIT_MEDIA_SHOWN("protectionReduced", "redditMediaShown"),
    X_MEDIA_SHOWN("protectionReduced", "xMediaShown"),
    SAFE_SEARCH_TURNED_OFF("protectionReduced", "safeSearchOff"),
    YOUTUBE_UNRESTRICTED("protectionReduced", "youTubeRestrictedOff"),
    BROWSER_DNS_UNBLOCKED("protectionReduced", "browserDnsUnblocked"),

    FILTER_CHANGED_TO_ADULT("protectionReduced", "filterAdult"),
    FILTER_CHANGED_TO_ADULT_ADS("protectionReduced", "filterAdultAds"),
    FILTER_CHANGED_TO_ADULT_ADS_DRUGS("protectionReduced", "filterAdultAdsDrugs"),
    FILTER_CHANGED_TO_ADULT_MIXED("protectionReduced", "filterAdultMixed"),
    FILTER_CHANGED_TO_ADULT_BACKUP("protectionReduced", "filterAdultBackup"),
    FILTER_CHANGED_TO_CUSTOM("protectionReduced", "filterCustom"),

    TAB_BLOCKING_TURNED_OFF("protectionReduced", "tabBlockingOff"),
    TAB_BLOCKING_HOURS_REDUCED("protectionReduced", "tabBlockingHours"),
    CHROME_INCOGNITO_ALLOWED("protectionReduced", "chromeIncognitoAllowed"),

    APP_UNBLOCKED("protectionReduced", "appUnblocked"),
    BROWSERS_UNBLOCKED("protectionReduced", "browsersUnblocked"),
    APP_BLOCKING_LEFT_OFF("protectionReduced", "appBlockingOff"),
    BLOCK_HOURS_REDUCED("protectionReduced", "blockHours"),

    STRICT_REMOVED("protectionReduced", "strict"),
    UNINSTALL_PROTECTION_TURNED_OFF("protectionReduced", "uninstallProtection"),
    ACTIVITY_HISTORY_SCHEDULED("protectionReduced", "activityHistoryScheduled"),
    ACTIVITY_HISTORY_TURNED_OFF("protectionReduced", "activityHistoryOff"),
    ALERTS_TURNED_OFF("protectionReduced", "alerts"),

    CHANGED_TO_PASSWORD("unlockMethodChanged", "password"),
    CHANGED_TO_DELAY("unlockMethodChanged", "delay"),
    CHANGED_TO_PARTNER("unlockMethodChanged", "partner"),
    PASSWORD_REMOVED("unlockMethodChanged", "passwordRemoved"),

    UNLOCK_CODE_CREATED("unlockCodeCreated", "delay");

    companion object {
        fun stopped(kind: ProtectionProblem.Kind): PartnerEvent = when (kind) {
            ProtectionProblem.Kind.NOTIFICATION_ACCESS -> NOTIFICATION_ACCESS_LOST
            ProtectionProblem.Kind.BROWSER_SILENCED -> BROWSER_SILENCED
            ProtectionProblem.Kind.WEB_FILTER_STOPPED -> WEB_FILTER_STOPPED
            ProtectionProblem.Kind.APP_BLOCKING_STOPPED -> APP_BLOCKING_STOPPED
            ProtectionProblem.Kind.STRICT_INCOMPLETE -> STRICT_INCOMPLETE
            ProtectionProblem.Kind.UNINSTALL_PROTECTION_STOPPED -> UNINSTALL_PROTECTION_STOPPED
        }

        fun mediaShown(media: MediaBlock): PartnerEvent = when (media) {
            MediaBlock.REDDIT -> REDDIT_MEDIA_SHOWN
            MediaBlock.X -> X_MEDIA_SHOWN
        }

        fun filterChangedTo(provider: DnsProvider): PartnerEvent = when (provider) {
            DnsProvider.CLEANBROWSING_ADULT -> FILTER_CHANGED_TO_ADULT
            DnsProvider.ADGUARD_FAMILY -> FILTER_CHANGED_TO_ADULT_ADS
            DnsProvider.CONTROLD_FAMILY -> FILTER_CHANGED_TO_ADULT_ADS_DRUGS
            DnsProvider.CLEANBROWSING_FAMILY -> FILTER_CHANGED_TO_ADULT_MIXED
            DnsProvider.CLOUDFLARE_FAMILY -> FILTER_CHANGED_TO_ADULT_BACKUP
            DnsProvider.CUSTOM -> FILTER_CHANGED_TO_CUSTOM
        }

        /** Null for [ActivityLoggingMode.ALWAYS], which records the most. */
        fun activityHistoryReducedTo(mode: ActivityLoggingMode): PartnerEvent? = when (mode) {
            ActivityLoggingMode.ALWAYS -> null
            ActivityLoggingMode.SCHEDULED -> ACTIVITY_HISTORY_SCHEDULED
            ActivityLoggingMode.OFF -> ACTIVITY_HISTORY_TURNED_OFF
        }

        fun changedTo(method: ChangeMethod): PartnerEvent = when (method) {
            ChangeMethod.PASSWORD -> CHANGED_TO_PASSWORD
            ChangeMethod.DELAY -> CHANGED_TO_DELAY
            ChangeMethod.PARTNER -> CHANGED_TO_PARTNER
        }
    }
}

/** An event waiting to be sent. The API uses [id] to ignore one it has already emailed. */
data class QueuedEvent(val id: String, val category: String, val detail: String, val at: Long)

/** The events waiting to be sent, oldest first, as saved in preferences. */
object EventQueue {
    const val MAX = 50

    fun add(queue: List<QueuedEvent>, event: QueuedEvent): List<QueuedEvent> = (queue + event).takeLast(MAX)

    fun toJson(queue: List<QueuedEvent>): JSONArray = JSONArray().apply {
        queue.forEach { put(JSONObject().put("id", it.id).put("category", it.category).put("detail", it.detail).put("at", it.at)) }
    }

    fun parse(json: String): List<QueuedEvent> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).map { array.getJSONObject(it) }
            .map { QueuedEvent(it.getString("id"), it.getString("category"), it.getString("detail"), it.getLong("at")) }
    }.getOrDefault(emptyList())
}
