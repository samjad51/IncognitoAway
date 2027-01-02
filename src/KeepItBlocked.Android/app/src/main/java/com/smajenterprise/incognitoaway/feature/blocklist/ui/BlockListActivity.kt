package com.smajenterprise.incognitoaway.feature.blocklist.ui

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.SheetCheck
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusMark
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
import com.smajenterprise.incognitoaway.feature.appblocking.ui.AccessibilityAccessSheet
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockList
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockListItem
import com.smajenterprise.incognitoaway.feature.blocklist.domain.Blocks
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.TabBlockingActivity
import com.smajenterprise.incognitoaway.feature.webfilter.domain.BlockedSites
import com.smajenterprise.incognitoaway.feature.webfilter.domain.WebFilterStatus
import com.smajenterprise.incognitoaway.feature.webfilter.service.ContentFilterVpnService
import com.smajenterprise.incognitoaway.feature.webfilter.ui.ContentFilterActivity
import com.smajenterprise.incognitoaway.feature.webfilter.ui.WebFilterSwitch
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/**
 * The websites and apps the user has chosen to block. A popular service's website, app and media are one item.
 *
 * Websites need the web filter, or Chrome's policy at Strict. Strict suspends apps, so they can't be opened at all. Basic
 * covers them with a block screen using an accessibility service, which can be switched off in Android's settings.
 */
class BlockListActivity : ScreenActivity() {

    private companion object {
        const val MAX_MESSAGE_LENGTH = 120
    }

    /** An app on this phone that isn't one of the popular services. */
    private data class AppEntry(val packageName: String, val title: String, val installed: Boolean, val icon: ImageBitmap?)

    /** A change that takes something off the list, waiting for approval. */
    private class Unblock(val title: String, val message: String, val confirmLabel: String, val events: List<PartnerEvent>, val action: () -> Unit)

    private lateinit var prefConfig: AppPreferences
    private lateinit var dom: DeviceOwnerManager
    private val gate = ChangeGate()
    private val webFilter = WebFilterSwitch(this) { refresh() }

    private var strict by mutableStateOf(false)
    private var filterStatus by mutableStateOf(WebFilterStatus.OFF)
    /** Basic only. */
    private var appStatus by mutableStateOf(AppBlockingStatus.OFF)
    private var showAccessDialog by mutableStateOf(false)
    /** The user has been to accessibility settings from here, so if it's still off they may be stuck. */
    private var triedSettings by mutableStateOf(false)
    private var hasNotificationAccess by mutableStateOf(true)
    /** What isn't working about incognito blocking, or null if nothing is. */
    private var incognitoGap by mutableStateOf<String?>(null)
    private var safeSearchOn by mutableStateOf(false)
    private var sites by mutableStateOf(emptySet<String>())
    private var blockedApps by mutableStateOf(emptySet<String>())
    private var blockedMedia by mutableStateOf(emptySet<MediaBlock>())
    private var blockMessage by mutableStateOf("")

    /** The popular services with an app on this phone, and its icon. */
    private var installedServices by mutableStateOf(emptyMap<BlockableApp, ImageBitmap?>())
    private var apps by mutableStateOf<List<AppEntry>?>(null) // null while loading
    private var query by mutableStateOf("")
    private var browsingApps by mutableStateOf(false)
    private var editingMessage by mutableStateOf(false)
    private var openService by mutableStateOf<BlockableApp?>(null)
    private var pending by mutableStateOf<Unblock?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        dom = DeviceOwnerManager(applicationContext)
        refresh()

        setContent {
            IncognitoAwayTheme {
                val focus = LocalFocusManager.current
                AppScaffold(
                    activity = this,
                    title = if (browsingApps) "Apps on this phone" else "Block list",
                    destination = TopLevelDestination.BLOCK_LIST,
                    onBack = if (browsingApps || query.isNotEmpty()) ({ focus.clearFocus(); goBack() }) else null,
                    snackbarHostState = snackbarHostState
                ) {
                    BlockListScreen()
                }
                Dialogs()
            }
        }
        lifecycleScope.launch {
            merge(AppBlockService.connected, ContentFilterVpnService.running, ContentFilterVpnService.connected).collect { refresh() }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        loadApps()
    }

    private fun refresh() {
        prefConfig = AppPreferences(applicationContext)
        strict = dom.isDeviceOwner()
        filterStatus = ContentFilterVpnService.status(prefConfig)
        appStatus = AppBlocking.status(applicationContext, prefConfig)
        hasNotificationAccess = prefConfig.checkAppHasNotificationAccess(applicationContext)
        incognitoGap = IncognitoCoverage.from(applicationContext).let {
            when {
                !it.tabBlockingWorking -> if (it.chromeLocked) "Blocked in Chrome only" else "Not blocked"
                it.silencedNames != null -> "Not working in ${it.silencedNames}"
                it.unconfirmedNames != null && !it.pausedBySchedule -> "On, but not tested in ${it.unconfirmedNames}"
                else -> null
            }
        }
        safeSearchOn = strict || prefConfig.forceSafeSearch
        sites = prefConfig.customBlockedSites
        blockedApps = prefConfig.blockedApps
        blockedMedia = prefConfig.blockedMedia
        blockMessage = prefConfig.blockedAppMessage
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

            val serviceIcons = BlockableApp.entries.mapNotNull { service ->
                service.packages.firstOrNull { dom.isInstalled(it) }?.let { service to icon(it) }
            }.toMap()

            val excluded = BlockableApp.ALL_PACKAGES + setOf(packageName, "com.android.settings")
            val installedOthers = launchable.filter { it !in excluded }.map { pkg ->
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                AppEntry(pkg, label, true, icon(pkg))
            }
            // Blocked apps that have since been uninstalled stay on the list so they're blocked if reinstalled.
            val uninstalledBlocked = (prefConfig.blockedApps - excluded - launchable)
                .map { AppEntry(it, it, false, null) }

            val sorted = (installedOthers + uninstalledBlocked).sortedBy { it.title.lowercase() }
            runOnUiThread {
                installedServices = serviceIcons
                apps = sorted
            }
        }.start()
    }

    private val filterOn get() = filterStatus == WebFilterStatus.ON

    /** The kinds of blocking that are working right now. Strict can't block just a website's media. */
    private val working get() = Blocks(site = strict || filterOn, app = strict || appStatus == AppBlockingStatus.ON, media = !strict && filterOn)

    private fun blocksFor(service: BlockableApp) = BlockList.blocksFor(service, sites, blockedApps, blockedMedia)

    private fun closeSearch() {
        query = ""
        browsingApps = false
    }

    // ---- Changes ----

    private fun changeService(service: BlockableApp, to: Blocks) {
        openService = null
        val removed = blocksFor(service) - to
        if (!removed.any) return saveService(service, to)
        pending = Unblock(
            title = if (to.any) "Change what's blocked on ${service.title}?" else "Unblock ${service.title}?",
            message = listOfNotNull(
                "You'll be able to open ${service.site} again.".takeIf { removed.site },
                "The ${service.title} app can be opened again.".takeIf { removed.app },
                "Pictures and videos on ${service.title} will load again.".takeIf { removed.media && !to.site }
            ).joinToString("\n\n"),
            confirmLabel = if (to.any) "Change" else "Unblock",
            events = listOfNotNull(
                PartnerEvent.SITE_UNBLOCKED.takeIf { removed.site },
                PartnerEvent.APP_UNBLOCKED.takeIf { removed.app },
                service.media?.takeIf { removed.media }?.let(PartnerEvent::mediaShown)
            )
        ) { saveService(service, to) }
    }

    private fun saveService(service: BlockableApp, to: Blocks) {
        val before = blocksFor(service)
        service.site?.let { if (to.site != before.site) saveSites(if (to.site) sites + it else sites - it) }
        service.media?.let { if (to.media != before.media) prefConfig.blockedMedia = if (to.media) blockedMedia + it else blockedMedia - it }
        val failed = if (to.app != before.app) dom.setAppsBlocked(service.packages, to.app) else emptyList()
        refresh()
        val added = to - before
        when {
            failed.isNotEmpty() -> showMessage("The ${service.title} app can't be blocked, because the phone needs it")
            !added.any -> showMessage(if (to.any) "${service.title} updated" else "${service.title} unblocked")
            else -> startBlocking(added, service.title)
        }
    }

    private fun addSite(site: String) {
        saveSites(sites + site)
        closeSearch()
        refresh()
        startBlocking(Blocks(site = true), site)
    }

    /** Asks for whatever [added] needs before it can work. */
    private fun startBlocking(added: Blocks, name: String) {
        val missing = added - working
        when {
            missing.app -> showAccessDialog = true
            missing.any -> webFilter.turnOn()
            else -> showMessage("$name is blocked")
        }
    }

    /** The VPN reads the list live; Chrome's policy needs re-sending at Strict. */
    private fun saveSites(sites: Set<String>) {
        prefConfig.customBlockedSites = sites
        if (strict) dom.refreshChromePolicy()
    }

    private fun removeSite(site: String) {
        pending = Unblock("Unblock $site?", "You'll be able to open $site again.", "Unblock", listOf(PartnerEvent.SITE_UNBLOCKED)) {
            saveSites(sites - site)
            refresh()
            showMessage("$site unblocked")
        }
    }

    private fun removeApp(packageName: String, title: String) {
        pending = Unblock("Unblock $title?", "$title can be opened again.", "Unblock", listOf(PartnerEvent.APP_UNBLOCKED)) {
            dom.setAppsBlocked(listOf(packageName), false)
            refresh()
            showMessage("$title unblocked")
        }
    }

    private fun toggleApp(entry: AppEntry, block: Boolean) {
        if (!block) return removeApp(entry.packageName, entry.title)
        val first = blockedApps.isEmpty()
        val failed = dom.setAppsBlocked(listOf(entry.packageName), true)
        refresh()
        // The switch turns on either way, so make sure people know that it does nothing without access.
        if (first && failed.isEmpty() && !working.app) {
            showAccessDialog = true
            return
        }
        showMessage(
            when {
                failed.isNotEmpty() -> "${entry.title} can't be blocked, because the phone needs it"
                !working.app -> "${entry.title} added. Turn on app blocking to block it."
                else -> "${entry.title} is blocked"
            }
        )
    }

    /** Accepts that app blocking has stopped, so it's no longer reported as a problem. Keeps the list of apps. */
    private fun leaveAppsOff() = gate.weaken(
        "Leave app blocking off?", "Your blocked apps can be opened. Your list of apps is kept.", "Leave off", PartnerEvent.APP_BLOCKING_LEFT_OFF
    ) {
        prefConfig.appBlockingWasOn = false
        refresh()
        showMessage("App blocking is off. Your list of apps is kept.")
    }

    /** Clears the search first, then closes the list of apps. */
    private fun goBack() {
        if (query.isNotEmpty()) query = "" else browsingApps = false
    }

    // ---- UI ----

    @Composable
    private fun BlockListScreen() {
        val items = remember(sites, blockedApps, blockedMedia) { BlockList.items(sites, blockedApps, blockedMedia) }
        val listState = rememberLazyListState()
        val appsState = remember(browsingApps) { LazyListState() }
        LazyColumn(state = if (browsingApps) appsState else listState, modifier = Modifier.fillMaxSize(), contentPadding = Spacing.screen) {
            item { SearchField() }
            when {
                query.isNotBlank() -> results(query.trim())
                browsingApps -> appRows(apps)
                else -> {
                    item { Problems(items) }
                    item { Suggestions(items) }
                    item { YourList(items) }
                    item { Categories() }
                    if (!strict) item { BlockScreenSection() }
                }
            }
        }
    }

    @Composable
    private fun SearchField() {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Add a site or app") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear search") }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.md)
        )
    }

    /** What's stopping the list from working, with the fix. */
    @Composable
    private fun Problems(items: List<BlockListItem>) {
        if (strict) {
            if (!hasNotificationAccess) {
                Gap {
                    InfoBanner(
                        icon = Icons.Default.NotificationsActive,
                        title = "Block new apps straight away",
                        message = "Allow notification access to block a listed app the moment it's installed. Otherwise it's blocked the next time you open this app.",
                        tone = Tone.WARNING,
                        actionLabel = "Allow access",
                        onAction = { openNotificationAccessSettings(this@BlockListActivity) }
                    )
                }
            }
            return
        }
        if (!filterOn && items.any { it.blocks.site || it.blocks.media }) {
            Gap {
                InfoBanner(
                    icon = Icons.Default.Warning,
                    title = if (filterStatus.stopped) "Web filter has stopped" else "Web filter is off",
                    message = "Websites on your list can be opened until you turn it on.",
                    tone = if (filterStatus.stopped) Tone.CRITICAL else Tone.WARNING,
                    actionLabel = if (filterStatus.stopped) "Turn back on" else "Turn on",
                    onAction = webFilter::turnOn
                )
            }
        }
        if (!working.app && items.any { it.blocks.app }) {
            val stopped = appStatus == AppBlockingStatus.STOPPED
            Gap {
                InfoBanner(
                    icon = Icons.Default.Warning,
                    title = if (stopped) "App blocking has stopped" else "App blocking is off",
                    message = "Apps on your list can be opened until you allow accessibility access.",
                    tone = if (stopped) Tone.CRITICAL else Tone.WARNING,
                    actionLabel = if (stopped) "Turn back on" else "Turn on",
                    onAction = { showAccessDialog = true },
                    secondaryLabel = "Leave off".takeIf { stopped },
                    onSecondary = ::leaveAppsOff
                )
            }
        }
        if (triedSettings && appStatus != AppBlockingStatus.ON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Gap {
                InfoBanner(
                    icon = Icons.Default.Info,
                    title = "Can't switch it on?",
                    message = "If Android says \"Restricted setting\", open App info, tap the menu in the top corner and choose Allow restricted settings. Then try again.",
                    actionLabel = "Open App info",
                    onAction = { openAppInfo(this@BlockListActivity) }
                )
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Suggestions(items: List<BlockListItem>) {
        val listed = items.filterIsInstance<BlockListItem.Service>().map { it.service }.toSet()
        val services = BlockableApp.entries - listed
        if (services.isEmpty()) return
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            services.forEach { service ->
                AssistChip(
                    onClick = { openService = service },
                    label = { Text(service.title) },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = "Block", modifier = Modifier.size(18.dp)) }
                )
            }
        }
    }

    @Composable
    private fun YourList(items: List<BlockListItem>) {
        SectionHeader("Your list", Modifier.padding(bottom = Spacing.md))
        SettingsGroup {
            if (items.isEmpty()) {
                Text(
                    "Nothing yet. Pick something above, or search for a site or app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Spacing.lg)
                )
            }
            items.forEach { item ->
                ItemRow(item)
                GroupDivider(inset = 72.dp)
            }
            SettingsRow(icon = Icons.Default.Apps, title = "Choose from apps on this phone", onClick = { browsingApps = true })
        }
        if (strict && items.any { it.blocks.site }) {
            Footnote("Websites are blocked in Chrome only. To stop them opening in other browsers, block those browsers too.")
        }
    }

    @Composable
    private fun ItemRow(item: BlockListItem) {
        val status = BlockList.status(item.blocks, working)
        val statusTone = if ((item.blocks - working).any) Tone.WARNING else null
        when (item) {
            is BlockListItem.Service -> ServiceRow(item.service, status, statusTone)
            is BlockListItem.Site -> ListRow(item.site, status, statusTone, icon = { IconBadge(Icons.Default.Public) }) {
                RemoveButton(item.site) { removeSite(item.site) }
            }
            is BlockListItem.App -> {
                val entry = apps?.find { it.packageName == item.packageName }
                val title = entry?.title ?: item.packageName
                val text = if (entry?.installed == false) "Not installed. Blocked if installed." else status
                ListRow(title, text, statusTone, icon = { AppIcon(entry?.icon) }) { RemoveButton(title) { removeApp(item.packageName, title) } }
            }
        }
    }

    @Composable
    private fun RemoveButton(name: String, onClick: () -> Unit) {
        IconButton(onClick = onClick) { Icon(Icons.Default.Close, contentDescription = "Unblock $name") }
    }

    @Composable
    private fun ServiceRow(service: BlockableApp, status: String, tone: Tone?) {
        ListRow(service.title, status, tone, icon = { AppIcon(installedServices[service]) }, onClick = { openService = service }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    @Composable
    private fun AppIcon(icon: ImageBitmap?) {
        if (icon != null) Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(40.dp)) else IconBadge(Icons.Default.Apps)
    }

    @Composable
    private fun ListRow(
        title: String,
        summary: String,
        tone: Tone?,
        icon: @Composable () -> Unit,
        onClick: (() -> Unit)? = null,
        trailing: @Composable () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = tone?.colors()?.accent ?: MaterialTheme.colorScheme.onSurfaceVariant)
            }
            trailing()
        }
    }

    @Composable
    private fun Categories() {
        SectionHeader("Categories", Modifier.padding(bottom = Spacing.md))
        val openFilter = { startActivity(Intent(this, ContentFilterActivity::class.java)) }
        val filterTone = when {
            strict || filterOn -> Tone.GOOD
            filterStatus.stopped -> Tone.CRITICAL
            else -> Tone.NEUTRAL
        }
        SettingsGroup {
            SettingsRow(Icons.Default.Shield, "Adult sites", if (filterTone == Tone.GOOD) "In every app and browser" else "Not blocked", onClick = openFilter) {
                StatusMark(filterTone)
            }
            GroupDivider()
            SettingsRow(
                Icons.Default.VisibilityOff, "Incognito tabs", incognitoGap ?: "In supported browsers",
                onClick = { startActivity(Intent(this@BlockListActivity, TabBlockingActivity::class.java)) }
            ) { StatusMark(if (incognitoGap == null) Tone.GOOD else Tone.WARNING) }
            GroupDivider()
            SettingsRow(
                Icons.AutoMirrored.Filled.ManageSearch, "Explicit search results",
                if (safeSearchOn && filterTone != Tone.GOOD) "Needs the web filter" else if (safeSearchOn) "SafeSearch is on" else "SafeSearch is off",
                onClick = openFilter
            ) { StatusMark(if (!safeSearchOn) Tone.NEUTRAL else if (filterTone == Tone.GOOD) Tone.GOOD else Tone.WARNING) }
        }
    }

    @Composable
    private fun BlockScreenSection() {
        SectionHeader("When a blocked app is opened", Modifier.padding(bottom = Spacing.md))
        SettingsGroup {
            SettingsRow(
                icon = Icons.Default.ChatBubbleOutline,
                title = "Block screen message",
                summary = if (blockMessage.isBlank()) "Write your own, such as \"Go for a walk instead\"" else "\"$blockMessage\"",
                onClick = { editingMessage = true }
            )
        }
    }

    @Composable
    private fun Footnote(text: String) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
        )
    }

    private fun LazyListScope.results(text: String) {
        val site = BlockedSites.parse(text).getOrNull()
        val services = BlockableApp.entries.filter { it.title.contains(text, ignoreCase = true) || (site != null && it.site == site) }
        val matches = apps?.filter { it.title.contains(text, ignoreCase = true) }
        // A plain word is usually the name of an app, so only offer it as a website if nothing else matches.
        val offerSite = site != null && services.none { it.site == site } && ('.' in text || (services.isEmpty() && matches?.isEmpty() == true))

        if (services.isNotEmpty() || offerSite) {
            item {
                SettingsGroup(Modifier.padding(bottom = Spacing.md)) {
                    services.forEachIndexed { i, service ->
                        if (i > 0) GroupDivider(inset = 72.dp)
                        val blocks = blocksFor(service)
                        ServiceRow(service, BlockList.status(blocks, working), Tone.WARNING.takeIf { (blocks - working).any })
                    }
                    if (site != null && offerSite) {
                        if (services.isNotEmpty()) GroupDivider(inset = 72.dp)
                        if (site in sites) ListRow(site, "Already on your list", null, icon = { IconBadge(Icons.Default.Public) }) { }
                        else SettingsRow(
                            icon = Icons.Default.Add,
                            title = "Block $site",
                            summary = if (working.site) "The whole website" else "The whole website. This turns on the web filter too.",
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = { addSite(site) }
                        )
                    }
                }
            }
        }
        if (matches == null || matches.isNotEmpty()) appRows(matches)
        else if (services.isEmpty() && !offerSite) {
            item { Footnote("Nothing matches \"$text\". To block a website, enter its address, such as example.com.") }
        }
    }

    /** One card, built from separate items so long lists still scroll smoothly. */
    private fun LazyListScope.appRows(entries: List<AppEntry>?) {
        if (entries == null) {
            item { Box(Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            return
        }
        itemsIndexed(entries, key = { _, entry -> entry.packageName }) { i, entry ->
            val none = CornerSize(0.dp)
            val base = MaterialTheme.shapes.large
            val shape = when {
                entries.size == 1 -> base
                i == 0 -> base.copy(bottomStart = none, bottomEnd = none)
                i == entries.lastIndex -> base.copy(topStart = none, topEnd = none)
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

    @Composable
    private fun AppRow(entry: AppEntry) {
        val checked = entry.packageName in blockedApps
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch) { toggleApp(entry, it) }
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            AppIcon(entry.icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        checked && !working.app -> "Not blocked yet. App blocking is off."
                        checked && entry.installed -> "Blocked"
                        checked -> "Not installed. Blocked if installed."
                        else -> "Allowed"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) (if (working.app) Tone.GOOD else Tone.WARNING).colors().accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }

    @Composable
    private fun Gap(content: @Composable () -> Unit) {
        Box(Modifier.padding(bottom = Spacing.md)) { content() }
    }

    // ---- Dialogs ----

    @Composable
    private fun Dialogs() {
        webFilter.Dialogs()
        gate.Dialog()
        openService?.let { ServiceSheet(it) }
        if (editingMessage) BlockMessageSheet()
        if (showAccessDialog) {
            AccessibilityAccessSheet(
                onAgree = { showAccessDialog = false; triedSettings = true; openAccessibilitySettings(this) },
                onDismiss = { showAccessDialog = false }
            )
        }
        pending?.let { change ->
            ApproveChangeSheet(
                title = change.title,
                message = change.message,
                confirmLabel = change.confirmLabel,
                event = null, // there can be more than one
                warnOfEmail = true,
                destructive = true,
                onApproved = {
                    pending = null
                    change.events.forEach { PartnerAlerts.record(this, it) }
                    change.action()
                },
                onDismiss = { pending = null }
            )
        }
    }

    @Composable
    private fun ServiceSheet(service: BlockableApp) {
        val current = blocksFor(service)
        var chosen by remember(service) { mutableStateOf(if (current.any) current else Blocks(site = service.site != null, app = true)) }
        val missing = chosen - current - working
        AppSheet(
            title = if (current.any) service.title else "Block ${service.title}",
            confirmLabel = if (!current.any) "Block ${service.title}" else if (chosen.any) "Save" else "Unblock",
            onConfirm = { changeService(service, chosen) },
            onDismiss = { openService = null },
            confirmEnabled = chosen != current,
            destructive = current.any && !chosen.any
        ) {
            Column {
                service.site?.let { site ->
                    SheetCheck("Website", "$site, " + if (strict) "in Chrome only" else "in every app and browser", chosen.site) { chosen = chosen.copy(site = it) }
                }
                SheetCheck("App", if (service in installedServices) "Can't be opened" else "Not installed. Blocked if it's added later.", chosen.app) {
                    chosen = chosen.copy(app = it)
                }
                if (service.media != null && !strict) {
                    // Blocking the whole website leaves this as it is, so that switching to it doesn't count as unblocking anything.
                    SheetCheck("Only pictures and videos", "Hides them on the website. Posts and replies still work.", chosen.media && !chosen.site) {
                        chosen = chosen.copy(media = it, site = if (it) false else chosen.site)
                    }
                }
            }
            val note = when {
                missing.app && (missing.site || missing.media) -> "This needs accessibility access and the web filter. We'll help you turn them on."
                missing.app -> "Blocking apps needs accessibility access. We'll ask for it next."
                missing.any -> "This needs the web filter. We'll help you turn it on next."
                else -> null
            }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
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
}
