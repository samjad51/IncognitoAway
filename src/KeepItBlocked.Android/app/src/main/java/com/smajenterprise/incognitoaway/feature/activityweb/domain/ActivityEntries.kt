package com.smajenterprise.incognitoaway.feature.activityweb.domain

import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import org.json.JSONObject
import java.io.IOException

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
                .put("type", log.type)
                .put("title", log.title.orEmpty().take(fieldLength))
                .put("body", log.body.orEmpty().take(fieldLength))
                .put("extras", log.extras.orEmpty().take(fieldLength))
                .put("at", log.timestamp?.time ?: 0)
                .toString().toByteArray()
            if (json.size <= MAX_BYTES) return json
            fieldLength /= 2
        }
    }

    /** The device ID in a device token, which is a JWT. */
    fun deviceId(token: String): String =
        runCatching { JSONObject(String(ActivityCrypto.decode(token.split('.')[1]))).getString("sub") }
            .getOrElse { throw IOException("Unexpected token", it) }
}
