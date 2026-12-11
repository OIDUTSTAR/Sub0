package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemeMode

@Immutable
data class PopColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val inkMuted: Color,
    val border: Color,
    val shadow: Color,
    val dot: Color,
    val ribbonBg: Color,
    val ribbonText: Color,
    val ribbonBorder: Color,
    val errorText: Color,
    val errorContainer: Color,
    val infoAccent: Color
)

val PopLightColors = PopColors(
    isDark = false,
    canvas = PopCream,
    surface = PopWhite,
    surfaceMuted = PopCreamMuted,
    ink = PopBlack,
    inkMuted = PopBlack.copy(alpha = 0.72f),
    border = PopBlack,
    shadow = PopBlack,
    dot = PopBlack.copy(alpha = 0.16f),
    ribbonBg = PopBlack,
    ribbonText = PopYellow,
    ribbonBorder = PopBlack,
    errorText = PopDangerRed,
    errorContainer = CrimsonContainer,
    infoAccent = PopBlue
)

val PopDarkColors = PopColors(
    isDark = true,
    canvas = CarbonCanvas,
    surface = CarbonSurface,
    surfaceMuted = CarbonSurfaceMuted,
    ink = CarbonInk,
    inkMuted = CarbonInk.copy(alpha = 0.72f),
    border = CarbonBorder,
    shadow = CarbonShadow,
    dot = CarbonInk.copy(alpha = 0.12f),
    ribbonBg = CarbonRibbonBg,
    ribbonText = PopYellow,
    ribbonBorder = PopYellow,
    errorText = CarbonErrorText,
    errorContainer = CarbonErrorContainer,
    infoAccent = PopCyan
)

val LocalPopColors = staticCompositionLocalOf { PopLightColors }

object PopTheme {
    val colors: PopColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPopColors.current
}

private val PopArtLightColorScheme = lightColorScheme(
    primary = PopYellow,
    onPrimary = PopBlack,
    primaryContainer = PopOrange,
    onPrimaryContainer = PopBlack,
    secondary = PopCyan,
    onSecondary = PopBlack,
    secondaryContainer = PopTeal,
    onSecondaryContainer = PopBlack,
    tertiary = PopLime,
    onTertiary = PopBlack,
    tertiaryContainer = PopPink,
    onTertiaryContainer = PopBlack,
    background = PopCream,
    onBackground = PopBlack,
    surface = PopWhite,
    onSurface = PopBlack,
    surfaceVariant = PopCreamMuted,
    onSurfaceVariant = PopBlack.copy(alpha = 0.78f),
    surfaceContainerLowest = PopCream,
    surfaceContainerLow = PopWhite,
    surfaceContainer = PopCreamMuted,
    surfaceContainerHigh = PopCreamMuted,
    surfaceContainerHighest = PopCreamMuted,
    outline = PopBlack,
    outlineVariant = PopBlack,
    error = PopPink,
    onError = PopBlack,
    errorContainer = CrimsonContainer,
    onErrorContainer = PopBlack
)

private val PopArtDarkColorScheme = darkColorScheme(
    primary = PopYellow,
    onPrimary = PopBlack,
    primaryContainer = PopOrange,
    onPrimaryContainer = PopBlack,
    secondary = PopCyan,
    onSecondary = PopBlack,
    secondaryContainer = PopTeal,
    onSecondaryContainer = PopBlack,
    tertiary = PopLime,
    onTertiary = PopBlack,
    tertiaryContainer = PopPink,
    onTertiaryContainer = PopBlack,
    background = CarbonCanvas,
    onBackground = CarbonInk,
    surface = CarbonSurface,
    onSurface = CarbonInk,
    surfaceVariant = CarbonSurfaceMuted,
    onSurfaceVariant = CarbonInk.copy(alpha = 0.78f),
    surfaceContainerLowest = CarbonCanvas,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonSurfaceMuted,
    surfaceContainerHigh = CarbonSurfaceMuted,
    surfaceContainerHighest = CarbonSurfaceMuted,
    outline = CarbonBorder,
    outlineVariant = CarbonShadow,
    error = PopPink,
    onError = PopBlack,
    errorContainer = CarbonErrorContainer,
    onErrorContainer = CarbonInk
)

val PopArtShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun PopArtTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val popColors = if (isDark) PopDarkColors else PopLightColors
    val colorScheme = if (isDark) PopArtDarkColorScheme else PopArtLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivityOrNull()
            val window = activity?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalPopColors provides popColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PopArtTypography,
            shapes = PopArtShapes,
            content = content
        )
    }
}

@Composable
fun Sub0Theme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    PopArtTheme(themeMode = themeMode, content = content)
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}
