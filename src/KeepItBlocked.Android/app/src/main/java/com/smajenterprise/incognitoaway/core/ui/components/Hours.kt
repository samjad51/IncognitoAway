package com.smajenterprise.incognitoaway.core.ui.components

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.ui.theme.ThemeSetting
import java.util.Calendar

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

/** What's been picked in a sheet that offers blocking all day or only at certain times. */
class HoursChoice(limited: Boolean, schedule: BlockingSchedule) {
    constructor(hours: BlockingSchedule?) : this(hours != null, hours ?: BlockingSchedule.DEFAULT)

    var limited by mutableStateOf(limited)
    var start by mutableIntStateOf(schedule.start)
    var end by mutableIntStateOf(schedule.end)

    val isValid: Boolean get() = !limited || start != end
    val schedule: BlockingSchedule get() = BlockingSchedule(start, end)
    /** Null for all day. */
    val hours: BlockingSchedule? get() = if (limited) schedule else null
}

/** Explains why saved hours aren't being used while the phone's clock is set by hand. [effect] is what happens instead. */
@Composable
fun ClockSetByHandBanner(effect: String) {
    val context = LocalContext.current
    InfoBanner(
        icon = Icons.Default.Schedule,
        title = "Your blocking hours aren't being used",
        message = "This phone's time or time zone is set by hand, so $effect all day. To use your hours again, set both automatically.",
        tone = Tone.WARNING,
        actionLabel = "Open settings",
        onAction = { openDateSettings(context) }
    )
}

/** The start and end times of [choice], with notes on how they'll work. */
@Composable
fun HoursFields(choice: HoursChoice, clockIsAutomatic: Boolean) {
    TimeRow("Start blocking", choice.start) { choice.start = it }
    TimeRow("Stop blocking", choice.end) { choice.end = it }
    Text(
        when {
            !choice.isValid -> "Choose two different times"
            choice.schedule.overnight -> "Runs overnight, until ${timeLabel(LocalContext.current, choice.end)} the next day."
            else -> "Runs every day."
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (choice.isValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
    )
    if (!clockIsAutomatic) {
        Text(
            "This phone's time or time zone is set by hand, so blocking will run all day until both are set automatically.",
            style = MaterialTheme.typography.bodyMedium
        )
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
