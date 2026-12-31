package com.smajenterprise.incognitoaway.app.navigation

import android.app.Activity
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.util.SharedFunctions
import com.smajenterprise.incognitoaway.feature.appblocking.ui.BlockedAppsActivity
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity
import com.smajenterprise.incognitoaway.feature.settings.ui.SettingsActivity
import com.smajenterprise.incognitoaway.feature.tabblocking.ui.TabBlockingActivity
import com.smajenterprise.incognitoaway.feature.webfilter.ui.ContentFilterActivity

/** The four main screens reachable from the bottom navigation bar. */
enum class TopLevelDestination(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val target: Class<out Activity>
) {
    HOME("Home", Icons.Outlined.Home, Icons.Filled.Home, DashboardActivity::class.java),
    BLOCKING("Tab Blocking", Icons.Outlined.Block, Icons.Filled.Block, TabBlockingActivity::class.java),
    FILTER("Web Filtering", Icons.Outlined.Shield, Icons.Filled.Shield, ContentFilterActivity::class.java),
    APPS("App Blocking", Icons.Outlined.Apps, Icons.Filled.Apps, BlockedAppsActivity::class.java)
}

/**
 * Shared screen frame.
 *
 * - Top-level screens pass [destination]: they get the bottom navigation bar and a Settings
 *   button. Back from a top-level screen returns Home; back from Home leaves the app.
 * - Secondary screens leave [destination] null: they get a back arrow and no bottom bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    activity: ComponentActivity,
    title: String,
    destination: TopLevelDestination? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    if (destination == TopLevelDestination.HOME) {
        BackHandler { SharedFunctions.exitApp(activity) }
    } else if (destination != null) {
        BackHandler { openTab(activity, TopLevelDestination.HOME) }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = floatingActionButton,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (destination == TopLevelDestination.HOME) {
                                Image(painterResource(R.drawable.ia_shield), contentDescription = null, modifier = Modifier.height(30.dp))
                            }
                            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    navigationIcon = {
                        if (destination == null) {
                            IconButton(onClick = { activity.onBackPressedDispatcher.onBackPressed() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        actions()
                        if (destination != null) {
                            IconButton(onClick = { activity.startActivity(Intent(activity, SettingsActivity::class.java)) }) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface // matches the status bar
                    ),
                    scrollBehavior = scrollBehavior
                )
                if (scrollBehavior.state.overlappedFraction > 0f) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (destination != null) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelDestination.entries.forEach { item ->
                            val selected = item == destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { if (!selected) openTab(activity, item) },
                                icon = { Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null) },
                                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            content()
        }
    }
}

/**
 * Switches to a top-level screen. Each one is created once and then brought back to the front, so it keeps
 * its scroll position and doesn't reload. They update their data in onResume, and an intent changed by
 * [configure] reaches a screen that already exists through onNewIntent.
 * Always open top-level screens with this, otherwise a second copy is created.
 */
fun openTab(activity: Activity, to: TopLevelDestination, configure: Intent.() -> Unit = {}) {
    activity.startActivity(
        Intent(activity, to.target)
            .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            .apply(configure)
    )
}
