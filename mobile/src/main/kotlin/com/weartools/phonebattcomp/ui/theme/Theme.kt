package com.weartools.phonebattcomp.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Matched 1:1 with Phone Battery Complication Wear OS app palette (wear/.../theme/Color.kt)
private val darkScheme = darkColorScheme(
    primary = Color(0xFFAEF5FF),
    onPrimary = Color(0xFF133D41),
    primaryContainer = Color(0xFF225257),
    onPrimaryContainer = Color(0xFFAEF5FF),
    secondary = Color(0xFFCFEBEF),
    onSecondary = Color(0xFF1C3437),
    secondaryContainer = Color(0xFF324B4E),
    onSecondaryContainer = Color(0xFFCDE7EB),
    tertiary = Color(0xFFCFEBEF),
    onTertiary = Color(0xFF1C3437),
    tertiaryContainer = Color(0xFF324B4E),
    onTertiaryContainer = Color(0xFFCDE7EB),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF410E0B),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF0E1415),
    onBackground = Color(0xFFDEE4E4),
    surface = Color(0xFF0E1415),
    onSurface = Color(0xFFDEE4E4),
    surfaceVariant = Color(0xFF252B2C),
    onSurfaceVariant = Color(0xFFBEC8C9),
    outline = Color(0xFF899294),
    outlineVariant = Color(0xFF545F62),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFF0E1415),
    surfaceBright = Color(0xFF343A3B),
    surfaceContainerLowest = Color(0xFF090F10),
    surfaceContainerLow = Color(0xFF161D1D),
    surfaceContainer = Color(0xFF1A2121),
    surfaceContainerHigh = Color(0xFF252B2C),
    surfaceContainerHighest = Color(0xFF2F3637),
)

// Light mode counterpart derived from the same Wear OS icy cyan-teal hue
private val lightScheme = lightColorScheme(
    primary = Color(0xFF006874),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFAEF5FF),
    onPrimaryContainer = Color(0xFF133D41),
    secondary = Color(0xFF4A6266),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE7EB),
    onSecondaryContainer = Color(0xFF1C3437),
    tertiary = Color(0xFF4A6266),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCDE7EB),
    onTertiaryContainer = Color(0xFF1C3437),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF5FAFA),
    onBackground = Color(0xFF161D1D),
    surface = Color(0xFFF5FAFA),
    onSurface = Color(0xFF161D1D),
    surfaceVariant = Color(0xFFDBE4E5),
    onSurfaceVariant = Color(0xFF3F4849),
    outline = Color(0xFF6F797A),
    outlineVariant = Color(0xFFBEC8C9),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFFD5DBDB),
    surfaceBright = Color(0xFFF5FAFA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F5),
    surfaceContainer = Color(0xFFE9EFEF),
    surfaceContainerHigh = Color(0xFFE3E9EA),
    surfaceContainerHighest = Color(0xFFDDE4E4),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkScheme else lightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
