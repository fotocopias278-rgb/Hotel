package com.hotel.manager.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val Navy = Color(0xFF14425F)
private val NavyLight = Color(0xFF9CCBE8)
private val Gold = Color(0xFF9C6B1F)
private val GoldLight = Color(0xFFF2C572)
private val Teal = Color(0xFF2F6D63)
private val TealLight = Color(0xFF9BD9CD)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE6F5),
    onPrimaryContainer = Color(0xFF00131F),
    secondary = Gold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0AE),
    onSecondaryContainer = Color(0xFF2A1800),
    tertiary = Teal,
    onTertiary = Color.White,
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFF8FAFC)
)

private val DarkColors = darkColorScheme(
    primary = NavyLight,
    onPrimary = Color(0xFF00344E),
    primaryContainer = Color(0xFF004C6E),
    onPrimaryContainer = Color(0xFFCFE6F5),
    secondary = GoldLight,
    onSecondary = Color(0xFF432C00),
    secondaryContainer = Color(0xFF5F4100),
    onSecondaryContainer = Color(0xFFFFE0AE),
    tertiary = TealLight,
    onTertiary = Color(0xFF00382F)
)

@Composable
fun HotelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
