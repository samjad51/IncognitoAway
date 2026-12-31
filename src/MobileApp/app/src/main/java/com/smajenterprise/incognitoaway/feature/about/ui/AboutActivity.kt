package com.smajenterprise.incognitoaway.feature.about.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.app.navigation.AppScaffold
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.GroupDivider
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.SettingsGroup
import com.smajenterprise.incognitoaway.core.ui.components.SettingsRow
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme

class AboutActivity : ScreenActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IncognitoAwayTheme {
                AppScaffold(activity = this, title = "About", snackbarHostState = snackbarHostState) {
                    AboutScreen()
                }
            }
        }
    }

    @Composable
    private fun AboutScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Spacer(Modifier.height(Spacing.lg))
            Image(
                painter = painterResource(id = R.drawable.ia_shield),
                contentDescription = null,
                modifier = Modifier.height(120.dp)
            )
            Text(AppConstants.APP_NAME, style = MaterialTheme.typography.headlineMedium)
            Text(
                AppConstants.APP_VERSION_TEXT.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (BuildConfig.STRICT_MODE) "Keeps browsing safe by closing incognito tabs, filtering adult websites and, with Strict protection, locking those settings in place."
                else "Keeps browsing safe by closing incognito tabs, filtering adult websites and blocking the apps you choose.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing.lg)
            )

            Spacer(Modifier.height(Spacing.sm))
            SettingsGroup {
                // The direct build isn't on Google Play, so it can't be rated there.
                if (!BuildConfig.STRICT_MODE) {
                    SettingsRow(Icons.Default.StarRate, "Rate on Google Play", "Reviews help other families find the app", onClick = {
                        Links.rateApp(this@AboutActivity)
                    })
                    GroupDivider()
                }
                SettingsRow(Icons.Default.Email, "Send feedback", AppConstants.DEV_EMAIL, onClick = {
                    if (!Links.emailDeveloper(this@AboutActivity, "Feedback: ${AppConstants.APP_NAME}")) showMessage("No email app found")
                })
                GroupDivider()
                SettingsRow(Icons.Default.Public, "Developer website", AppConstants.DEV_WEBSITE.removePrefix("http://"), onClick = {
                    Links.open(this@AboutActivity, AppConstants.DEV_WEBSITE)
                })
            }

            Spacer(Modifier.height(Spacing.xl))
            Text(
                "Made by Smaj Enterprise",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}
