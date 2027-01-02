package com.smajenterprise.incognitoaway.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.lifecycleScope
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import kotlinx.coroutines.launch

/**
 * Base class for app screens. Gives every screen the settings, and a snackbar for short confirmations, so
 * feedback appears in context instead of as a toast.
 */
abstract class ScreenActivity : ComponentActivity() {
    protected val prefs by lazy { AppPreferences(applicationContext) }
    val snackbarHostState = SnackbarHostState()

    fun showMessage(message: String, long: Boolean = false) {
        lifecycleScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short
            )
        }
    }
}
