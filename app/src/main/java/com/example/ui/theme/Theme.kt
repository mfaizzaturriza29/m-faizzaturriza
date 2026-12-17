package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PopCrimsonPrimary,
    onPrimary = OnPopCrimsonPrimary,
    primaryContainer = PopBubblegumContainer,
    onPrimaryContainer = OnPopBubblegumContainer,
    secondary = PopCobaltSecondary,
    onSecondary = OnPopCobaltSecondary,
    secondaryContainer = PopCyanContainer,
    onSecondaryContainer = OnPopCyanContainer,
    tertiary = PopSunburstTertiary,
    onTertiary = OnPopSunburstTertiary,
    tertiaryContainer = PopCanaryContainer,
    onTertiaryContainer = OnPopCanaryContainer,
    background = ComicCreamBackground,
    onBackground = ComicInkBlack,
    surface = CrispPanelSurface,
    onSurface = ComicInkBlack,
    surfaceVariant = PopNewsprintVariant,
    onSurfaceVariant = ComicCharcoalInk,
    outline = ComicInkOutline,
    outlineVariant = ComicSoftOutline,
    error = ErrorRed,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPopRosePrimary,
    onPrimary = DarkOnPopRosePrimary,
    primaryContainer = DarkPopRoseContainer,
    onPrimaryContainer = DarkOnPopRoseContainer,
    secondary = DarkPopCyanSecondary,
    onSecondary = DarkOnPopCyanSecondary,
    secondaryContainer = DarkPopCyanContainer,
    onSecondaryContainer = DarkOnPopCyanContainer,
    tertiary = DarkPopCanaryTertiary,
    onTertiary = DarkOnPopCanaryTertiary,
    tertiaryContainer = DarkPopCanaryContainer,
    onTertiaryContainer = DarkOnPopCanaryContainer,
    background = DarkComicBackground,
    onBackground = DarkCreamInk,
    surface = DarkComicSurface,
    onSurface = DarkCreamInk,
    surfaceVariant = DarkComicSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkComicOutline,
    outlineVariant = DarkComicSoftOutline,
    error = ErrorRed,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

val LonBarohShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun LonBarohTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LonBarohTypography,
        shapes = LonBarohShapes,
        content = content
    )
}
