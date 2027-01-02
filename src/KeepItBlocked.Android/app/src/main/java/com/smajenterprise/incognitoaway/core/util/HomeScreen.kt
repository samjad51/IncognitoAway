package com.smajenterprise.incognitoaway.core.util

import android.app.Activity
import android.content.Intent

/** Goes to the phone's home screen and closes every screen of this app in the same task. */
fun Activity.leaveToHomeScreen() {
    startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    finishAffinity()
}
