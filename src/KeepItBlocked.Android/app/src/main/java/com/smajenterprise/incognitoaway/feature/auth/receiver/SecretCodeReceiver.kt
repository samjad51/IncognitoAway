package com.smajenterprise.incognitoaway.feature.auth.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smajenterprise.incognitoaway.feature.auth.ui.LoginActivity

/** Opens the unlock screen when AppConstants.SECRET_CODE_TO_LAUNCH_APP is dialled. It's how to get in while the app icon is hidden. */
class SecretCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SECRET_CODE") return
        context.startActivity(Intent(context, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
