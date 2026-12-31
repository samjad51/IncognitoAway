package com.smajenterprise.incognitoaway.feature.partneralerts.domain

import com.smajenterprise.incognitoaway.core.model.ChangeMethod
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Something the accountability partner is emailed about. The website turns [type] and [detail] into words
 * (events.ts), so change them together. Never add site or app names: those stay on the phone.
 */
enum class PartnerEvent(val type: String, val detail: String) {
    NOTIFICATION_ACCESS_LOST("PROTECTION_STOPPED", "NOTIFICATION_ACCESS"),
    BROWSER_SILENCED("PROTECTION_STOPPED", "BROWSER_SILENCED"),
    WEB_FILTER_STOPPED("PROTECTION_STOPPED", "WEB_FILTER_STOPPED"),
    APP_BLOCKING_STOPPED("PROTECTION_STOPPED", "APP_BLOCKING_STOPPED"),
    STRICT_INCOMPLETE("PROTECTION_STOPPED", "STRICT_INCOMPLETE"),

    TAB_BLOCKING_REDUCED("PROTECTION_REDUCED", "TAB_BLOCKING"),
    WEB_FILTER_REDUCED("PROTECTION_REDUCED", "WEB_FILTER"),
    FILTER_TYPE_CHANGED("PROTECTION_REDUCED", "FILTER_TYPE"),
    APP_BLOCKING_REDUCED("PROTECTION_REDUCED", "APP_BLOCKING"),
    STRICT_REMOVED("PROTECTION_REDUCED", "STRICT"),
    ACTIVITY_HISTORY_REDUCED("PROTECTION_REDUCED", "ACTIVITY_HISTORY"),
    ALERTS_TURNED_OFF("PROTECTION_REDUCED", "ALERTS"),

    CHANGED_TO_PASSWORD("UNLOCK_METHOD_CHANGED", "PASSWORD"),
    CHANGED_TO_DELAY("UNLOCK_METHOD_CHANGED", "DELAY"),
    CHANGED_TO_PARTNER("UNLOCK_METHOD_CHANGED", "PARTNER"),
    PASSWORD_REMOVED("UNLOCK_METHOD_CHANGED", "PASSWORD_REMOVED"),

    UNLOCK_CODE_CREATED("UNLOCK_CODE_CREATED", "DELAY");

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

/** An event waiting to be sent. The website uses [id] to ignore one it has already emailed. */
data class QueuedEvent(val id: String, val type: String, val detail: String, val at: Long)

/** The events waiting to be sent, oldest first, as saved in preferences and sent to the website. */
object EventQueue {
    const val MAX = 50

    fun add(queue: List<QueuedEvent>, event: QueuedEvent): List<QueuedEvent> = (queue + event).takeLast(MAX)

    fun toJson(queue: List<QueuedEvent>): JSONArray = JSONArray().apply {
        queue.forEach { put(JSONObject().put("id", it.id).put("type", it.type).put("detail", it.detail).put("at", it.at)) }
    }

    fun parse(json: String): List<QueuedEvent> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).map { array.getJSONObject(it) }
            .map { QueuedEvent(it.getString("id"), it.getString("type"), it.getString("detail"), it.getLong("at")) }
    }.getOrDefault(emptyList())
}
