package com.smajenterprise.incognitoaway.feature.blocklist.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.app.navigation.TopLevelDestination
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.model.MediaBlock
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.AppSheet
import com.smajenterprise.incognitoaway.core.ui.components.ClockSetByHandBanner
import com.smajenterprise.incognitoaway.core.ui.components.Footnote
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.HeroButton
import com.smajenterprise.incognitoaway.core.ui.components.HoursChoice
import com.smajenterprise.incognitoaway.core.ui.components.HoursFields
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.SectionHeader
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.SheetCheck
import com.smajenterprise.incognitoaway.core.ui.components.SheetOption
import com.smajenterprise.incognitoaway.core.ui.components.SheetSwitch
import com.smajenterprise.incognitoaway.core.ui.components.Shield
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.StatusHero
import com.smajenterprise.incognitoaway.core.ui.components.StatusMark
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.label
import com.smajenterprise.incognitoaway.core.ui.components.openAppInfo
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.theme.KeepItBlockedTheme
import com.smajenterprise.incognitoaway.core.util.DeviceState
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlockingStatus
import com.smajenterprise.incognitoaway.feature.appblocking.domain.BlockableApp
import com.smajenterprise.incognitoaway.feature.appblocking.service.AppBlockService
import com.smajenterprise.incognitoaway.feature.appblocking.ui.AccessibilityAccessPrompt
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockHours
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockList
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockListItem
import com.smajenterprise.incognitoaway.feature.blocklist.domain.Blocks
import com.smajenterprise.incognitoaway.feature.changelock.ui.ApproveChangeSheet
import com.smajenterprise.incognitoaway.feature.changelock.ui.ChangeGate
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerAlerts
import com.smajenterprise.incognitoaway.feature.partneralerts.domain.PartnerEvent
import com.smajenterprise.incognitoaway.feature.protection.domain.DeviceOwnerManager
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.BrowserChecks
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.IncognitoCoverage
import com.smajenterprise.incognitoaway.feature.tabblocking.domain.UnsupportedBrowser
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

    /** A website or app being added to the list, or opened to change its hours. */
    private class Editing(val item: BlockListItem, val title: String)

    /** A kind of blocking that the list needs but that isn't working. [leaveOff] accepts it, if that's possible. */
    private class Gap(
        val title: String,
        val message: String,
        val tone: Tone,
        val actionLabel: String,
        val action: () -> Unit,
        val leaveOff: (() -> Unit)? = null
    )

    /** A change that takes something off the list or blocks it for fewer hours, waiting for approval. */
    private class Unblock(val title: String, val message: String, val confirmLabel: String, val events: List<PartnerEvent>, val action: () -> Unit)

    private lateinit var dom: DeviceOwnerManager
    private val gate = ChangeGate()
    private val webFilter = WebFilterSwitch(this) { refresh() }

    private var strict by mutableStateOf(false)
    private var filterStatus by mutableStateOf(WebFilterStatus.OFF)
    /** Basic only. */
    private var appStatus by mutableStateOf(AppBlockingStatus.OFF)
    private val accessibilityAccess = AccessibilityAccessPrompt(this) { triedSettings = true }
    /** The user has been to accessibility settings from here, so if it's still off they may be stuck. */
    private var triedSettings by mutableStateOf(false)
    private var hasNotificationAccess by mutableStateOf(true)
    /** What isn't working about incognito blocking, or null if nothing is. */
    private var incognitoGap by mutableStateOf<String?>(null)
    private var safeSearchOn by mutableStateOf(false)
    private var sites by mutableStateOf(emptySet<String>())
    private var blockedApps by mutableStateOf(emptySet<String>())
    private var blockBrowsers by mutableStateOf(true)
    private var unsupportedBrowsers by mutableStateOf(emptyList<UnsupportedBrowser>())
    private var blockedMedia by mutableStateOf(emptySet<MediaBlock>())
    /** Basic only. */
    private var restrictYouTube by mutableStateOf(false)
    private var hours by mutableStateOf(emptyMap<String, BlockingSchedule>())
    private var clockIsAutomatic by mutableStateOf(true)
    private var blockMessage by mutableStateOf("")

    /** The popular services with an app on this phone, and its icon. */
    private var installedServices by mutableStateOf(emptyMap<BlockableApp, ImageBitmap?>())
    private var apps by mutableStateOf<List<AppEntry>?>(null) // null while loading
    private var query by mutableStateOf("")
    /** Showing what can be added, in place of the list. */
    private var adding by mutableStateOf(false)
    private var editingMessage by mutableStateOf(false)
    private var openService by mutableStateOf<BlockableApp?>(null)
    private var editing by mutableStateOf<Editing?>(null)
    private var pending by mutableStateOf<Unblock?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dom = DeviceOwnerManager(applicationContext)
        refresh()

        setContent {
            KeepItBlockedTheme {
                val focus = LocalFocusManager.current
                AppScaffold(
                    activity = this,
                    title = if (adding) "Block another site or app" else "Block list",
                    destination = TopLevelDestination.BLOCK_LIST,
                    onBack = if (adding || query.isNotEmpty()) ({ focus.clearFocus(); goBack() }) else null,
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
        // Brings the hours back at Strict if the clock has just been set to automatic.
        Thread { dom.enforceBlockList() }.start()
    }

    private fun refresh() {
        strict = dom.isDeviceOwner()
        filterStatus = ContentFilterVpnService.status(prefs)
        appStatus = AppBlocking.status(applicationContext, prefs)
        hasNotificationAccess = DeviceState.hasNotificationAccess(this)
        incognitoGap = IncognitoCoverage.from(applicationContext).let {
            when {
                !it.tabBlockingWorking -> if (it.chromeLocked) "Blocked in Chrome only" else "Not blocked"
                it.silencedNames != null -> "Not working in ${it.silencedNames}"
                it.unconfirmedNames != null && !it.pausedBySchedule -> "On, but not tested in ${it.unconfirmedNames}"
                else -> null
            }
        }
        safeSearchOn = strict || prefs.forceSafeSearch
        sites = prefs.customBlockedSites
        blockedApps = prefs.blockedApps
        blockedMedia = prefs.blockedMedia
        blockBrowsers = prefs.blockUnsupportedBrowsers
        unsupportedBrowsers = BrowserChecks.unsupported(applicationContext)
        restrictYouTube = prefs.restrictYouTube && !strict
        hours = prefs.blockHours
        clockIsAutomatic = prefs.clockIsAutomatic
        blockMessage = prefs.blockedAppMessage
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
            val uninstalledBlocked = (prefs.blockedApps - excluded - launchable)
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
    private val working
        get() = Blocks(
            site = strict || filterOn,
            app = strict || appStatus == AppBlockingStatus.ON,
            media = !strict && filterOn,
            restricted = !strict && filterOn
        )

    private fun blocksFor(service: BlockableApp) = BlockList.blocksFor(service, sites, blockedApps, blockedMedia, restrictYouTube)

    private fun closeSearch() {
        query = ""
        adding = false
    }

    // ---- Changes ----

    /** [newHours] is null for all day. */
    private fun changeService(service: BlockableApp, to: Blocks, newHours: BlockingSchedule?) {
        openService = null
        val before = blocksFor(service)
        val removed = before - to
        val fewerHours = before.blocking && to.blocking && BlockingSchedule.reducesHours(hours[BlockHours.key(service)], newHours)
        if (!removed.any && !fewerHours) return saveService(service, to, newHours)
        pending = Unblock(
            title = when {
                removed.blocking -> if (to.blocking) "Change what's blocked on ${service.title}?" else "Unblock ${service.title}?"
                removed.restricted -> "Turn off Restricted Mode?"
                else -> fewerHoursTitle(service.title)
            },
            message = listOfNotNull(
                "You'll be able to open ${service.site} again.".takeIf { removed.site },
                "The ${service.title} app can be opened again.".takeIf { removed.app },
                "Pictures and videos on ${service.title} will load again.".takeIf { removed.media && !to.site },
                "${service.title} will show comments, and videos that may be mature.".takeIf { removed.restricted },
                newHours?.takeIf { fewerHours }?.let { fewerHoursMessage(service.title, it) }
            ).joinToString("\n\n"),
            confirmLabel = if (!removed.blocking && !fewerHours) "Turn off" else if (to.blocking) "Change" else "Unblock",
            events = listOfNotNull(
                PartnerEvent.SITE_UNBLOCKED.takeIf { removed.site },
                PartnerEvent.APP_UNBLOCKED.takeIf { removed.app },
                service.media?.takeIf { removed.media }?.let(PartnerEvent::mediaShown),
                PartnerEvent.YOUTUBE_UNRESTRICTED.takeIf { removed.restricted },
                PartnerEvent.BLOCK_HOURS_REDUCED.takeIf { fewerHours }
            )
        ) { saveService(service, to, newHours) }
    }

    private fun fewerHoursTitle(name: String) = "Block $name for fewer hours?"

    private fun fewerHoursMessage(name: String, newHours: BlockingSchedule) = "$name will only be blocked from ${newHours.label(this)}."

    private fun saveService(service: BlockableApp, to: Blocks, newHours: BlockingSchedule?) {
        val before = blocksFor(service)
        service.site?.let { if (to.site != before.site) prefs.customBlockedSites = if (to.site) sites + it else sites - it }
        service.media?.let { if (to.media != before.media) prefs.blockedMedia = if (to.media) blockedMedia + it else blockedMedia - it }
        if (to.restricted != before.restricted) prefs.restrictYouTube = to.restricted
        val failed = if (to.app != before.app) dom.setAppsBlocked(service.packages, to.app) else emptyList()
        saveHours(BlockHours.key(service), newHours.takeIf { to.blocking })
        val added = to - before
        when {
            failed.isNotEmpty() -> showMessage("The ${service.title} app can't be blocked, because the phone needs it")
            !added.any -> showMessage(if (to.blocking || !before.blocking) "${service.title} updated" else "${service.title} unblocked")
            else -> startBlocking(added, service.title, newHours)
        }
    }

    private fun isListed(item: BlockListItem) = when (item) {
        is BlockListItem.Service -> blocksFor(item.service).any
        is BlockListItem.Site -> item.site in sites
        is BlockListItem.App -> item.packageName in blockedApps
    }

    /** Adds a website or app to the list, or changes its hours if it's there. [newHours] is null for all day. */
    private fun saveItem(target: Editing, newHours: BlockingSchedule?) {
        editing = null
        val key = BlockHours.key(target.item)
        if (!isListed(target.item)) return addItem(target, newHours)
        fun save() {
            saveHours(key, newHours)
            showMessage("Hours saved")
        }
        if (newHours == null || !BlockingSchedule.reducesHours(hours[key], newHours)) return save()
        pending = Unblock(
            fewerHoursTitle(target.title), fewerHoursMessage(target.title, newHours), "Change", listOf(PartnerEvent.BLOCK_HOURS_REDUCED), ::save
        )
    }

    private fun addItem(target: Editing, newHours: BlockingSchedule?) {
        when (val item = target.item) {
            is BlockListItem.App -> addApp(item.packageName, target.title, newHours)
            is BlockListItem.Site -> {
                prefs.customBlockedSites = sites + item.site
                saveHours(BlockHours.key(item), newHours)
                closeSearch()
                startBlocking(item.blocks, target.title, newHours)
            }
            is BlockListItem.Service -> Unit // these have their own sheet
        }
    }

    private fun addApp(packageName: String, title: String, newHours: BlockingSchedule?) {
        val first = blockedApps.isEmpty()
        val failed = dom.setAppsBlocked(listOf(packageName), true)
        if (failed.isEmpty()) saveHours(BlockHours.keyForApp(packageName), newHours)
        // The app is listed either way, so make sure people know that it isn't blocked without access.
        if (first && failed.isEmpty() && !working.app) {
            accessibilityAccess.show()
            return
        }
        showMessage(
            when {
                failed.isNotEmpty() -> "$title can't be blocked, because the phone needs it"
                !working.app -> "$title added. Turn on app blocking to block it."
                else -> "$title is blocked ${hoursText(newHours)}"
            }
        )
    }

    /** Asks for whatever [added] needs before it can work. */
    private fun startBlocking(added: Blocks, name: String, newHours: BlockingSchedule?) {
        val missing = added - working
        when {
            missing.app -> accessibilityAccess.show()
            missing.any -> webFilter.turnOn()
            !added.blocking -> showMessage("Restricted Mode is on. Reopen $name in a few minutes.")
            else -> showMessage("$name is blocked ${hoursText(newHours)}")
        }
    }

    /** Saves the hours for a [BlockHours] key, where null is all day, and applies the list. Call it after any change to the list. */
    private fun saveHours(key: String, newHours: BlockingSchedule?) {
        prefs.blockHours = if (newHours == null) prefs.blockHours - key else prefs.blockHours + (key to newHours)
        dom.enforceBlockList()
        refresh()
    }

    /** "all day", or "from 21:00 to 07:00". Always "all day" while the clock is set by hand. */
    private fun hoursText(hours: BlockingSchedule?) = hours?.takeIf { clockIsAutomatic }?.let { "from ${it.label(this)}" } ?: "all day"

    private fun removeSite(site: String) {
        pending = Unblock("Unblock $site?", "You'll be able to open $site again.", "Unblock", listOf(PartnerEvent.SITE_UNBLOCKED)) {
            prefs.customBlockedSites = sites - site
            saveHours(BlockHours.keyForSite(site), null)
            showMessage("$site unblocked")
        }
    }

    private fun removeApp(packageName: String, title: String) {
        pending = Unblock("Unblock $title?", "$title can be opened again.", "Unblock", listOf(PartnerEvent.APP_UNBLOCKED)) {
            dom.setAppsBlocked(listOf(packageName), false)
            saveHours(BlockHours.keyForApp(packageName), null)
            showMessage("$title unblocked")
        }
    }

    /** Blocked by the unsupported browsers setting, whether or not it's on the list too. */
    private fun isBlockedBrowser(packageName: String) = blockBrowsers && unsupportedBrowsers.any { it.packageName == packageName }

    private fun openApp(item: BlockListItem.App, title: String) {
        if (isBlockedBrowser(item.packageName)) showMessage("To change this, first turn off Block unsupported browsers on the Web filter screen", long = true)
        else editing = Editing(item, title)
    }

    /** Accepts that app blocking has stopped, so it's no longer reported as a problem. Keeps the list of apps. */
    private fun leaveAppsOff() = gate.weaken(
        "Leave app blocking off?", "Blocked apps and browsers can be opened. Your list of apps is kept.", "Leave off", PartnerEvent.APP_BLOCKING_LEFT_OFF
    ) {
        prefs.appBlockingWasOn = false
        refresh()
        showMessage("App blocking is off. Your list of apps is kept.")
    }

    private fun removeItem(target: Editing) {
        editing = null
        when (val item = target.item) {
            is BlockListItem.Site -> removeSite(item.site)
            is BlockListItem.App -> removeApp(item.packageName, target.title)
            is BlockListItem.Service -> Unit // these have their own sheet
        }
    }

    /** Clears the search first, then goes back to the list. */
    private fun goBack() {
        if (query.isNotEmpty()) query = "" else adding = false
    }

    // ---- UI ----

    @Composable
    private fun BlockListScreen() {
        val items = remember(sites, blockedApps, blockedMedia, restrictYouTube) {
            BlockList.items(sites, blockedApps, blockedMedia, restrictYouTube)
        }
        val listState = rememberLazyListState()
        val addState = remember(adding) { LazyListState() }
        LazyColumn(state = if (adding) addState else listState, modifier = Modifier.fillMaxSize(), contentPadding = Spacing.screen) {
            if (adding) {
                item { SearchField() }
                if (query.isNotBlank()) {
                    results(query.trim())
                } else {
                    item { SectionHeader("Popular", Modifier.padding(bottom = Spacing.sm)) }
                    item { ServiceGrid(BlockableApp.entries) }
                    item { SectionHeader("Apps on this phone", Modifier.padding(bottom = Spacing.sm)) }
                    appRows(apps)
                }
                return@LazyColumn
            }
            val gaps = gaps(items)
            item { Hero(items, gaps.firstOrNull()) }
            item { Notices(items, gaps.drop(1)) }
            item { AdultSites(offerTurnOn = items.none { it.blocks.needsFilter }) }
            if (items.isEmpty()) {
                item { SectionHeader("Start with a popular one", Modifier.padding(bottom = Spacing.sm)) }
                item { ServiceGrid(BlockableApp.entries.take(6)) }
            } else {
                item { YourList(items) }
            }
            item { OtherProtection() }
            if (!strict && (blockBrowsers || items.any { it.blocks.app })) item { BlockScreenSection() }
        }
    }

    /** What the list is for and how much is on it, or the main thing that's stopping it from working. */
    @Composable
    private fun Hero(items: List<BlockListItem>, gap: Gap?) {
        val modifier = Modifier.padding(bottom = Spacing.md)
        when {
            gap != null -> StatusHero(Icons.Default.Warning, "Needs attention", gap.title, gap.message, gap.tone, modifier) {
                HeroButton(gap.actionLabel, onClick = gap.action)
                gap.leaveOff?.let { HeroButton("Leave off", secondary = true, onClick = it) }
            }
            items.isEmpty() -> StatusHero(
                Icons.Default.Block, "Your list is empty", "Pick what to block",
                "Sites and apps you add here can't be opened on this phone. Block them all day, or only at certain times.",
                Tone.GOOD, modifier
            ) { AddButton() }
            else -> StatusHero(
                Icons.Default.Block, if (items.all { it.blocks.blocking }) "You're blocking" else "On your list", if (items.size == 1) "1 site or app" else "${items.size} sites and apps",
                (if (items.any { it.blocks.blocking }) "Blocked on this phone all day, or at the times you chose. " else "") + "Tap one below to change it.",
                Tone.GOOD, modifier, count = items.size
            ) { AddButton() }
        }
    }

    @Composable
    private fun AddButton() = HeroButton("Add a site or app") { adding = true }

    @Composable
    private fun SearchField() {
        Text(
            "Search your apps, or type a website address",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xs, bottom = Spacing.sm)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("TikTok or example.com") },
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

    /** Blocking that things on the list need but that isn't working, most important first. */
    private fun gaps(items: List<BlockListItem>): List<Gap> = buildList {
        if (strict) return@buildList
        val stopped = appStatus == AppBlockingStatus.STOPPED
        val appsListed = items.any { it.blocks.app }
        if (!working.app && (appsListed || stopped)) {
            add(
                Gap(
                    title = if (stopped) "App blocking has stopped" else "App blocking is off",
                    message = (if (appsListed) "Apps on your list" else "Unsupported browsers") + " can be opened until you allow accessibility access.",
                    tone = if (stopped) Tone.CRITICAL else Tone.WARNING,
                    actionLabel = if (stopped) "Turn back on" else "Turn on",
                    action = { accessibilityAccess.show() },
                    leaveOff = ::leaveAppsOff.takeIf { stopped }
                )
            )
        }
        if (!filterOn && items.any { it.blocks.needsFilter }) {
            add(
                Gap(
                    title = if (filterStatus.stopped) "Web filter has stopped" else "Web filter is off",
                    message = if (items.any { it.blocks.site || it.blocks.media }) "Websites on your list can be opened until you turn it on."
                    else "YouTube isn't restricted until you turn it on.",
                    tone = if (filterStatus.stopped) Tone.CRITICAL else Tone.WARNING,
                    actionLabel = if (filterStatus.stopped) "Turn back on" else "Turn on",
                    action = webFilter::turnOn
                )
            )
        }
    }

    /** The rest of what's stopping the list from working as chosen, with the fix. */
    @Composable
    private fun Notices(items: List<BlockListItem>, gaps: List<Gap>) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            gaps.forEach { gap ->
                InfoBanner(
                    icon = Icons.Default.Warning,
                    title = gap.title,
                    message = gap.message,
                    tone = gap.tone,
                    actionLabel = gap.actionLabel,
                    onAction = gap.action,
                    secondaryLabel = "Leave off".takeIf { gap.leaveOff != null },
                    onSecondary = { gap.leaveOff?.invoke() }
                )
            }
            if (!clockIsAutomatic && items.any { BlockHours.key(it) in hours }) {
                ClockSetByHandBanner("everything on your list is blocked")
            }
            if (strict && !hasNotificationAccess) {
                InfoBanner(
                    icon = Icons.Default.NotificationsActive,
                    title = "Block new apps straight away",
                    message = "Allow notification access to block a listed app the moment it's installed. Otherwise it's blocked the next time you open this app.",
                    tone = Tone.WARNING,
                    actionLabel = "Allow access",
                    onAction = { openNotificationAccessSettings(this@BlockListActivity) }
                )
            }
            if (!strict && triedSettings && appStatus != AppBlockingStatus.ON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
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

    /** Popular services as tiles. Ones that are already on the list have a tick. */
    @Composable
    private fun ServiceGrid(services: List<BlockableApp>) {
        val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            services.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    row.forEach { ServiceTile(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    @Composable
    private fun ServiceTile(service: BlockableApp, modifier: Modifier) {
        val listed = blocksFor(service).any
        Surface(
            onClick = { openService = service },
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Box {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm, vertical = Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    ServiceIcon(service)
                    Text(service.title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
                Icon(
                    if (listed) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = if (listed) "On your list" else "Block",
                    tint = if (listed) Tone.GOOD.colors().accent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.sm).size(18.dp)
                )
            }
        }
    }

    @Composable
    private fun YourList(items: List<BlockListItem>) {
        SectionHeader("Your list", Modifier.padding(bottom = Spacing.sm))
        SettingsGroup {
            items.forEachIndexed { i, item ->
                if (i > 0) GroupDivider(inset = 72.dp)
                ItemRow(item)
            }
        }
        if (strict && items.any { it.blocks.site }) {
            Footnote("Websites are blocked in Chrome only. To stop them opening in other browsers, block those browsers too.", Modifier.padding(vertical = Spacing.md))
        }
        OutlinedButton(onClick = { adding = true }, modifier = Modifier.padding(top = Spacing.md).fillMaxWidth().heightIn(min = 52.dp)) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Spacing.sm))
            Text("Add a site or app")
        }
    }

    @Composable
    private fun ItemRow(item: BlockListItem) {
        val status = status(item)
        val statusTone = if ((item.blocks - working).any) Tone.WARNING else null
        when (item) {
            is BlockListItem.Service -> ServiceRow(item.service, status, statusTone)
            is BlockListItem.Site -> ListRow(
                item.site, status, statusTone, icon = { IconBadge(Icons.Default.Public) }, onClick = { editing = Editing(item, item.site) }
            )
            is BlockListItem.App -> {
                val entry = apps?.find { it.packageName == item.packageName }
                val title = entry?.title ?: item.packageName
                val text = if (entry?.installed == false) "Not installed. Blocked if it's added later." else status
                ListRow(title, text, statusTone, icon = { AppIcon(entry?.icon) }, onClick = { openApp(item, title) })
            }
        }
    }

    /** What's blocked and whether it's all day, or what isn't working. */
    private fun status(item: BlockListItem): String {
        val status = BlockList.status(item.blocks, working)
        if (!item.blocks.blocking || (item.blocks - working).any) return status
        if (item is BlockListItem.App && isBlockedBrowser(item.packageName)) return "Unsupported browser · All day"
        val times = if (BlockHours.key(item) in hours && clockIsAutomatic) "Selected times" else "All day"
        return "$status · $times" + if (item.blocks.restricted) " · Restricted" else ""
    }

    @Composable
    private fun ServiceRow(service: BlockableApp, status: String, tone: Tone?) =
        ListRow(service.title, status, tone, icon = { ServiceIcon(service) }, onClick = { openService = service })

    /** The app's own icon, or the first letter of its name if it isn't on this phone. */
    @Composable
    private fun ServiceIcon(service: BlockableApp) {
        if (installedServices[service] != null) return AppIcon(installedServices[service])
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Text(service.title.take(1), style = MaterialTheme.typography.titleMedium, modifier = Modifier.clearAndSetSemantics {})
            }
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
        onClick: () -> Unit,
        trailing: @Composable () -> Unit = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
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

    /**
     * Whether adult sites are blocked, which the web filter does without them being on the list.
     *
     * @param offerTurnOn false if the screen already has a button that turns the web filter on.
     */
    @Composable
    private fun AdultSites(offerTurnOn: Boolean) {
        val covered = strict || filterOn
        val colors = (if (covered) Tone.GOOD else if (filterStatus.stopped) Tone.CRITICAL else Tone.WARNING).colors()
        Surface(
            onClick = ::openWebFilter,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.md),
            shape = MaterialTheme.shapes.large,
            color = colors.container,
            contentColor = colors.onContainer
        ) {
            Row(
                modifier = Modifier.padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Icon(
                    if (covered) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null, tint = colors.accent, modifier = Modifier.size(32.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (covered) "Adult sites are already blocked" else "Adult sites aren't blocked", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (covered) "Add extra sites to your list below." else "They can be opened until you turn on the web filter.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!covered && offerTurnOn) {
                        Button(
                            onClick = webFilter::turnOn,
                            colors = ButtonDefaults.buttonColors(colors.accent, colors.container),
                            modifier = Modifier.padding(top = Spacing.md)
                        ) { Text(if (filterStatus.stopped) "Turn back on" else "Turn on") }
                    }
                }
                if (covered || !offerTurnOn) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }

    private fun openWebFilter() = startActivity(Intent(this, ContentFilterActivity::class.java))

    /** What's blocked by the app's other settings. */
    @Composable
    private fun OtherProtection() {
        SectionHeader("Other protection")
        Text(
            "Tap one to change a setting.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.xs, bottom = Spacing.md)
        )
        val filtering = strict || filterOn
        SettingsGroup {
            ProtectionRow(
                Icons.Default.VisibilityOff, "Incognito tabs are disabled", incognitoGap ?: "In supported browsers",
                if (incognitoGap == null) Tone.GOOD else Tone.WARNING
            ) { startActivity(Intent(this@BlockListActivity, TabBlockingActivity::class.java)) }
            GroupDivider(inset = 72.dp)
            ProtectionRow(
                Icons.Default.Public, "Block unsupported browsers",
                if (blockBrowsers && !working.app) "Not blocked yet. It needs accessibility access." else BrowserChecks.unsupportedSummary(unsupportedBrowsers),
                if (!blockBrowsers) Tone.NEUTRAL else if (working.app) Tone.GOOD else Tone.WARNING,
                ::openWebFilter
            )
            GroupDivider(inset = 72.dp)
            ProtectionRow(
                Icons.AutoMirrored.Filled.ManageSearch, "Use SafeSearch",
                "Hide explicit images and content from search results in popular search engines",
                if (!safeSearchOn) Tone.NEUTRAL else if (filtering) Tone.GOOD else Tone.WARNING,
                ::openWebFilter
            )
        }
    }

    @Composable
    private fun ProtectionRow(icon: ImageVector, title: String, summary: String, tone: Tone, onClick: () -> Unit) = ListRow(
        title, summary, tone = null,
        icon = { IconBadge(icon, tint = MaterialTheme.colorScheme.tertiary, container = MaterialTheme.colorScheme.tertiaryContainer) },
        onClick = onClick
    ) { StatusMark(tone) }

    @Composable
    private fun BlockScreenSection() {
        SectionHeader("When a blocked app is opened", Modifier.padding(bottom = Spacing.sm))
        SettingsGroup {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { editingMessage = true }.padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                BlockScreenPreview()
                Column(modifier = Modifier.weight(1f)) {
                    Text("It's covered by this message:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(blockMessage.ifBlank { "Blocked by ${AppConstants.APP_NAME}." }, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (blockMessage.isBlank()) "Write your own" else "Change message",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = Spacing.md)
                    )
                }
            }
        }
    }

    /** A small drawing of the block screen. */
    @Composable
    private fun BlockScreenPreview() {
        val brand = Tone.GOOD.colors()
        Column(
            modifier = Modifier.size(width = 64.dp, height = 104.dp).background(brand.hero, MaterialTheme.shapes.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically)
        ) {
            Shield(brand.edge, Modifier.width(28.dp))
            Box(Modifier.size(width = 40.dp, height = 4.dp).background(Color.White, CircleShape))
            Box(Modifier.size(width = 28.dp, height = 4.dp).background(Color.White.copy(alpha = 0.5f), CircleShape))
        }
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
                        ServiceRow(service, status(BlockListItem.Service(service, blocks)), Tone.WARNING.takeIf { (blocks - working).any })
                    }
                    if (site != null && offerSite) {
                        if (services.isNotEmpty()) GroupDivider(inset = 72.dp)
                        if (site in sites) ListRow(
                            site, "Already on your list", null, icon = { IconBadge(Icons.Default.Public) },
                            onClick = { editing = Editing(BlockListItem.Site(site), site) }
                        )
                        else SettingsRow(
                            icon = Icons.Default.Add,
                            title = "Block $site",
                            summary = if (working.site) "The whole website" else "The whole website. This turns on the web filter too.",
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = { editing = Editing(BlockListItem.Site(site), site) }
                        )
                    }
                }
            }
        }
        if (matches == null || matches.isNotEmpty()) appRows(matches)
        else if (services.isEmpty() && !offerSite) {
            item { Footnote("Nothing matches \"$text\". To block a website, enter its address, such as example.com.", Modifier.padding(vertical = Spacing.md)) }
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
        val item = BlockListItem.App(entry.packageName)
        val listed = entry.packageName in blockedApps || isBlockedBrowser(entry.packageName)
        ListRow(
            title = entry.title,
            summary = when {
                !listed -> "Not blocked"
                !entry.installed -> "Not installed. Blocked if installed."
                else -> status(item)
            },
            tone = Tone.WARNING.takeIf { listed && !working.app },
            icon = { AppIcon(entry.icon) },
            onClick = { openApp(item, entry.title) }
        ) {
            if (listed) Icon(Icons.Default.Check, contentDescription = "On your list", tint = Tone.GOOD.colors().accent)
            else Text("Block", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }

    // ---- Dialogs ----

    @Composable
    private fun Dialogs() {
        webFilter.Dialogs()
        gate.Dialog()
        openService?.let { ServiceSheet(it) }
        editing?.let { ItemSheet(it) }
        if (editingMessage) BlockMessageSheet()
        accessibilityAccess.Dialog()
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
        val currentHours = hours[BlockHours.key(service)]
        val hoursChoice = remember(service) { HoursChoice(currentHours) }
        val missing = chosen - current - working
        AppSheet(
            title = if (current.any) service.title else "Block ${service.title}",
            confirmLabel = when {
                current.any -> if (chosen.any) "Save" else if (current.blocking) "Unblock" else "Turn off"
                chosen.restricted && !chosen.blocking -> "Turn on Restricted Mode"
                else -> "Block ${service.title}"
            },
            onConfirm = { changeService(service, chosen, hoursChoice.hours) },
            onDismiss = { openService = null },
            confirmEnabled = (chosen != current || (chosen.blocking && hoursChoice.hours != currentHours)) && (!chosen.blocking || hoursChoice.isValid),
            destructive = current.any && !chosen.any,
            removeLabel = "Unblock ${service.title}".takeIf { current.blocking && chosen.any },
            onRemove = { changeService(service, Blocks(restricted = current.restricted), null) } // it has its own switch
        ) {
            Column {
                Text("What to block", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                service.site?.let { site ->
                    SheetCheck("Website", "$site, " + if (strict) "in Chrome only" else "on this device", chosen.site) { chosen = chosen.copy(site = it) }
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
            if (chosen.blocking) WhenToBlock(hoursChoice)
            if (service.canBeRestricted && !strict) {
                SheetSwitch(
                    "Restricted Mode", chosen.restricted,
                    summary = "Hides comments, and videos that may be mature, whenever ${service.title} isn't blocked."
                ) { chosen = chosen.copy(restricted = it) }
            }
            val note = when {
                missing.app && missing.needsFilter -> "This needs accessibility access and the web filter. We'll help you turn them on."
                missing.app -> "Blocking apps needs accessibility access. We'll ask for it next."
                missing.any -> "This needs the web filter. We'll help you turn it on next."
                else -> null
            }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }

    /** Adds a website or app that isn't a popular service, or changes its hours. */
    @Composable
    private fun ItemSheet(target: Editing) {
        val listed = isListed(target.item)
        val currentHours = hours[BlockHours.key(target.item)]
        val hoursChoice = remember(target) { HoursChoice(currentHours) }
        val missing = target.item.blocks - working
        AppSheet(
            title = if (listed) target.title else "Block ${target.title}",
            confirmLabel = if (listed) "Save" else "Block ${target.title}",
            onConfirm = { saveItem(target, hoursChoice.hours) },
            onDismiss = { editing = null },
            confirmEnabled = hoursChoice.isValid && (!listed || hoursChoice.hours != currentHours),
            removeLabel = "Unblock ${target.title}".takeIf { listed },
            onRemove = { removeItem(target) }
        ) {
            WhenToBlock(hoursChoice)
            val note = when {
                listed -> null
                missing.app -> "Blocking apps needs accessibility access."
                missing.any -> "This needs the web filter. We'll help you turn it on next."
                else -> null
            }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }

    @Composable
    private fun WhenToBlock(choice: HoursChoice) {
        Column {
            Text("When to block", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            SheetOption("All the time", selected = !choice.limited) { choice.limited = false }
            SheetOption("Only at certain times", selected = choice.limited) { choice.limited = true }
        }
        if (choice.limited) HoursFields(choice, clockIsAutomatic)
    }

    @Composable
    private fun BlockMessageSheet() {
        var text by rememberSaveable { mutableStateOf(blockMessage) }
        AppSheet(
            title = "Block screen message",
            confirmLabel = "Save",
            onConfirm = {
                prefs.blockedAppMessage = text.trim()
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
