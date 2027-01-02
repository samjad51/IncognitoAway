package com.smajenterprise.incognitoaway.feature.activityweb.domain

import com.smajenterprise.incognitoaway.core.util.Base64Url
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import java.io.IOException
import org.json.JSONObject

/** The forms in which activity and device IDs are exchanged with the website and the API. */
object ActivityEntries {
    /** Keeps the encrypted form within the API's limit of 8192 characters. */
    const val MAX_BYTES = 6_000
    private const val MAX_FIELD_LENGTH = 1_000

    /** What's encrypted for the website. Must match ActivityEntry in activity-crypto.ts there. Long text is cut short. */
    fun toJson(log: EventLog): ByteArray {
        var fieldLength = MAX_FIELD_LENGTH
        while (true) {
            val json = JSONObject()
                .put("v", 1)
                .put("type", log.type.id)
                .put("title", log.title.take(fieldLength))
                .put("body", log.body.take(fieldLength))
                .put("extras", if (log.wasBlocked) "wasBlocked" else "")
                .put("at", log.recordedAt)
                .toString().toByteArray()
            if (json.size <= MAX_BYTES) return json
            fieldLength /= 2
        }
    }

    /** The device ID in a device token, which is a JWT. */
    fun deviceId(token: String): String =
        runCatching { JSONObject(String(Base64Url.decode(token.split('.')[1]))).getString("sub") }
            .getOrElse { throw IOException("Unexpected token", it) }
}
