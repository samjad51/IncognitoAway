package com.smajenterprise.incognitoaway.feature.activitylog.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.core.model.ActivityLoggingMode
import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.EmptyState
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.theme.KeepItBlockedTheme
import com.smajenterprise.incognitoaway.core.util.DeviceState
import com.smajenterprise.incognitoaway.feature.activitylog.data.ActivityLogDatabase
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activityweb.domain.ActivityWebView
import com.smajenterprise.incognitoaway.feature.activityweb.service.ActivitySyncWorker
import com.smajenterprise.incognitoaway.feature.activityweb.ui.ActivityWebSheet
import com.smajenterprise.incognitoaway.feature.activityweb.ui.TurnOnActivityWebSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.changelock.ui.PasswordPromptSheet
import com.smajenterprise.incognitoaway.feature.lock.ui.LockActivity
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.ActivityLoggingSheet
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.NotificationAccessPrompt
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.activityHistorySummary
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.changeActivityHistory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LogViewActivity : ScreenActivity() {
    private val db by lazy { ActivityLogDatabase(applicationContext) }

    private enum class Filter(val label: String, val type: EventLog.Type?) {
        ALL("All", null),
        MEDIA("Videos and music", EventLog.Type.MULTIMEDIA),
        DOWNLOADS("Downloads", EventLog.Type.DOWNLOAD),
        INCOGNITO("Incognito", EventLog.Type.INCOGNITO_TAB)
    }

    private var filter by mutableStateOf(Filter.ALL)
    private var logs by mutableStateOf<List<EventLog>>(emptyList())
    private var hasNotificationAccess by mutableStateOf(true)
    private var loggingAllowed by mutableStateOf(true)
    private var showLimitations by mutableStateOf(false)
    private var selectedLog by mutableStateOf<EventLog?>(null)
    /** Waiting for the app password. */
    private var pendingDelete by mutableStateOf<(() -> Unit)?>(null)
    private val gate = ChangeGate()
    private var loggingSummary by mutableStateOf("")
    private var choosingLogging by mutableStateOf(false)
    private var confirmClear by mutableStateOf(false)
    private val notificationAccess = NotificationAccessPrompt(this)
    private var webOn by mutableStateOf(false)
    private var partner by mutableStateOf("")
    private var webLinkSent by mutableStateOf(false)
    private var sendingWebLink by mutableStateOf(false)
    private var webLinkMessage by mutableStateOf<String?>(null)
    private var showWebSheet by mutableStateOf(false)
    private var confirmWebPassword by mutableStateOf(false)
    private var turningOnWeb by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KeepItBlockedTheme {
                AppScaffold(
                    activity = this,
                    title = "Activity",
                    snackbarHostState = snackbarHostState,
                    actions = {
                        if (logs.isNotEmpty()) {
                            IconButton(onClick = { confirmClear = true }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear ${filter.label.lowercase()} activity")
                            }
                        }
                    }
                ) {
                    ActivityScreen()
                }
                Dialogs()
            }
        }
    }

    override fun onDestroy() {
        db.close()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        hasNotificationAccess = DeviceState.hasNotificationAccess(this)
        loggingAllowed = prefs.activityLoggingMode != ActivityLoggingMode.OFF
        loggingSummary = activityHistorySummary(prefs)
        webOn = prefs.activityWebOn
        partner = prefs.accountabilityPartner
        webLinkSent = prefs.activityWebLinkSent
        showLimitations = !prefs.activityLimitsDismissed
        logs = runCatching { db.logs(filter.type) }.getOrDefault(emptyList())
    }

    private fun selectFilter(f: Filter) {
        filter = f
        refresh()
    }

    /** If the app opens without the password, anyone using the phone could otherwise delete what was recorded. */
    private fun withPassword(delete: () -> Unit) {
        if (prefs.hasAppPassword && !prefs.askPasswordOnOpen) pendingDelete = delete else delete()
    }

    private fun clearVisible() {
        val count = logs.size
        runCatching { db.delete(logs) }
            .onSuccess { syncWeb(); refresh(); showMessage(if (count == 1) "1 entry deleted" else "$count entries deleted") }
            .onFailure { showMessage("Couldn't delete activity. Please try again.") }
    }

    private fun deleteLog(log: EventLog) {
        db.delete(listOf(log))
        syncWeb()
        refresh()
        showMessage("Entry deleted")
    }

    /** Deletes from the website what was deleted here. */
    private fun syncWeb() {
        if (prefs.activityWebOn) ActivitySyncWorker.runSoon(this)
    }

    private fun turnOnWeb(password: String) {
        turningOnWeb = true
        lifecycleScope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching { ActivityWebView.turnOn(applicationContext, password) } }.exceptionOrNull()
            turningOnWeb = false
            refresh()
            when (failure) {
                null -> openWebSheet()
                is ApiClient.TooManyRequests -> showMessage("Not turned on. We've emailed $partner several times today. Try again tomorrow.")
                else -> showMessage("Not turned on. Check your connection and try again.")
            }
        }
    }

    private fun openWebSheet() {
        webLinkMessage = null
        showWebSheet = true
    }

    private fun sendWebLink() {
        sendingWebLink = true
        webLinkMessage = null
        lifecycleScope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching { ActivityWebView.resendLink(applicationContext) } }.exceptionOrNull()
            if (failure != null) ActivitySyncWorker.runSoon(applicationContext) // repairs whatever the API was missing
            sendingWebLink = false
            refresh()
            webLinkMessage = when (failure) {
                null -> "Email sent"
                is ApiClient.TooManyRequests -> "We've emailed them several times today. Try again tomorrow."
                else -> "Couldn't send it. Check your connection and try again."
            }
        }
    }

    private fun confirmTurnOffWeb() {
        showWebSheet = false
        gate.weaken(
            "Stop viewing activity on the web?",
            "The link we emailed to $partner will stop working, and the encrypted copy will be deleted. Activity on this phone is kept.",
            "Turn off",
            event = null
        ) {
            ActivityWebView.turnOff(this)
            refresh()
            showMessage("Viewing on the web is off")
        }
    }

    private fun webSummary(): String = when {
        turningOnWeb -> "Setting up…"
        !webOn -> "Off"
        !webLinkSent -> "On. The link hasn't been emailed yet."
        else -> "On. Link sent to $partner"
    }

    private fun openUrl(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            .onFailure { showMessage("No app found to open this link") }
    }

    private fun searchFor(log: EventLog) {
        val query = if (log.type == EventLog.Type.MULTIMEDIA) "${log.title} ${log.site}".trim() else log.title
        openUrl("https://www.google.com/search?q=" + Uri.encode(query))
    }

    // ---- Presentation helpers ----

    private data class LogPresentation(val icon: ImageVector, val title: String, val subtitle: String, val tone: Tone?)

    private fun present(log: EventLog): LogPresentation = when (log.type) {
        EventLog.Type.MULTIMEDIA -> LogPresentation(Icons.Default.PlayCircle, log.title.ifBlank { "Media played" }, log.site, null)
        EventLog.Type.DOWNLOAD -> LogPresentation(Icons.Default.Download, log.title.ifBlank { "File downloaded" }, "Download", null)
        EventLog.Type.INCOGNITO_TAB -> if (log.wasBlocked) {
            LogPresentation(Icons.Default.Block, "Incognito tab closed", "Closed automatically", Tone.GOOD)
        } else {
            LogPresentation(Icons.Default.PauseCircle, "Incognito tab stayed open", "Tab blocking was off or outside its hours", Tone.WARNING)
        }
    }

    private fun dayLabel(time: Long): String {
        val day = Calendar.getInstance().apply { timeInMillis = time }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        fun Calendar.sameDay(o: Calendar) = get(Calendar.YEAR) == o.get(Calendar.YEAR) && get(Calendar.DAY_OF_YEAR) == o.get(Calendar.DAY_OF_YEAR)
        return when {
            day.sameDay(today) -> "Today"
            day.sameDay(yesterday) -> "Yesterday"
            day.get(Calendar.YEAR) == today.get(Calendar.YEAR) -> SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(time)
            else -> SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(time)
        }
    }

    private fun timeLabel(time: Long): String = DateFormat.getTimeFormat(this).format(time)

    // ---- UI ----

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun ActivityScreen() {
        val grouped = logs.groupBy { dayLabel(it.recordedAt) }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = Spacing.screen) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Filter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { selectFilter(f) }, label = { Text(f.label) })
                    }
                }
            }

            item { Banners() }
            item {
                SettingsGroup {
                    SettingsRow(Icons.AutoMirrored.Filled.Assignment, "Activity history", loggingSummary, onClick = { choosingLogging = true })
                    GroupDivider()
                    SettingsRow(Icons.Default.Language, "View on the web", webSummary(), enabled = !turningOnWeb, onClick = { refresh(); openWebSheet() })
                }
            }

            if (logs.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.History,
                        title = if (filter == Filter.ALL) "No activity yet" else "No ${filter.label.lowercase()} activity",
                        message = "Videos, music, downloads and incognito tabs will appear here."
                    )
                }
            }

            grouped.forEach { (day, dayLogs) ->
                item(key = "header-$day") {
                    SectionHeader(day, Modifier.padding(bottom = Spacing.md))
                }
                item(key = "group-$day") {
                    SettingsGroup {
                        dayLogs.forEachIndexed { i, log ->
                            if (i > 0) GroupDivider(inset = 72.dp)
                            LogRow(log)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Banners() {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md), modifier = Modifier.padding(bottom = Spacing.sm)) {
            when {
                !hasNotificationAccess -> InfoBanner(
                    icon = Icons.Default.NotificationsActive,
                    title = "Notification access needed",
                    message = "Activity can't be recorded until notification access is allowed.",
                    tone = Tone.CRITICAL,
                    actionLabel = "Allow access",
                    onAction = { notificationAccess.show() }
                )
                !loggingAllowed -> InfoBanner(
                    icon = Icons.Default.Info,
                    title = "Activity history is off",
                    message = "New activity isn't being recorded.",
                    tone = Tone.WARNING,
                    actionLabel = "Turn on",
                    onAction = {
                        prefs.activityLoggingMode = ActivityLoggingMode.ALWAYS
                        refresh()
                        showMessage("Activity history is on")
                    }
                )
                showLimitations -> InfoBanner(
                    icon = Icons.Default.Info,
                    title = "What's recorded",
                    message = "Android doesn't let apps read browser history, so this shows videos and music played, files downloaded and incognito tabs. It can't show every page visited.",
                    onDismiss = {
                        prefs.activityLimitsDismissed = true
                        showLimitations = false
                    }
                )
            }
        }
    }

    @Composable
    private fun LogRow(log: EventLog) {
        val p = present(log)
        ListItem(
            modifier = Modifier.clickable { selectedLog = log },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            leadingContent = {
                val tone = p.tone?.colors()
                if (tone != null) IconBadge(p.icon, tint = tone.onContainer, container = tone.container)
                else IconBadge(p.icon)
            },
            headlineContent = { Text(p.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = { Text(p.subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingContent = {
                Text(timeLabel(log.recordedAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Dialogs() {
        notificationAccess.Dialog()
        if (choosingLogging) {
            ActivityLoggingSheet(
                mode = prefs.activityLoggingMode,
                onSave = { mode -> choosingLogging = false; gate.changeActivityHistory(prefs, mode, ::refresh) },
                onDismiss = { choosingLogging = false }
            )
        }
        gate.Dialog()
        if (showWebSheet) {
            if (webOn) {
                ActivityWebSheet(
                    partner, webLinkSent, sendingWebLink, webLinkMessage,
                    onSend = ::sendWebLink, onTurnOff = ::confirmTurnOffWeb, onDismiss = { showWebSheet = false }
                )
            } else {
                TurnOnActivityWebSheet(
                    partner = partner,
                    setupFor = prefs.setupFor,
                    passwordLongEnough = prefs.activityWebPasswordSuitable,
                    onTurnOn = { showWebSheet = false; confirmWebPassword = true },
                    onAddPartner = { showWebSheet = false; startActivity(LockActivity.editPartnerIntent(this)) },
                    onSetPassword = { showWebSheet = false; startActivity(LockActivity.setPasswordIntent(this)) },
                    onDismiss = { showWebSheet = false }
                )
            }
        }
        if (confirmWebPassword) {
            PasswordPromptSheet(
                title = "View activity on the web",
                message = "Enter your app password. Activity is encrypted with it.",
                confirmLabel = "Turn on",
                onCorrect = { confirmWebPassword = false; turnOnWeb(it) },
                onDismiss = { confirmWebPassword = false }
            )
        }
        pendingDelete?.let { delete ->
            PasswordPromptSheet(
                title = "Delete activity?",
                message = "Enter your app password to delete this. You can't undo it.",
                confirmLabel = "Delete",
                destructive = true,
                onCorrect = { pendingDelete = null; delete() },
                onDismiss = { pendingDelete = null }
            )
        }
        if (confirmClear) {
            val count = logs.size
            ConfirmSheet(
                title = if (filter == Filter.ALL) "Clear all activity?" else "Clear ${filter.label.lowercase()} activity?",
                message = "This permanently deletes ${if (count == 1) "1 entry" else "$count entries"}. You can't undo this.",
                confirmLabel = "Delete",
                destructive = true,
                onConfirm = { confirmClear = false; withPassword(::clearVisible) },
                onDismiss = { confirmClear = false }
            )
        }
        val log = selectedLog
        if (log != null) {
            val p = present(log)
            ModalBottomSheet(onDismissRequest = { selectedLog = null }) {
                Column(modifier = Modifier.padding(bottom = Spacing.xl)) {
                    Column(modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.sm)) {
                        Text(p.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${p.subtitle} · ${dayLabel(log.recordedAt)}, ${timeLabel(log.recordedAt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (log.type != EventLog.Type.INCOGNITO_TAB) {
                        SheetAction(Icons.Default.Search, "Search on Google") { selectedLog = null; searchFor(log) }
                    }
                    if (log.type == EventLog.Type.MULTIMEDIA) {
                        SheetAction(Icons.AutoMirrored.Filled.OpenInNew, "Open ${log.site.substringBefore('/')}") {
                            selectedLog = null
                            val url = log.body
                            openUrl(if (url.startsWith("http")) url else "https://$url")
                        }
                    }
                    SheetAction(Icons.Default.Delete, "Delete entry") { selectedLog = null; withPassword { deleteLog(log) } }
                }
            }
        }
    }

    @Composable
    private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
        ListItem(
            modifier = Modifier.clickable(onClick = onClick),
            leadingContent = { Icon(icon, contentDescription = null) },
            headlineContent = { Text(label) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}
