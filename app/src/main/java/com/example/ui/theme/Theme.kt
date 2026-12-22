package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BaisiLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = PureWhite,
    primaryContainer = SkyContainer,
    onPrimaryContainer = NavyPrimary,
    secondary = SkyPrimary,
    onSecondary = PureWhite,
    secondaryContainer = ColorTokens.SkyTint,
    onSecondaryContainer = NavyContainer,
    tertiary = VerifiedGreen,
    onTertiary = PureWhite,
    tertiaryContainer = VerifiedGreenBg,
    onTertiaryContainer = VerifiedGreen,
    background = IceBackground,
    onBackground = TextPrimary,
    surface = PureWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceLow,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceOutline,
    outlineVariant = SkySoftBorder,
    error = RejectedRed,
    onError = PureWhite,
    errorContainer = RejectedRedBg,
    onErrorContainer = RejectedRed
)

private val BaisiDarkColorScheme = darkColorScheme(
    primary = SkyBright,
    onPrimary = NavyDeep,
    primaryContainer = NavyContainer,
    onPrimaryContainer = PureWhite,
    secondary = SkyPrimary,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = SkyContainer,
    tertiary = VerifiedGreen,
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = NavyMuted,
    error = RejectedRed,
    onError = PureWhite,
    errorContainer = RejectedRedBg,
    onErrorContainer = RejectedRed
)

private object ColorTokens {
    val SkyTint = SkyContainer
}

val BaisiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BaisiTeacherConnectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isHindi: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BaisiDarkColorScheme else BaisiLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(isHindi = isHindi),
        shapes = BaisiShapes,
        content = content
    )
}
