package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.network.UnlockKey

/** A code from support that lets one phone's app password be replaced. The API's PasswordResetCodes.cs creates them. */
object PasswordResetToken {
    enum class Result {
        VALID,
        EXPIRED,
        /** Not a reset code, changed, or not signed by the API. */
        INVALID,
        /** For another phone, or for this one before its password was last set. */
        WRONG_PHONE,
        /** The phone's clock is set by hand, so it can't be relied on. */
        CLOCK_NOT_AUTOMATIC
    }

    fun check(token: String, phoneId: String, now: Long, keys: List<UnlockKey>, issuer: String = BuildConfig.API_BASE_URL): Result {
        val claims = SignedToken.claims(token, AUDIENCE, keys, issuer) ?: return Result.INVALID
        return when {
            phoneId.isEmpty() || claims.optString(PHONE_CLAIM) != phoneId -> Result.WRONG_PHONE
            SignedToken.isExpired(claims, now) -> Result.EXPIRED
            else -> Result.VALID
        }
    }

    private const val AUDIENCE = "keep-it-blocked-password-reset"
    private const val PHONE_CLAIM = "phone"
}
