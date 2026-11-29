package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

private val PopArtColorScheme = lightColorScheme(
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

val PopArtShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun PopArtTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PopArtColorScheme,
        typography = PopArtTypography,
        shapes = PopArtShapes,
        content = content
    )
}

@Composable
fun Sub0Theme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    PopArtTheme(content = content)
}
