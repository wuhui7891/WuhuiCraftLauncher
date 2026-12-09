package com.wuhui.wcl.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.wuhui.wcl.data.SettingsRepository

private val LightColors = lightColorScheme(
    primary = AccentLight,
    onPrimary = PureWhite,
    primaryContainer = Graphite,
    onPrimaryContainer = PureWhite,
    secondary = Ash,
    onSecondary = PureWhite,
    secondaryContainer = Smoke,
    onSecondaryContainer = Ink,
    background = PureWhite,
    onBackground = Ink,
    surface = PureWhite,
    onSurface = Ink,
    surfaceVariant = Smoke,
    onSurfaceVariant = Graphite,
    outline = Silver,
    error = androidx.compose.ui.graphics.Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = PureBlack,
    primaryContainer = Graphite,
    onPrimaryContainer = PureWhite,
    secondary = Mist,
    onSecondary = PureBlack,
    secondaryContainer = Charcoal,
    onSecondaryContainer = PureWhite,
    background = PureBlack,
    onBackground = PureWhite,
    surface = Ink,
    onSurface = PureWhite,
    surfaceVariant = Charcoal,
    onSurfaceVariant = Mist,
    outline = Ash,
    error = androidx.compose.ui.graphics.Color(0xFFF2B8B5),
)

@Composable
fun WclTheme(
    content: @Composable () -> Unit,
) {
    val darkTheme = when (AppState.theme) {
        SettingsRepository.Theme.SYSTEM -> isSystemInDarkTheme()
        SettingsRepository.Theme.LIGHT -> false
        SettingsRepository.Theme.DARK -> true
    }
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content,
    )
}
