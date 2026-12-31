package com.smajenterprise.incognitoaway.feature.protection.ui

import android.app.Activity
import android.content.Intent
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.feature.help.domain.Faq
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager

/** The parts of Strict that shared screens link to. The play flavour has an empty version. */
object StrictFeature {
    fun openProtectionLevel(activity: Activity) =
        activity.startActivity(Intent(activity, ProtectionLevelActivity::class.java))

    fun faqs(activity: Activity): List<Faq> = listOf(
        Faq(activity.getString(R.string.strict_mode_question), activity.getString(R.string.strict_mode_answer)),
        Faq(activity.getString(R.string.strict_setup_question), activity.getString(R.string.strict_setup_answer, DeviceOwnerManager.SETUP_COMMAND)),
        Faq(activity.getString(R.string.strict_undo_question), activity.getString(R.string.strict_undo_answer))
    )
}
