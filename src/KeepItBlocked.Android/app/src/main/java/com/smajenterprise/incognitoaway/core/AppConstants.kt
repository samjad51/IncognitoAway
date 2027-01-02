package com.smajenterprise.incognitoaway.core

import com.smajenterprise.incognitoaway.BuildConfig

object AppConstants {
    const val APP_NAME = "Keep It Blocked"
    const val APP_VERSION = BuildConfig.VERSION_NAME
    const val APP_VERSION_TEXT = "Version $APP_VERSION"
    const val DEV_EMAIL = "smajenterprise@gmail.com"
    const val DEV_WEBSITE = "http://www.smajenterprise.com"
    const val APP_PLAYSTORE_URL = "https://play.google.com/store/apps/details?id=com.smajenterprise.incognitoaway"
    const val WEBSITE = "https://keepitblocked.com"
    /** Sends an unlock code to the accountability partner. */
    const val REQUEST_UNLOCK_CODE_WEBSITE = "$WEBSITE/request-unlock-code"
    /** Play flavour only: explains Strict mode, which that build doesn't have. */
    const val STRICT_MODE_WEBSITE = "$WEBSITE/strict-mode?ei=com.smajenterprise.incognitoaway"
    /** Explains how to get a password reset code. Add the phone's ID as `phone`. */
    const val FORGOT_PASSWORD_WEBSITE = "$WEBSITE/forgot-app-password"

    const val SECRET_CODE_TO_LAUNCH_APP = "*#*#20017#*#*"
    const val URL_TO_LAUNCH_APP = "www.smajenterprise.com/apps/incognitoaway/launch"
}
