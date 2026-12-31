package com.smajenterprise.incognitoaway.feature.onboarding.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.model.SetupFor
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.IconBadge
import com.smajenterprise.incognitoaway.core.ui.components.InfoBanner
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.Tone
import com.smajenterprise.incognitoaway.core.ui.components.colors
import com.smajenterprise.incognitoaway.core.ui.components.openNotificationAccessSettings
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity
import com.smajenterprise.incognitoaway.feature.health.service.HealthAlerts
import kotlinx.coroutines.launch

/** First-run setup: what the app does, who it's for, and notification access. */
class OnboardingActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences
    private var hasNotificationAccess by mutableStateOf(false)
    private val alertPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { openHome() }
    private val willAskForAlerts get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !HealthAlerts.canBeShown(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)
        setContent {
            IncognitoAwayTheme(brand = true) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    OnboardingScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasNotificationAccess = prefConfig.checkAppHasNotificationAccess(applicationContext)
    }

    /** Saved before notification access is asked for, so nothing is recorded when logging should start off. */
    private fun applySetupFor(choice: SetupFor) {
        prefConfig.setupFor = choice
        prefConfig.activityLoggingMode = choice.startingLoggingMode
    }

    private fun finishOnboarding() {
        prefConfig.setMonitoringEnabled(true)
        prefConfig.onboardingComplete = true
        if (willAskForAlerts) alertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else openHome()
    }

    private fun openHome() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    @Composable
    private fun OnboardingScreen() {
        val pages = 3
        val pagerState = rememberPagerState(pageCount = { pages })
        val scope = rememberCoroutineScope()
        var setupFor by rememberSaveable { mutableStateOf<SetupFor?>(null) }
        val goTo: (Int) -> Unit = { page -> scope.launch { pagerState.animateScrollToPage(page) } }

        BackHandler(enabled = pagerState.currentPage > 0) { goTo(pagerState.currentPage - 1) }

        Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f), userScrollEnabled = false) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    when (page) {
                        0 -> WelcomePage()
                        1 -> SetupForPage(selected = setupFor, onSelect = { setupFor = it })
                        else -> NotificationPage()
                    }
                }
            }

            // Footer: progress dots + primary action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.weight(1f)) {
                    repeat(pages) { i -> PageDot(active = i == pagerState.currentPage) }
                }
                when (pagerState.currentPage) {
                    0 -> Button(onClick = { goTo(1) }) { Text("Get started") }
                    1 -> Button(onClick = { setupFor?.let { applySetupFor(it); goTo(2) } }, enabled = setupFor != null) { Text("Next") }
                    else -> if (hasNotificationAccess) {
                        Button(onClick = ::finishOnboarding) { Text("Finish") }
                    } else {
                        TextButton(onClick = ::finishOnboarding) { Text("Skip for now") }
                    }
                }
            }
        }
    }

    @Composable
    private fun PageDot(active: Boolean) {
        val width by animateDpAsState(if (active) 24.dp else 8.dp, label = "dot")
        val color by animateColorAsState(
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dotColor"
        )
        Box(modifier = Modifier.height(8.dp).width(width).background(color, CircleShape))
    }

    @Composable
    private fun PageTitle(title: String, body: String) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    @Composable
    private fun WelcomePage() {
        Image(painter = painterResource(R.drawable.ia_shield), contentDescription = null, modifier = Modifier.height(132.dp))
        PageTitle("Welcome to ${AppConstants.APP_NAME}", "Safer browsing on this phone, set up in under a minute.")
        Spacer(Modifier.height(Spacing.sm))
        Feature(Icons.Default.Block, "Closes incognito tabs", "Private tabs in Chrome and other browsers are closed the moment they open.")
        Feature(Icons.Default.Shield, "Filters websites", "Optional filter for adult sites and sites you choose, like Reddit or TikTok. Works in every app.")
        Feature(Icons.Default.Lock, "Hard to switch off", if (BuildConfig.STRICT_MODE) "Protect your settings, or lock everything in place with Strict protection."
            else "Protect your settings so they can't be changed in the moment.")
    }

    @Composable
    private fun Feature(icon: ImageVector, title: String, body: String) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            IconBadge(icon)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    @Composable
    private fun SetupForPage(selected: SetupFor?, onSelect: (SetupFor) -> Unit) {
        IconBadge(Icons.Default.People)
        PageTitle("Who is this for?", "You can change this later in Settings.")
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SetupFor.entries.forEach { SetupForCard(it, selected = it == selected, onClick = { onSelect(it) }) }
        }
    }

    @Composable
    private fun SetupForCard(option: SetupFor, selected: Boolean, onClick: () -> Unit) {
        val colors = MaterialTheme.colorScheme
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
            shape = MaterialTheme.shapes.large,
            color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
            border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                RadioButton(selected = selected, onClick = null)
                Column {
                    Text(option.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        option.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                }
            }
        }
    }

    @Composable
    private fun NotificationPage() {
        IconBadge(Icons.Default.NotificationsActive)
        PageTitle(
            "Allow notification access",
            "Browsers show a notification when an incognito tab is open. ${AppConstants.APP_NAME} uses it to find and close the tab."
        )
        InfoBanner(
            icon = Icons.Default.Lock,
            title = "Your privacy",
            message = "Only browser notifications are checked. Nothing from other apps is read, and nothing leaves your phone.",
            tone = Tone.NEUTRAL
        )
        if (hasNotificationAccess) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Tone.GOOD.colors().accent)
                Text("Access allowed", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Button(onClick = { openNotificationAccessSettings(this@OnboardingActivity) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open settings")
            }
            Text(
                "Find ${AppConstants.APP_NAME} in the list, switch it on, then come back.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
