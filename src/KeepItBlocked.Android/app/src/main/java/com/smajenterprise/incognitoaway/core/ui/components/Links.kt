package com.smajenterprise.incognitoaway.core.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.core.AppConstants

/** Outbound links shared by Settings, Help and About. Each returns false if no app can handle it. */
object Links {
    fun open(activity: Activity, url: String): Boolean = launch(activity, Intent(Intent.ACTION_VIEW, url.toUri()))

    fun emailDeveloper(activity: Activity, subject: String = AppConstants.APP_NAME, body: String? = null): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(AppConstants.DEV_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            if (body != null) putExtra(Intent.EXTRA_TEXT, body)
        }
        return launch(activity, intent)
    }

    fun rateApp(activity: Activity): Boolean {
        val market = Intent(Intent.ACTION_VIEW, "market://details?id=${activity.packageName}".toUri())
        return launch(activity, market) || open(activity, AppConstants.APP_PLAYSTORE_URL)
    }

    fun shareApp(activity: Activity): Boolean {
        // The direct build isn't on Google Play, and the version there doesn't have Strict.
        val link = if (BuildConfig.STRICT_MODE) AppConstants.WEBSITE else AppConstants.APP_PLAYSTORE_URL
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "${AppConstants.APP_NAME} blocks incognito tabs and adult websites on Android: $link"
            )
        }
        return launch(activity, Intent.createChooser(intent, "Share ${AppConstants.APP_NAME}"))
    }

    private fun launch(activity: Activity, intent: Intent): Boolean = try {
        activity.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
