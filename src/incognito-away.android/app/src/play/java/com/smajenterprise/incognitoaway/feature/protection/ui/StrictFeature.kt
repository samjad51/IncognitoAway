package com.smajenterprise.incognitoaway.feature.protection.ui

import android.app.Activity
import com.smajenterprise.incognitoaway.feature.help.domain.Faq

/** Google Play build: there's only one protection level, so there's nothing to open or explain. */
object StrictFeature {
    fun openProtectionLevel(activity: Activity) = Unit

    fun faqs(activity: Activity): List<Faq> = emptyList()
}
