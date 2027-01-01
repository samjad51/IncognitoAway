package com.smajenterprise.incognitoaway.feature.partneralerts.domain

import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Something the accountability partner is emailed about. [category] and [detail] must match the enums in the API's
 * SyncDeviceRequest.cs, which refuses check-ins with any others. Never add site or app names: those stay on the phone.
 */
enum class PartnerEvent(val category: String, val detail: String) {
    NOTIFICATION_ACCESS_LOST("protectionStopped", "notificationAccess"),
    BROWSER_SILENCED("protectionStopped", "browserSilenced"),
    WEB_FILTER_STOPPED("protectionStopped", "webFilterStopped"),
    APP_BLOCKING_STOPPED("protectionStopped", "appBlockingStopped"),
    STRICT_INCOMPLETE("protectionStopped", "strictIncomplete"),

    TAB_BLOCKING_REDUCED("protectionReduced", "tabBlocking"),
    WEB_FILTER_REDUCED("protectionReduced", "webFilter"),
    FILTER_TYPE_CHANGED("protectionReduced", "filterType"),
    APP_BLOCKING_REDUCED("protectionReduced", "appBlocking"),
    STRICT_REMOVED("protectionReduced", "strict"),
    ACTIVITY_HISTORY_REDUCED("protectionReduced", "activityHistory"),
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
