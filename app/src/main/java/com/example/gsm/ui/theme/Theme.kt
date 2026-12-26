package com.example.gsm.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = GsmBlueDark,
    onPrimary = Color.White,
    primaryContainer = GsmBlue.copy(alpha = 0.24f),
    onPrimaryContainer = Color(0xFFBFDBFE),
    background = DarkGroupedBg,
    onBackground = DarkLabelPrimary,
    surface = DarkSurface,
    onSurface = DarkLabelPrimary,
    surfaceVariant = DarkElevatedSurface,
    onSurfaceVariant = DarkLabelSecondary,
    outline = DarkSeparator,
    outlineVariant = DarkSeparator,
    error = GsmRedText
)

private val LightColorScheme = lightColorScheme(
    primary = GsmBlue,
    onPrimary = Color.White,
    primaryContainer = GsmBlueTint,
    onPrimaryContainer = GsmBlue,
    background = AppleGroupedBg,
    onBackground = AppleLabelPrimary,
    surface = AppleSurface,
    onSurface = AppleLabelPrimary,
    surfaceVariant = AppleFill,
    onSurfaceVariant = AppleLabelSecondary,
    outline = AppleSeparator,
    outlineVariant = AppleSeparator,
    error = GsmRedText
)

// darkTheme desactivado por defecto hasta migrar las pantallas que aún usan Color.White directo
@Composable
fun GSMTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GsmShapes,
        content = content
    )
}
