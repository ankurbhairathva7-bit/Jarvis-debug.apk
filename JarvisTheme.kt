package com.jarvis.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jarvis.assistant.data.JarvisThemeMode

data class JarvisPalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundAlt: Color,
    val surfaceGlass: Color,
    val surfaceBorder: Color,
    val accentCyan: Color,
    val accentBlue: Color,
    val accentViolet: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val danger: Color,
    val success: Color
)

private val DeepNavyPalette = JarvisPalette(
    isDark = true,
    background = Color(0xFF040712),
    backgroundAlt = Color(0xFF091229),
    surfaceGlass = Color(0x241B2A52),
    surfaceBorder = Color(0x3858A6FF),
    accentCyan = Color(0xFF00E5FF),
    accentBlue = Color(0xFF3B82F6),
    accentViolet = Color(0xFF8B5CF6),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    danger = Color(0xFFFB7185),
    success = Color(0xFF34D399)
)

private val PureDarkPalette = DeepNavyPalette.copy(
    background = Color(0xFF000000),
    backgroundAlt = Color(0xFF0B0F1A),
    surfaceGlass = Color(0x261A2238)
)

private val MidnightVioletPalette = DeepNavyPalette.copy(
    background = Color(0xFF070414),
    backgroundAlt = Color(0xFF140B2D),
    surfaceGlass = Color(0x2B281B54),
    surfaceBorder = Color(0x45A855F7),
    accentCyan = Color(0xFF38BDF8),
    accentBlue = Color(0xFF8B5CF6),
    accentViolet = Color(0xFFEC4899)
)

private val LightPalette = JarvisPalette(
    isDark = false,
    background = Color(0xFFF4F7FC),
    backgroundAlt = Color(0xFFE7EEF9),
    surfaceGlass = Color(0xD9FFFFFF),
    surfaceBorder = Color(0x333B82F6),
    accentCyan = Color(0xFF0284C7),
    accentBlue = Color(0xFF2563EB),
    accentViolet = Color(0xFF7C3AED),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    danger = Color(0xFFE11D48),
    success = Color(0xFF059669)
)

val LocalJarvisPalette = staticCompositionLocalOf { DeepNavyPalette }

@Composable
fun JarvisTheme(
    mode: JarvisThemeMode = JarvisThemeMode.DEEP_NAVY,
    content: @Composable () -> Unit
) {
    val palette = when (mode) {
        JarvisThemeMode.DEEP_NAVY -> DeepNavyPalette
        JarvisThemeMode.PURE_DARK -> PureDarkPalette
        JarvisThemeMode.MIDNIGHT_VIOLET -> MidnightVioletPalette
        JarvisThemeMode.LIGHT -> LightPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accentCyan,
            secondary = palette.accentViolet,
            tertiary = palette.accentBlue,
            background = palette.background,
            surface = palette.backgroundAlt,
            onPrimary = Color(0xFF030712),
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            secondary = palette.accentViolet,
            tertiary = palette.accentCyan,
            background = palette.background,
            surface = Color.White,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            error = palette.danger
        )
    }

    CompositionLocalProvider(LocalJarvisPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
