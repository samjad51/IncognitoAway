package com.smajenterprise.incognitoaway.feature.auth.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smajenterprise.incognitoaway.BuildConfig
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.AppConstants
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.core.security.Authentication
import com.smajenterprise.incognitoaway.core.ui.ScreenActivity
import com.smajenterprise.incognitoaway.core.ui.components.ConfirmSheet
import com.smajenterprise.incognitoaway.core.ui.components.Links
import com.smajenterprise.incognitoaway.core.ui.components.PasswordField
import com.smajenterprise.incognitoaway.core.ui.components.Spacing
import com.smajenterprise.incognitoaway.core.ui.theme.IncognitoAwayTheme
import com.smajenterprise.incognitoaway.core.util.SharedFunctions
import com.smajenterprise.incognitoaway.feature.dashboard.ui.DashboardActivity

class LoginActivity : ScreenActivity() {
    private lateinit var prefConfig: AppPreferences
    private var showForgotDialog by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefConfig = AppPreferences(applicationContext)

        if (!prefConfig.passwordNeededToOpen) {
            goHome()
            return
        }

        setContent {
            IncognitoAwayTheme(brand = true) {
                BackHandler { SharedFunctions.exitApp(this) }
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    LoginScreen()
                }
                if (showForgotDialog) {
                    ConfirmSheet(
                        title = "Forgot your password?",
                        message = "Get a temporary password on our website." +
                                // The direct build isn't on Google Play, so there's no order number.
                                if (BuildConfig.STRICT_MODE) "" else " Have your Google Play order number ready.",
                        confirmLabel = "Open website",
                        onConfirm = {
                            showForgotDialog = false
                            Links.open(this, AppConstants.IA_PASSWORD_RECOVERY_WEBSITE)
                        },
                        onDismiss = { showForgotDialog = false }
                    )
                }
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    @Composable
    private fun LoginScreen() {
        var password by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        var attempts by remember { mutableIntStateOf(0) }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

        fun submit() {
            if (Authentication.validatePassword(prefConfig.appPassword, password)) {
                goHome()
            } else {
                attempts++
                password = ""
                error = if (attempts >= 3) "Incorrect password. Forgot it? Use the link below." else "Incorrect password. Try again."
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(Spacing.xxl))
            Image(painter = painterResource(R.drawable.ia_shield), contentDescription = null, modifier = Modifier.height(132.dp))
            Spacer(Modifier.height(Spacing.xl))
            Text("Welcome back", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Enter your password to open ${AppConstants.APP_NAME}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.xs)
            )
            Spacer(Modifier.height(Spacing.xl))
            Column(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                PasswordField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = "Password",
                    error = error,
                    onImeAction = ::submit,
                    modifier = Modifier.focusRequester(focus)
                )
                Spacer(Modifier.height(Spacing.md))
                Button(onClick = ::submit, enabled = password.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Unlock")
                }
                TextButton(onClick = { showForgotDialog = true }, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.sm)) {
                    Text("Forgot password?")
                }
            }
        }
    }
}
