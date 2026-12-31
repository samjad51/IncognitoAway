package com.smajenterprise.incognitoaway.feature.appblocking.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.HeroButton
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusHero
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.openAccessibilitySettings
import com.smajenterprise.incognitoaway.core.ui.components.openAppInfo
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.appblocking.domain.BlockableApp
import com.smajenterprise.incognitoaway.feature.appblocking.service.AppBlockService
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.protection.ui.StrictFeature
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Choose apps to block. Strict suspends them, so they can't be opened at all. Basic covers them with a
 * block screen using an accessibility service, which can be switched off in Android's settings.
 */
class BlockedAppsActivity : ScreenActivity() {

    private companion object {
        const val MAX_MESSAGE_LENGTH = 120
    }

    /** One row: a popular app (possibly several package names) or one installed app. */
    private data class AppEntry(
        val key: String,
        val title: String,
        val packages: List<String>,
        val installed: Boolean,
        val icon: ImageBitmap?
    )

    private lateinit var prefConfig: AppPreferences
    private lateinit var dom: DeviceOwnerManager
    private val gate = ChangeGate()

    private var isDeviceOwner by mutableStateOf(true)
    /** Basic only. */
    private var status by mutableStateOf(AppBlockingStatus.OFF)
    private var showAccessDialog by mutableStateOf(false)
    /** The user has been to accessibility settings from here, so if it's still off they may be stuck. */
    private var triedSettings by mutableStateOf(false)
    private var hasNotificationAccess by mutableStateOf(true)
    private var blocked by mutableStateOf(emptySet<String>())
    private var popular by mutableStateOf(emptyList<AppEntry>())
    private var others by mutableStateOf<List<AppEntry>?>(null) // null while loading
    private var blockMessage by mutableStateOf("")
    private var editingMessage by mutableStateOf(false)
    private var toUnblock by mutableStateOf<AppEntry?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        dom = DeviceOwnerManager(applicationContext)
        refresh()

        setContent {
            IncognitoAwayTheme {
                AppScaffold(
                    activity = this,
                    title = "Apps",
                    destination = TopLevelDestination.APPS,
                    snackbarHostState = snackbarHostState
                ) {
                    BlockedAppsScreen()
                }
                toUnblock?.let { entry -> UnblockSheet(entry) }
                gate.Dialog()
                if (editingMessage) BlockMessageSheet()
                if (showAccessDialog) {
                    AccessibilityAccessSheet(
                        onAgree = { showAccessDialog = false; triedSettings = true; openAccessibilitySettings(this) },
                        onDismiss = { showAccessDialog = false }
                    )
                }
            }
        }
        lifecycleScope.launch { AppBlockService.connected.drop(1).collect { refresh() } }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        loadApps()
    }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        isDeviceOwner = dom.isDeviceOwner()
        hasNotificationAccess = prefConfig.checkAppHasNotificationAccess(applicationContext)
        blocked = prefConfig.blockedApps
        blockMessage = prefConfig.blockedAppMessage
        status = AppBlocking.status(applicationContext, prefConfig)
    }

    /** The launchable apps the list was last built from. */
    @Volatile private var loadedApps: Set<String>? = null

    /** Builds the list the first time, then only again if apps have been installed or removed. */
    private fun loadApps() {
        Thread {
            val pm = packageManager
            fun icon(pkg: String): ImageBitmap? =
                runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()

            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val launchable = pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
                .map { it.activityInfo.packageName }
                .toSet()
            val installedNow = launchable + BlockableApp.ALL_PACKAGES.filter { dom.isInstalled(it) }
            if (installedNow == loadedApps) return@Thread
            loadedApps = installedNow

            val popularEntries = BlockableApp.entries.map { app ->
                val installed = app.packages.filter { dom.isInstalled(it) }
                AppEntry(app.name, app.title, app.packages, installed.isNotEmpty(), installed.firstOrNull()?.let(::icon))
            }

            val excluded = BlockableApp.ALL_PACKAGES + setOf(packageName, "com.android.settings")
            val installedOthers = launchable.filter { it !in excluded }.map { pkg ->
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                AppEntry(pkg, label, listOf(pkg), true, icon(pkg))
            }
            // Blocked apps that have since been uninstalled stay on the list so they're blocked if reinstalled.
            val uninstalledBlocked = (prefConfig.blockedApps - excluded - launchable)
                .map { AppEntry(it, it, listOf(it), false, null) }

            val sorted = (installedOthers + uninstalledBlocked).sortedBy { it.title.lowercase() }
            runOnUiThread {
                popular = popularEntries
                others = sorted
            }
        }.start()
    }

    private val blockingActive get() = isDeviceOwner || status == AppBlockingStatus.ON

    private fun isBlocked(entry: AppEntry) = entry.packages.any { it in blocked }

    private fun onToggle(entry: AppEntry, block: Boolean) {
        if (block) {
            val first = blocked.isEmpty()
            val failed = dom.setAppsBlocked(entry.packages, true)
            refresh()
            // The switch turns on either way, so make sure people know that it does nothing without access.
            if (first && failed.isEmpty() && !blockingActive) {
                showAccessDialog = true
                return
            }
            showMessage(
                when {
                    failed.isNotEmpty() -> "${entry.title} can't be blocked, because the phone needs it"
                    !blockingActive -> "${entry.title} added. Turn on app blocking to block it."
                    entry.installed -> "${entry.title} is blocked"
                    else -> "${entry.title} will be blocked if it's installed"
                }
            )
        } else {
            toUnblock = entry
        }
    }

    private fun unblock(entry: AppEntry) {
        dom.setAppsBlocked(entry.packages, false)
        refresh()
        showMessage("${entry.title} unblocked")
    }

    /** Accepts that app blocking has stopped, so it's no longer reported as a problem. Keeps the list of apps. */
    private fun leaveOff() {
        prefConfig.appBlockingWasOn = false
        refresh()
        showMessage("App blocking is off. Your list of apps is kept.")
    }

    // ---- UI ----

    @Composable
    private fun BlockedAppsScreen() {
        var query by rememberSaveable { mutableStateOf("") }
        val all = others
        val filtered = remember(all, query) {
            all?.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = Spacing.screen
        ) {
            if (isDeviceOwner) {
                item {
                    Text(
                        "Blocked apps stay installed but can't be opened. They stay blocked if they're updated or reinstalled.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item { Gap { BasicHero() } }
                item {
                    SettingsGroup {
                        SettingsRow(
                            icon = Icons.Default.ChatBubbleOutline,
                            title = "Block screen message",
                            summary = if (blockMessage.isBlank()) "Write your own, such as \"Go for a walk instead\"" else "\"$blockMessage\"",
                            onClick = { editingMessage = true }
                        )
                    }
                }
                if (triedSettings && status != AppBlockingStatus.ON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        Gap {
                            InfoBanner(
                                icon = Icons.Default.Info,
                                title = "Can't switch it on?",
                                message = "If Android says \"Restricted setting\", open App info, tap the menu in the top corner and choose Allow restricted settings. Then try again.",
                                actionLabel = "Open App info",
                                onAction = { openAppInfo(this@BlockedAppsActivity) }
                            )
                        }
                    }
                }
            }
            if (isDeviceOwner && !hasNotificationAccess) {
                item {
                    Gap {
                        InfoBanner(
                            icon = Icons.Default.NotificationsActive,
                            title = "Block new apps straight away",
                            message = "Allow notification access to block a listed app the moment it's installed. Otherwise it's blocked the next time you open this app.",
                            tone = Tone.WARNING,
                            actionLabel = "Allow access",
                            onAction = { openNotificationAccessSettings(this@BlockedAppsActivity) }
                        )
                    }
                }
            }

            item { SectionHeader("Popular apps", Modifier.padding(bottom = Spacing.md)) }
            item {
                SettingsGroup {
                    popular.forEachIndexed { i, entry ->
                        if (i > 0) GroupDivider(inset = 72.dp)
                        AppRow(entry)
                    }
                }
            }

            item { SectionHeader("Apps on this phone", Modifier.padding(bottom = Spacing.md)) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear search") }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs, bottom = Spacing.md)
                )
            }
            when {
                filtered == null -> item {
                    Box(Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                filtered.isEmpty() -> item {
                    Text("No apps match \"$query\"", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(Spacing.lg))
                }
                // One card, built from separate items so long lists still scroll smoothly.
                else -> itemsIndexed(filtered, key = { _, entry -> entry.key }) { i, entry ->
                    val none = CornerSize(0.dp)
                    val base = MaterialTheme.shapes.large
                    val shape = when {
                        filtered.size == 1 -> base
                        i == 0 -> base.copy(bottomStart = none, bottomEnd = none)
                        i == filtered.lastIndex -> base.copy(topStart = none, topEnd = none)
                        else -> RectangleShape
                    }
                    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column {
                            if (i > 0) GroupDivider(inset = 72.dp)
                            AppRow(entry)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Gap(content: @Composable () -> Unit) {
        Box(Modifier.padding(bottom = Spacing.md)) { content() }
    }

    @Composable
    private fun AppRow(entry: AppEntry) {
        val checked = isBlocked(entry)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) { onToggle(entry, !checked) }
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            if (entry.icon != null) {
                Image(bitmap = entry.icon, contentDescription = null, modifier = Modifier.size(40.dp))
            } else {
                IconBadge(Icons.Default.Apps)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        checked && !blockingActive -> "Not blocked yet. App blocking is off."
                        checked && entry.installed -> "Blocked"
                        checked -> "Not installed. Blocked if installed."
                        entry.installed -> "Allowed"
                        else -> "Not installed"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) (if (blockingActive) Tone.GOOD else Tone.WARNING).colors().accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }

    /** Basic: whether blocking is working, and how it differs from Strict. */
    @Composable
    private fun BasicHero() {
        val canUpgrade = DeviceOwnerManager.isStrictSupported()
        val count = "${blocked.size} app${if (blocked.size == 1) "" else "s"}"
        val turnOn: @Composable () -> Unit = { HeroButton("Turn on") { showAccessDialog = true } }
        when (status) {
            AppBlockingStatus.ON -> StatusHero(
                icon = Icons.Default.CheckCircle,
                eyebrow = if (canUpgrade) "App blocking · Basic" else "App blocking",
                title = "Blocking",
                description = "Blocked apps are covered by a block screen. Anyone using this phone could still turn this off in Android's settings." +
                        if (canUpgrade) " Strict locks it on." else "",
                tone = Tone.GOOD,
                action = if (canUpgrade) {
                    { HeroButton("Upgrade to Strict") { StrictFeature.openProtectionLevel(this@BlockedAppsActivity) } }
                } else null
            )
            AppBlockingStatus.STOPPED -> StatusHero(
                icon = Icons.Default.Warning,
                eyebrow = "App blocking",
                title = "Stopped",
                description = "Your blocked apps can be opened. Turn accessibility access back on to block them again.",
                tone = Tone.CRITICAL
            ) {
                HeroButton("Turn back on") { showAccessDialog = true }
                HeroButton("Leave off", secondary = true) {
                    gate.weaken("Leave app blocking off?", "Your blocked apps can be opened. Your list of apps is kept.", "Leave off", PartnerEvent.APP_BLOCKING_REDUCED, ::leaveOff)
                }
            }
            AppBlockingStatus.OFF -> StatusHero(
                icon = if (blocked.isEmpty()) Icons.Default.PowerSettingsNew else Icons.Default.Warning,
                eyebrow = "App blocking",
                title = if (blocked.isEmpty()) "Off" else "Not blocking",
                description = if (blocked.isEmpty()) "Optional. Stop apps like TikTok, Reddit and Instagram from being used. Needs accessibility access."
                else "You've chosen $count to block. Turn on app blocking to start.",
                tone = if (blocked.isEmpty()) Tone.NEUTRAL else Tone.WARNING
            ) { turnOn() }
        }
    }

    @Composable
    private fun BlockMessageSheet() {
        var text by rememberSaveable { mutableStateOf(blockMessage) }
        AppSheet(
            title = "Block screen message",
            confirmLabel = "Save",
            onConfirm = {
                prefConfig.blockedAppMessage = text.trim()
                editingMessage = false
                refresh()
                showMessage("Message saved")
            },
            onDismiss = { editingMessage = false }
        ) {
            Text("Shown when someone opens a blocked app. Leave it empty to use the standard message.", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(MAX_MESSAGE_LENGTH) },
                label = { Text("Message") },
                placeholder = { Text("Go for a walk instead") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    private fun UnblockSheet(entry: AppEntry) {
        ApproveChangeSheet(
            title = "Unblock ${entry.title}?",
            message = "${entry.title} can be opened again.",
            confirmLabel = "Unblock",
            event = PartnerEvent.APP_BLOCKING_REDUCED,
            destructive = true,
            onApproved = { toUnblock = null; unblock(entry) },
            onDismiss = { toUnblock = null }
        )
    }
}
