package com.smajenterprise.incognitoaway.core.model

/** Light or dark colours. */
enum class ThemeMode(val title: String) {
    /** Follows Android's own dark theme setting. */
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}
