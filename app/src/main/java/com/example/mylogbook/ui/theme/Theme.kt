package com.example.mylogbook.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// Our own blue-on-dark look, used when wallpaper colours are off or not supported (Android 11 and older).
private val DarkColorScheme = darkColorScheme(
    primary = SkyBlueText,
    onPrimary = DarkBlueText,
    primaryContainer = DeepOceanBanner,
    onPrimaryContainer = androidx.compose.ui.graphics.Color.White,
    secondary = SkyBlueText,
    secondaryContainer = SlateGrayCard,
    tertiary = SkyBlueText,
    tertiaryContainer = SlateGrayCard,
    background = MidnightBlack,
    surface = CharcoalSurface,
    surfaceVariant = SlateGrayCard
)

private val LightColorScheme = lightColorScheme(
    primary = DeepOceanBanner,
    primaryContainer = SkyBlueText,
    onPrimaryContainer = DarkBlueText,
    secondary = DeepOceanBanner,
    secondaryContainer = LightCard,
    background = LightSurface,
    surface = LightSurface,
    surfaceVariant = LightCard
)

/** Material 3 Expressive: rounder, softer corners on cards, buttons and sheets. */
private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** True when the phone can supply wallpaper-based colours (Android 12+). */
val dynamicColorSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun BimanFlightLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** Use the phone's wallpaper colours (Android 12+); Settings → Appearance. */
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && dynamicColorSupported -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    // Expressive theme: springier motion everywhere that uses the theme's motion scheme.
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ExpressiveShapes,
        typography = Typography,
        content = content
    )
}
