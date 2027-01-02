package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.core.util.Base64Url
import java.security.MessageDigest

/**
 * A signed token (JWT, HS256) that only starts working [DELAY_MS] after it's created, and stops working
 * [VALID_MS] after that. Without an end, one old token would get around the delay for good.
 */
object DelayToken {
    const val DELAY_MS = 3 * 24 * 60 * 60 * 1000L
    const val VALID_MS = 24 * 60 * 60 * 1000L

    /** The phone's clocks. [elapsed] counts from the last restart and, unlike [wall], can't be changed by the user. */
    data class Clock(val wall: Long, val elapsed: Long, val bootCount: Int)

    sealed interface Result {
        data object Valid : Result
        data class NotYet(val readyAt: Long) : Result
        data object Expired : Result
        /** Not a token, changed, or made on another phone. */
        data object Invalid : Result
        /** The phone's clock is set by hand, so it can't be relied on. */
        data object ClockNotAutomatic : Result
    }

    fun create(deviceId: String, clock: Clock, sign: (ByteArray) -> ByteArray): String {
        val now = clock.wall / 1000
        val nbf = now + DELAY_MS / 1000
        val header = """{"alg":"HS256","typ":"JWT"}"""
        val claims = """{"sub":"$deviceId","iat":$now,"nbf":$nbf,"exp":${nbf + VALID_MS / 1000},"elapsed":${clock.elapsed},"boot":${clock.bootCount}}"""
        val body = Base64Url.encode(header.toByteArray()) + "." + Base64Url.encode(claims.toByteArray())
        return body + "." + Base64Url.encode(sign(body.toByteArray()))
    }

    fun check(token: String, deviceId: String, clock: Clock, sign: (ByteArray) -> ByteArray): Result {
        val parts = token.filterNot { it.isWhitespace() }.split(".") // messaging apps can wrap long lines
        if (parts.size != 3) return Result.Invalid
        val signature = Base64Url.decodeOrNull(parts[2]) ?: return Result.Invalid
        if (!MessageDigest.isEqual(signature, sign("${parts[0]}.${parts[1]}".toByteArray()))) return Result.Invalid

        // The signature matches, so this is exactly what create() wrote.
        val claims = Base64Url.decodeOrNull(parts[1])?.decodeToString() ?: return Result.Invalid
        fun number(name: String) = Regex("\"$name\":(-?\\d+)").find(claims)?.groupValues?.get(1)?.toLongOrNull()
        if (Regex("\"sub\":\"([^\"]*)\"").find(claims)?.groupValues?.get(1) != deviceId) return Result.Invalid
        val nbf = (number("nbf") ?: return Result.Invalid) * 1000
        val exp = (number("exp") ?: return Result.Invalid) * 1000
        val elapsedAtCreation = number("elapsed") ?: return Result.Invalid
        val bootAtCreation = number("boot") ?: return Result.Invalid

        if (clock.wall < nbf) return Result.NotYet(nbf)
        // Not restarted since: check that 3 days have really passed, in case the date was moved forward.
        if (clock.bootCount >= 0 && bootAtCreation == clock.bootCount.toLong()) {
            // The wall clock can be corrected by a few seconds over 3 days.
            val remaining = DELAY_MS - CLOCK_DRIFT_MS - (clock.elapsed - elapsedAtCreation)
            if (remaining > 0) return Result.NotYet(clock.wall + remaining)
        }
        return if (clock.wall >= exp) Result.Expired else Result.Valid
    }

    private const val CLOCK_DRIFT_MS = 5 * 60 * 1000L
}
