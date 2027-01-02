package com.smajenterprise.incognitoaway.feature.protection.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockHours
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import java.util.Calendar

/**
 * Updates what Strict blocks when hours on the block list start or end. Also runs after a restart or update, which clear
 * the alarm, and when the phone's time changes.
 */
class BlockHoursReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        Thread {
            try {
                DeviceOwnerManager(context).enforceBlockList()
            } finally {
                result.finish()
            }
        }.start()
    }

    companion object {
        /** Replaces any earlier alarm with one for the next start or end, or cancels it if nothing has hours. */
        fun scheduleNext(context: Context, prefs: AppPreferences) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val alarm = PendingIntent.getBroadcast(
                context, 0, Intent(context, BlockHoursReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val next = BlockHours.nextChange(prefs.blockHours.values, BlockingSchedule.minuteNow())
            if (next == null) {
                alarms.cancel(alarm)
                return
            }
            val at = Calendar.getInstance().apply {
                val now = timeInMillis
                set(Calendar.HOUR_OF_DAY, next / 60)
                set(Calendar.MINUTE, next % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
            }
        }
    }
}
