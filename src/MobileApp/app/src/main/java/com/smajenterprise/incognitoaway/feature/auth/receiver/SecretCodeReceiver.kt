package com.smajenterprise.incognitoaway.feature.auth.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smajenterprise.incognitoaway.core.logging.AppLog
import com.smajenterprise.incognitoaway.feature.auth.ui.LoginActivity

/**
 * Created by samja on 24-May-17.
 * This class will be invoked upon a secret code value (the one specified in the manifest) being dialed.
 * Once this happens, onReceive() method is called, where we check if it was a SECRET CODE INTENT that got us here
 * If so, then launch the login activity
 * http://blog.udinic.com/2013/05/17/create-a-secret-doorway-to-your-app
 * *#*#90210#*#* is the secret code to dial
 */
class SecretCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        //If the intent is a secret code one
        if ("android.provider.Telephony.SECRET_CODE" == intent.getAction()) {
            AppLog.d("APP_LOG", "Launch Receiver invoked, and validated that was a secret code")
            val appIntent = Intent(context, LoginActivity::class.java)
            appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(appIntent)
            AppLog.d("APP_LOG", "Launch Receiver started the activity")
        }
    }
}
