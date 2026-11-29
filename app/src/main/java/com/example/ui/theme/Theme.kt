package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MadaDarkColorScheme = darkColorScheme(
    primary = MadaBlueBright,
    onPrimary = MadaWhite,
    primaryContainer = MadaBlueDeepContainer,
    onPrimaryContainer = MadaBlueIce,
    secondary = MadaBlue,
    onSecondary = MadaWhite,
    secondaryContainer = MadaSlateDark,
    onSecondaryContainer = MadaWhite,
    tertiary = CreatorGold,
    onTertiary = MadaBlack,
    background = MadaBlack,
    onBackground = MadaWhite,
    surface = MadaCarbon,
    onSurface = MadaWhite,
    surfaceVariant = MadaSlateDark,
    onSurfaceVariant = MadaTextMutedDark,
    outline = MadaOutlineDark,
    outlineVariant = MadaOutlineDark.copy(alpha = 0.6f),
    error = MadaErrorRed,
    onError = MadaWhite
)

private val MadaLightColorScheme = lightColorScheme(
    primary = MadaBlue,
    onPrimary = MadaWhite,
    primaryContainer = MadaBlueIce,
    onPrimaryContainer = MadaBlueDark,
    secondary = MadaObsidian,
    onSecondary = MadaWhite,
    secondaryContainer = MadaSurfaceVariantLight,
    onSecondaryContainer = MadaObsidian,
    tertiary = CreatorGold,
    onTertiary = MadaBlack,
    background = MadaAlabaster,
    onBackground = MadaObsidian,
    surface = MadaWhite,
    onSurface = MadaObsidian,
    surfaceVariant = MadaSurfaceVariantLight,
    onSurfaceVariant = MadaTextMutedLight,
    outline = MadaOutlineLight,
    outlineVariant = MadaOutlineLight.copy(alpha = 0.7f),
    error = MadaErrorRed,
    onError = MadaWhite
)

val MadaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MadaSocialTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MadaDarkColorScheme else MadaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MadaShapes,
        content = content
    )
}
