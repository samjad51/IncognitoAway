package com.smajenterprise.incognitoaway.feature.tabblocking.ui

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.theme.ThemeSetting
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.SheetSwitch
import com.smajenterprise.incognitoaway.core.ui.components.SheetOption
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import java.util.Calendar
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent

/** A time in the phone's own 12 or 24-hour format. */
fun timeLabel(context: Context, minuteOfDay: Int): String {
    val time = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        set(Calendar.MINUTE, minuteOfDay % 60)
    }.time
    return DateFormat.getTimeFormat(context).format(time)
}

/** e.g. "21:00 to 07:00" */
fun BlockingSchedule.label(context: Context): String = "${timeLabel(context, start)} to ${timeLabel(context, end)}"

@Composable
fun ScheduleSheet(enabled: Boolean, schedule: BlockingSchedule, onSave: (Boolean, BlockingSchedule) -> Unit, onDismiss: () -> Unit) {
    var on by remember { mutableStateOf(enabled) }
    var start by remember { mutableIntStateOf(schedule.start) }
    var end by remember { mutableIntStateOf(schedule.end) }
    val sameTime = on && start == end

    AppSheet("Scheduled hours", "Save", { onSave(on, BlockingSchedule(start, end)) }, onDismiss, confirmEnabled = !sameTime) {
                Text(
                    "Close incognito tabs only between certain times, instead of all day.",
                    style = MaterialTheme.typography.bodyMedium
                )
                SheetSwitch("Use scheduled hours", on) { on = it }
                if (on) {
                    TimeRow("Start blocking", start) { start = it }
                    TimeRow("Stop blocking", end) { end = it }
                    Text(
                        when {
                            sameTime -> "Choose two different times"
                            end < start -> "Runs overnight, until ${timeLabel(LocalContext.current, end)} the next day."
                            else -> "Runs every day."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sameTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
    }
}

@Composable
private fun TimeRow(label: String, minuteOfDay: Int, onPicked: (Int) -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                TimePickerDialog(
                    ThemeSetting.dialogContext(context), { _, hour, minute -> onPicked(hour * 60 + minute) },
                    minuteOfDay / 60, minuteOfDay % 60, DateFormat.is24HourFormat(context)
                ).show()
            }
            .padding(vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(timeLabel(context, minuteOfDay), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun ClosedTabMessageSheet(
    enabled: Boolean, message: String, vibrate: Boolean,
    onSave: (enabled: Boolean, message: String, vibrate: Boolean) -> Unit, onDismiss: () -> Unit
) {
    var on by remember { mutableStateOf(enabled) }
    var text by remember { mutableStateOf(message) }
    var buzz by remember { mutableStateOf(vibrate) }

    AppSheet("Closed tab message", "Save", { onSave(on, text.trim(), buzz) }, onDismiss, confirmEnabled = !on || text.isNotBlank()) {
                Text("Show a short message on screen when an incognito tab is closed.", style = MaterialTheme.typography.bodyMedium)
                SheetSwitch("Show a message", on) { on = it }
                if (on) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Message") },
                        maxLines = 3,
                        isError = text.isBlank(),
                        supportingText = if (text.isBlank()) { { Text("Enter a message") } } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SheetSwitch("Vibrate too", buzz) { buzz = it }
                }
    }
}

/** What's being recorded now, for the Activity history setting. */
fun activityHistorySummary(prefs: AppPreferences): String {
    val mode = prefs.activityLoggingMode
    return if (mode == ActivityLoggingMode.SCHEDULED && prefs.activeSchedule == null) "Recording all day, because no hours are scheduled" else mode.summary
}

/** Saves a new Activity history choice. Recording less has to be approved, so it can't be used to hide something. */
fun ChangeGate.changeActivityHistory(prefs: AppPreferences, mode: ActivityLoggingMode, onChanged: () -> Unit) {
    fun save() { prefs.activityLoggingMode = mode; onChanged() }
    // The modes are listed from most to least recorded.
    if (mode <= prefs.activityLoggingMode) save()
    else weaken("Record less activity?", mode.summary, "Change", PartnerEvent.activityHistoryReducedTo(mode), ::save)
}

@Composable
fun ActivityLoggingSheet(mode: ActivityLoggingMode, onSave: (ActivityLoggingMode) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(mode) }
    AppSheet("Activity history", "Save", { onSave(selected) }, onDismiss) {
        Text(
            "Keeps a record of videos and music played, files downloaded and incognito tabs opened in supported browsers. It stays on this phone.",
            style = MaterialTheme.typography.bodyMedium
        )
        Column {
            ActivityLoggingMode.entries.forEach { SheetOption(it.title, selected = it == selected) { selected = it } }
        }
    }
}
