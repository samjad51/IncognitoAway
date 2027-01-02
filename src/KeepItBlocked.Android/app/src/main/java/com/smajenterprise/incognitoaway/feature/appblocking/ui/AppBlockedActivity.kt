package com.smajenterprise.incognitoaway.feature.appblocking.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.app.LauncherActivity
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.ui.components.Shield
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.components.timeLabel
import com.smajenterprise.incognitoaway.core.ui.theme.KeepItBlockedTheme
import com.smajenterprise.incognitoaway.core.util.leaveToHomeScreen
import com.smajenterprise.incognitoaway.feature.appblocking.domain.AppBlocking
import com.smajenterprise.incognitoaway.feature.blocklist.domain.BlockHours

/**
 * Shown over a blocked app, a settings screen that would undo uninstall protection, or the DNS settings in a browser.
 * Every way out leads to the home screen or this app, not back to what's covered.
 */
class AppBlockedActivity : ComponentActivity() {
    private var title by mutableStateOf("")
    private var canBeTurnedOff by mutableStateOf(false)
    private var message by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show(intent)
        setContent {
            KeepItBlockedTheme(brand = true) {
                BackHandler { leaveToHomeScreen() }
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()).padding(Spacing.xxl),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Shield(MaterialTheme.colorScheme.primary, Modifier.width(132.dp)) {
                                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(56.dp))
                            }
                            Spacer(Modifier.height(Spacing.xxl))
                            Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(Spacing.sm))
                            Text(
                                message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(Spacing.xxl))
                            Button(onClick = ::leaveToHomeScreen, modifier = Modifier.heightIn(min = 52.dp)) { Text("Go to home screen") }
                            if (canBeTurnedOff) TextButton(onClick = ::openThisApp) { Text("Open ${AppConstants.APP_NAME}") }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
    }

    private fun show(intent: Intent) {
        val isRemoval = intent.getBooleanExtra(EXTRA_REMOVAL, false)
        val isBrowserDns = intent.getBooleanExtra(EXTRA_BROWSER_DNS, false)
        canBeTurnedOff = isRemoval || isBrowserDns
        if (isBrowserDns) {
            title = "DNS settings are blocked"
            message = "This screen could be used to get past the web filter. To use it, first open ${AppConstants.APP_NAME} and turn off Block browser DNS settings on the Web filter screen."
            return
        }
        if (isRemoval) {
            title = "Uninstall protection is on"
            message = "This screen could be used to remove ${AppConstants.APP_NAME}. To use it, first open the app and turn off Uninstall protection on the Lock screen."
            return
        }
        val prefs = AppPreferences(applicationContext)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE)
        val isBrowser = pkg != null && AppBlocking.isBlockedBrowser(this, prefs, pkg)
        canBeTurnedOff = isBrowser
        val hours = pkg?.takeUnless { isBrowser }?.let { prefs.blockHours[BlockHours.keyForApp(it)] }
        val clockIsAutomatic = prefs.clockIsAutomatic
        title = "${readAppName(intent)} is blocked" + hours?.takeIf { clockIsAutomatic }?.let { " until ${timeLabel(this, it.end)}" }.orEmpty()
        message = listOfNotNull(
            prefs.blockedAppMessage.ifBlank { "Blocked by ${AppConstants.APP_NAME}." },
            "Incognito tabs can't be closed in this browser. Use a supported one, such as Chrome, Edge or Brave, or turn off Block unsupported browsers on the Web filter screen."
                .takeIf { isBrowser },
            "It's blocked all day while this phone's time or time zone is set by hand. Set both automatically in Android's settings to use its hours again."
                .takeIf { hours != null && !clockIsAutomatic }
        ).joinToString("\n\n")
    }

    private fun readAppName(intent: Intent): String {
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return "This app"
        return runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }
            .getOrDefault("This app")
    }

    private fun openThisApp() {
        startActivity(Intent(this, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"
        private const val EXTRA_REMOVAL = "removal"
        private const val EXTRA_BROWSER_DNS = "browserDns"

        fun intent(context: Context, pkg: String): Intent = intent(context).putExtra(EXTRA_PACKAGE, pkg)

        /** For a settings screen that would undo uninstall protection. */
        fun removalIntent(context: Context): Intent = intent(context).putExtra(EXTRA_REMOVAL, true)

        fun browserDnsIntent(context: Context): Intent = intent(context).putExtra(EXTRA_BROWSER_DNS, true)

        private fun intent(context: Context) = Intent(context, AppBlockedActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
