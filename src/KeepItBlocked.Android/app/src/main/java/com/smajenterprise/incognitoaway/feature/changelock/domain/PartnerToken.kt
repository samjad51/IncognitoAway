package com.smajenterprise.incognitoaway.feature.changelock.domain

import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.network.UnlockKey
import java.util.Locale

/**
 * An unlock code from the API (a JWT signed with ES256 or RS256), sent to the user's accountability partner. Unlike a [DelayToken]
 * it works straight away, because the partner decides whether to share it. The API's UnlockCodesService.cs creates them.
 */
object PartnerToken {
    sealed interface Result {
        data object Valid : Result
        data object Expired : Result
        /** Not a token, changed, or not signed by the API. */
        data object Invalid : Result
        /** A real code, but for a different accountability partner. */
        data object WrongPartner : Result
        data object NoPartner : Result
        /** The phone's clock is set by hand, so it can't be relied on. */
        data object ClockNotAutomatic : Result
    }

    /** Whether [token] says it's this kind of code. Doesn't check that it's real. */
    fun matches(token: String): Boolean = SignedToken.matches(token)

    /** [issuer] is the address of the API that the app uses. It must match tokenSigningOptions:issuer in the API's settings. */
    fun check(token: String, partnerEmail: String, now: Long, keys: List<UnlockKey>, issuer: String = BuildConfig.API_BASE_URL): Result {
        val claims = SignedToken.claims(token, AUDIENCE, keys, issuer) ?: return Result.Invalid
        if (partnerEmail.isEmpty()) return Result.NoPartner
        if (normaliseEmail(claims.optString(PARTNER_CLAIM)) != normaliseEmail(partnerEmail)) return Result.WrongPartner
        return if (SignedToken.isExpired(claims, now)) Result.Expired else Result.Valid
    }

    /** The address in the form that's compared, or null if it isn't one. Must match NormaliseEmail in the API. */
    fun normaliseEmail(input: String): String? =
        input.trim().lowercase(Locale.ROOT).takeIf { it.length <= 254 && EMAIL.matches(it) }

    private const val AUDIENCE = "incognito-away-unlock"
    private const val PARTNER_CLAIM = "accountability-partner"
    private val EMAIL = Regex("""[^\s@"\\<>,;]+@[^\s@"\\<>,;]+\.[^\s@"\\<>,;]+""")
}
