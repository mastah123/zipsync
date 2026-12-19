package com.zipsync.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.zipsync.app.model.ThemeMode

/** The MochiManager palette: cream and white with lavender in light mode, deep purple-black in dark mode. */
@Composable
fun ZipSyncTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = mode.isDark(isSystemInDarkTheme())
    MaterialTheme(colorScheme = if (dark) Palette.dark else Palette.light, content = content)
}

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = mode.isDark(isSystemInDarkTheme())

private object Palette {
    val dark: ColorScheme = darkColorScheme(
        primary = Color(0xFFB7A6F5),
        onPrimary = Color(0xFF2A2050),
        primaryContainer = Color(0xFF3F3856),
        onPrimaryContainer = Color(0xFFEDE8FA),
        secondary = Color(0xFFA9A0C9),
        onSecondary = Color(0xFF2A2538),
        secondaryContainer = Color(0xFF3A3450),
        onSecondaryContainer = Color(0xFFEDE8FA),
        tertiary = Color(0xFFE7A1C0),
        onTertiary = Color(0xFF3A1A2B),
        background = Color(0xFF16131F),
        onBackground = Color(0xFFEDE8FA),
        surface = Color(0xFF16131F),
        onSurface = Color(0xFFEDE8FA),
        surfaceVariant = Color(0xFF2A2538),
        onSurfaceVariant = Color(0xFFB5ADCB),
        surfaceDim = Color(0xFF110F18),
        surfaceBright = Color(0xFF3A3450),
        surfaceContainerLowest = Color(0xFF110F18),
        surfaceContainerLow = Color(0xFF1B1726),
        surfaceContainer = Color(0xFF211D2E),
        surfaceContainerHigh = Color(0xFF2A2538),
        surfaceContainerHighest = Color(0xFF342E45),
        outline = Color(0xFF7D7595),
        outlineVariant = Color(0xFF3A3450),
    )

    val light: ColorScheme = lightColorScheme(
        primary = Color(0xFF8E7BE6),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE6DFFA),
        onPrimaryContainer = Color(0xFF3A3150),
        secondary = Color(0xFF7A6AA8),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE9E2F5),
        onSecondaryContainer = Color(0xFF3A3150),
        tertiary = Color(0xFFE98DB3),
        onTertiary = Color(0xFF3A3150),
        background = Color(0xFFFFF8F0),
        onBackground = Color(0xFF3A3150),
        surface = Color(0xFFFFF8F0),
        onSurface = Color(0xFF3A3150),
        surfaceVariant = Color(0xFFF1EBFA),
        onSurfaceVariant = Color(0xFF6A6180),
        surfaceDim = Color(0xFFEFE7DC),
        surfaceBright = Color(0xFFFFF8F0),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFFFCF7),
        surfaceContainer = Color(0xFFFBF5EE),
        surfaceContainerHigh = Color.White,
        surfaceContainerHighest = Color(0xFFF3EEFB),
        outline = Color(0xFFB9B0CF),
        outlineVariant = Color(0xFFE9E2F5),
    )
}
