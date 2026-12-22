package com.christmaskiwi.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = EvergreenLight,
    onPrimary = DarkForest,
    secondary = Cranberry,
    onSecondary = Cream,
    tertiary = Kiwi,
    onTertiary = DarkForest,
    background = DarkForest,
    onBackground = Cream,
    surface = DarkSurface,
    onSurface = Cream,
    surfaceVariant = Color(0xFF34463E),
    onSurfaceVariant = EvergreenLight,
    outline = EvergreenLight,
    secondaryContainer = LavenderDark,
    onSecondaryContainer = Color(0xFFF4EAFB)
)

private val LightColorScheme = lightColorScheme(
    primary = Evergreen,
    onPrimary = Cream,
    secondary = Cranberry,
    onSecondary = Cream,
    tertiary = Gold,
    onTertiary = Ink,
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9E3D5),
    onSurfaceVariant = Color(0xFF4A5149),
    outline = Color(0xFF74796F),
    secondaryContainer = LavenderTint,
    onSecondaryContainer = Color(0xFF33283D)
)

@Composable
fun ChristmasKiwiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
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
        content = content
    )
}
