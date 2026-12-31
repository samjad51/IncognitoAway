package com.smajenterprise.incognitoaway.core.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.smajenterprise.incognitoaway.R
import com.smajenterprise.incognitoaway.core.model.ThemeMode
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences

/** The light/dark choice. Held in memory as well as saved, so every open screen changes at once. */
object ThemeSetting {
    private var loaded by mutableStateOf<ThemeMode?>(null)

    fun get(context: Context): ThemeMode = loaded ?: AppPreferences(context.applicationContext).themeMode

    fun set(context: Context, mode: ThemeMode) {
        AppPreferences(context.applicationContext).themeMode = mode
        loaded = mode
    }

    @Composable
    fun isDark(): Boolean = when (get(LocalContext.current)) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    /** For Android's own dialogs, which otherwise follow the system setting instead of this one. */
    fun dialogContext(context: Context): Context {
        val night = when (get(context)) {
            ThemeMode.SYSTEM -> return context
            ThemeMode.LIGHT -> Configuration.UI_MODE_NIGHT_NO
            ThemeMode.DARK -> Configuration.UI_MODE_NIGHT_YES
        }
        val config = Configuration().apply {
            fontScale = 0f // leave the user's text size alone
            uiMode = night
        }
        return ContextThemeWrapper(context, R.style.AppTheme).apply { applyOverrideConfiguration(config) }
    }
}
