package com.smajenterprise.incognitoaway.core.util

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import com.smajenterprise.incognitoaway.core.AppConstants
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Created by samja on 21-May-17.
 */
object SharedFunctions {
    private const val NUMBER_OF_STORED_CURRENCIES = 0

    fun getLocaleISO3(context: Context): String {
        return context.getResources().getConfiguration().locale.getISO3Country()
    }


    val currentTime: String
        get() {
            val sdf =
                SimpleDateFormat(AppConstants.TIME_FORMAT)
            val timeNow = sdf.format(Date())
            return timeNow
        }


    fun round2dp(number: Double): Double {
        return Math.round(number * 100.0) / 100.0
    }


    fun getAppConfigFile(context: Context): File {
        return File(context.getFilesDir(), "appConfig.csv")
    }

    fun exitApp(activity: Activity) {
        val goToAndroidHome = Intent(Intent.ACTION_MAIN)
        goToAndroidHome.addCategory(Intent.CATEGORY_HOME)
        goToAndroidHome.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity.startActivity(goToAndroidHome)
        activity.finishAffinity()
    }

    fun sendUserToURL(url: String?): Intent {
        val urlToGoTo = Uri.parse(url)
        val intent = Intent(Intent.ACTION_VIEW, urlToGoTo)
        return intent
    }

    fun validateNotNullOrEmpty(s: String?): Boolean {
        val isNull = s == null
        return !isNull && s != ""
    }

    fun openEmailDialog(toEmail: String?, subject: String?): Intent {
        val intent = Intent(Intent.ACTION_SEND)
        intent.setType("text/html")
        intent.putExtra(Intent.EXTRA_EMAIL, arrayOf<String?>(toEmail))
        intent.putExtra(Intent.EXTRA_SUBJECT, subject)
        //intent.putExtra(Intent.EXTRA_TEXT, "I'm email body.");
        return intent
    }

    fun createGenericOkayAlertDialog(
        context: Context?,
        title: String?,
        msg: String?,
        positiveButton: String?
    ): AlertDialog.Builder {
        val alertDialog = AlertDialog.Builder(context)
        // Setting Dialog Title
        alertDialog.setTitle(title)
        // Setting Dialog Message
        alertDialog.setMessage(msg)

        // Setting Icon to Dialog
        // alertDialog.setIcon(R.drawable.ft_logo_mdpi);

        // Setting Positive "Yes" Button
        alertDialog.setPositiveButton(positiveButton, object : DialogInterface.OnClickListener {
            override fun onClick(dialog: DialogInterface?, which: Int) {
            }
        })


        return alertDialog
    }

    fun csvIfy(list: MutableList<Any>): String {
        var s = ""
        for (o in list) {
            s += ", " + o.toString()
        }

        s = s.replaceFirst(", ".toRegex(), "")
        return s
    }
}
