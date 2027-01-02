package com.smajenterprise.incognitoaway.feature.protection.ui

import android.app.Activity
import android.content.Intent
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.feature.help.domain.Faq
import com.smajenterprise.incognitoaway.feature.help.domain.FaqLink

/** The parts of Strict that shared screens link to. The play flavour has an empty version. */
object StrictFeature {
    /** Step-by-step computer setup. The commands live there, not in the app, so they can be explained with pictures. */
    const val SETUP_GUIDE_WEBSITE = "${AppConstants.WEBSITE}/strict-setup"

    private val protectionLevel = FaqLink("Open Protection level", ::openProtectionLevel)

    fun openProtectionLevel(activity: Activity) =
        activity.startActivity(Intent(activity, ProtectionLevelActivity::class.java))

    fun faqs(activity: Activity): List<Faq> = listOf(
        Faq(activity.getString(R.string.strict_mode_question), activity.getString(R.string.strict_mode_answer), listOf(protectionLevel)),
        Faq(activity.getString(R.string.strict_setup_question), activity.getString(R.string.strict_setup_answer), listOf(
            FaqLink("Open setup guide") { Links.open(it, SETUP_GUIDE_WEBSITE) }, protectionLevel
        )),
        Faq(activity.getString(R.string.strict_undo_question), activity.getString(R.string.strict_undo_answer), listOf(protectionLevel))
    )
}
