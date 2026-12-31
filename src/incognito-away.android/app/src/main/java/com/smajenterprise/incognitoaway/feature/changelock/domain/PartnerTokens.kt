package com.smajenterprise.incognitoaway.feature.changelock.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.network.UnlockKeys
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences

/** Checks [PartnerToken]s against the accountability partner saved on this phone. */
class PartnerTokens(private val context: Context) {
    /** Blocks while it fetches the website's keys: call off the main thread. */
    fun check(token: String): PartnerToken.Result {
        // Otherwise an old code could be kept working by moving the clock back.
        if (!DelayTokens(context).clockIsAutomatic) return PartnerToken.Result.ClockNotAutomatic
        val partner = AppPreferences(context).accountabilityPartner
        if (partner.isEmpty()) return PartnerToken.Result.NoPartner
        return PartnerToken.check(token, partner, System.currentTimeMillis(), UnlockKeys.current())
    }
}
