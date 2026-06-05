package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TealAccent = Color(0xFF00BFA5)
private val LightTeal = Color(0xFF00897B)

private val DarkColorScheme = darkColorScheme(
    primary = TealAccent,
    secondary = Color(0xFF80CBC4),
    tertiary = Color(0xFF26A69A),
    background = Color(0xFF121212),
    surface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFF2C2C2C),
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = Color(0xFFE3E3E3),
    onSurface = Color(0xFFF0F0F0)
)

private val AmoledColorScheme = darkColorScheme(
    primary = TealAccent,
    secondary = Color(0xFF00E676),
    tertiary = Color(0xFF1DE9B6),
    background = Color(0xFF000000),
    surface = Color(0xFF121212),
    surfaceVariant = Color(0xFF1E1E1E),
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightTeal,
    secondary = Color(0xFF004D40),
    tertiary = Color(0xFF00796B),
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F0F0),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1A1A1A),
    onSurface = Color(0xFF1A1A1A)
)

@Composable
fun MyApplicationTheme(
    themeStyle: String = "AMOLED",
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeStyle) {
        "AMOLED" -> AmoledColorScheme
        "Dark" -> DarkColorScheme
        "Light" -> LightColorScheme
        else -> {
            if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
