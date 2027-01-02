package com.smajenterprise.incognitoaway.core.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.smajenterprise.incognitoaway.R

// Colours come from the logo: a purple shield with a cyan edge on charcoal. Surfaces are neutral so that
// colour is left for actions and status.

private val LightColors = lightColorScheme(
    primary = Color(0xFF7B2D9E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF1E0F8),
    onPrimaryContainer = Color(0xFF3B0A52),
    secondary = Color(0xFF625C67),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBDCF2),
    onSecondaryContainer = Color(0xFF3B0A52),
    tertiary = Color(0xFF00687C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC9F3FD),
    onTertiaryContainer = Color(0xFF001F27),
    error = Color(0xFFB3202A),
    errorContainer = Color(0xFFFFE0DE),
    onErrorContainer = Color(0xFF410006),
    background = Color(0xFFF4F3F6),
    onBackground = Color(0xFF1F1D22),
    surface = Color(0xFFF4F3F6),
    onSurface = Color(0xFF1F1D22),
    surfaceVariant = Color(0xFFE6E4E9),
    onSurfaceVariant = Color(0xFF5B5760),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White, // cards
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White, // dialogs
    surfaceContainerHighest = Color(0xFFE6E4E9),
    outline = Color(0xFF7C7782),
    outlineVariant = Color(0xFFDDDAE1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFDFA9F7),
    onPrimary = Color(0xFF45085F),
    primaryContainer = Color(0xFF54246B),
    onPrimaryContainer = Color(0xFFF6DEFF),
    secondary = Color(0xFFCCC5D1),
    onSecondary = Color(0xFF332F37),
    secondaryContainer = Color(0xFF4A2A5A),
    onSecondaryContainer = Color(0xFFF6DEFF),
    tertiary = Color(0xFF6BDCF5),
    onTertiary = Color(0xFF003641),
    tertiaryContainer = Color(0xFF004E5E),
    onTertiaryContainer = Color(0xFFC9F3FD),
    error = Color(0xFFFFB3AF),
    errorContainer = Color(0xFF7A1019),
    onErrorContainer = Color(0xFFFFE0DE),
    background = Color(0xFF161518),
    onBackground = Color(0xFFE9E6EB),
    surface = Color(0xFF161518),
    onSurface = Color(0xFFE9E6EB),
    surfaceVariant = Color(0xFF3B393F),
    onSurfaceVariant = Color(0xFFB9B4BE),
    surfaceContainerLowest = Color(0xFF111013),
    surfaceContainerLow = Color(0xFF222024),
    surfaceContainer = Color(0xFF222024),
    surfaceContainerHigh = Color(0xFF2B292E),
    surfaceContainerHighest = Color(0xFF3B393F),
    outline = Color(0xFF8E8894),
    outlineVariant = Color(0xFF3B393F),
)

/** Full-colour screens you pass through on the way in or out: login, setup and the app block screen. */
private val BrandColors = DarkColors.copy(
    primary = Color(0xFF00D5FF),
    onPrimary = Color(0xFF00323D),
    primaryContainer = Color(0xFF5E3377),
    onPrimaryContainer = Color(0xFF8DEBFF),
    background = Color(0xFF3A164F),
    onBackground = Color.White,
    surface = Color(0xFF3A164F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF5E3377),
    onSurfaceVariant = Color(0xFFDCCAE6),
    surfaceContainerLow = Color(0xFF4A2261),
    surfaceContainer = Color(0xFF4A2261),
    surfaceContainerHigh = Color(0xFF4A2261),
    surfaceContainerHighest = Color(0xFF5E3377),
    outline = Color(0xFFAE90BE),
    outlineVariant = Color(0xFF6E4786),
)

/**
 * Semantic colours for protection status. [container], [onContainer] and [accent] are for small elements;
 * [hero] is the dark panel at the top of a screen and [edge] the shield outline drawn on it.
 */
@Immutable
data class ToneColors(val container: Color, val onContainer: Color, val accent: Color, val hero: Color, val edge: Color)

@Immutable
data class StatusColors(
    val good: ToneColors,
    val warning: ToneColors,
    val critical: ToneColors,
    val neutral: ToneColors
)

private val GoodHero = Color(0xFF451B5E)
private val GoodEdge = Color(0xFF00D5FF)
private val WarningHero = Color(0xFF3F3222)
private val WarningEdge = Color(0xFFFFC04D)
private val CriticalHero = Color(0xFF5C1420)
private val CriticalEdge = Color(0xFFFF8F8A)
private val NeutralHero = Color(0xFF3C3A40)
private val NeutralEdge = Color(0xFFBDB7C4)

private val LightStatusColors = StatusColors(
    good = ToneColors(Color(0xFFD5F2DD), Color(0xFF00391A), Color(0xFF1B7440), GoodHero, GoodEdge),
    warning = ToneColors(Color(0xFFFFEBC2), Color(0xFF3D2A00), Color(0xFF855800), WarningHero, WarningEdge),
    critical = ToneColors(Color(0xFFFFE0DE), Color(0xFF410006), Color(0xFFB3202A), CriticalHero, CriticalEdge),
    neutral = ToneColors(Color(0xFFE6E4E9), Color(0xFF1F1D22), Color(0xFF625C67), NeutralHero, NeutralEdge)
)

private val DarkStatusColors = StatusColors(
    good = ToneColors(Color(0xFF12482A), Color(0xFFD5F2DD), Color(0xFF7DDB9A), GoodHero, GoodEdge),
    warning = ToneColors(Color(0xFF4C3809), Color(0xFFFFEBC2), Color(0xFFF5BE48), WarningHero, WarningEdge),
    critical = ToneColors(Color(0xFF66131C), Color(0xFFFFE0DE), Color(0xFFFFB3AF), CriticalHero, CriticalEdge),
    neutral = ToneColors(Color(0xFF3B393F), Color(0xFFE9E6EB), Color(0xFFB9B4BE), NeutralHero, NeutralEdge)
)

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

object AppTheme {
    val status: StatusColors
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/** Bricolage Grotesque, for titles only. Body text uses the phone's own font. Licence: assets/licenses. */
private val Display = FontFamily(
    Font(R.font.bricolage_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_bold, FontWeight.Bold)
)

private val AppTypography = Typography().let { base ->
    fun TextStyle.display(weight: FontWeight = FontWeight.Bold) =
        copy(fontFamily = Display, fontWeight = weight, letterSpacing = (-0.01).em)
    base.copy(
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.display(),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
        bodyLarge = base.bodyLarge.copy(letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(lineHeight = 20.sp, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

/** [brand] uses the logo's purple for the whole screen, whichever theme is chosen. */
@Composable
fun KeepItBlockedTheme(
    darkTheme: Boolean = ThemeSetting.isDark(),
    brand: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        brand -> BrandColors
        darkTheme -> DarkColors
        else -> LightColors
    }

    val dark = darkTheme || brand
    MatchWindow(dark, colorScheme.surface)

    CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatusColors else LightStatusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

/** The window and system bars follow Android's dark setting by default, which may differ from the app's. */
@Suppress("DEPRECATION") // bar colours: ignored from Android 15, where the bars are transparent
@Composable
private fun MatchWindow(darkTheme: Boolean, surface: Color) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    SideEffect {
        window.setBackgroundDrawable(ColorDrawable(surface.toArgb()))
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !darkTheme
        bars.isAppearanceLightNavigationBars = !darkTheme
        window.statusBarColor = surface.toArgb()
        // Before Android 8 the navigation buttons are always white, so they need a dark bar.
        window.navigationBarColor = if (darkTheme || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) surface.toArgb() else Color.Black.toArgb()
    }
}
