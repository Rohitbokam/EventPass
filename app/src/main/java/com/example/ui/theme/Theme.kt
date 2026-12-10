package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = EditorialBlack,
    onPrimary = PureWhite,
    primaryContainer = EditorialGray100,
    onPrimaryContainer = EditorialBlack,
    secondary = EditorialGray500,
    onSecondary = PureWhite,
    secondaryContainer = EditorialGray50,
    onSecondaryContainer = EditorialBlack,
    tertiary = AccentEmerald,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = EditorialBlack,
    surface = PureWhite,
    onSurface = EditorialBlack,
    surfaceVariant = EditorialGray50,
    onSurfaceVariant = EditorialGray500,
    outline = EditorialGray200,
    outlineVariant = EditorialGray100,
    error = AlertRed,
    onError = PureWhite,
    errorContainer = AlertRedLight,
    onErrorContainer = AlertRed
)

private val DarkColorScheme = lightColorScheme(
    primary = EditorialBlack,
    onPrimary = PureWhite,
    background = PureWhite,
    onBackground = EditorialBlack,
    surface = PureWhite,
    onSurface = EditorialBlack,
    surfaceVariant = EditorialGray50,
    onSurfaceVariant = EditorialGray500,
    outline = EditorialGray200
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}


