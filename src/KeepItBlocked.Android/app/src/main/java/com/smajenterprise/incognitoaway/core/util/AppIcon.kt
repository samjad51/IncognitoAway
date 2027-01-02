package com.smajenterprise.incognitoaway.core.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.smajenterprise.incognitoaway.core.logging.AppLog

/** The app's icon in the phone's app list, which can be hidden. Android remembers which it is. */
object AppIcon {
    private const val TAG = "AppIcon"
    /** The activity-alias in AndroidManifest.xml. Android stores whether it's disabled against this name. */
    private const val LAUNCHER_COMPONENT = "com.smajenterprise.incognitoaway.LauncherActivity"

    fun isHidden(context: Context): Boolean =
        context.packageManager.getComponentEnabledSetting(launcher(context)) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    /** Returns false if it couldn't be changed. */
    fun setHidden(context: Context, hidden: Boolean): Boolean = runCatching {
        val state = if (hidden) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        context.packageManager.setComponentEnabledSetting(launcher(context), state, PackageManager.DONT_KILL_APP)
    }.onFailure { AppLog.w(TAG, "Couldn't change the app icon: ${it.message}") }.isSuccess

    private fun launcher(context: Context) = ComponentName(context.packageName, LAUNCHER_COMPONENT)
}
