package com.malayalam.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.malayalam.launcher.model.LauncherThemeOption

data class LauncherPalette(
    val background: Color,
    val cardSurface: Color,
    val heroCardSurface: Color,
    val heroWeatherSurface: Color,
    val pillSurface: Color,
    val accent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val isDark: Boolean
)

val WarmCreamPalette = LauncherPalette(
    background = Color(0xFFF7F3E8),
    cardSurface = Color(0xFFECE7D9),
    heroCardSurface = Color(0xFFF1E3CF),
    heroWeatherSurface = Color(0xFFE9D8C0),
    pillSurface = Color(0xFFE5DFD0),
    accent = Color(0xFFD4942A),
    accentSoft = Color(0x33D4942A),
    textPrimary = Color(0xFF1F1D18),
    textSecondary = Color(0xFF6B6559),
    divider = Color(0xFFD5CEBE),
    badgeBg = Color(0xFFC87D1A),
    badgeText = Color(0xFFFFFFFF),
    isDark = false
)

val SageMistPalette = LauncherPalette(
    background = Color(0xFFEEF4EE),
    cardSurface = Color(0xFFDFECE0),
    heroCardSurface = Color(0xFFD6E8D8),
    heroWeatherSurface = Color(0xFFC8DEC9),
    pillSurface = Color(0xFFD4E3D5),
    accent = Color(0xFF2E7D52),
    accentSoft = Color(0x332E7D52),
    textPrimary = Color(0xFF16241B),
    textSecondary = Color(0xFF526658),
    divider = Color(0xFFC0D4C2),
    badgeBg = Color(0xFF256B45),
    badgeText = Color(0xFFFFFFFF),
    isDark = false
)

val OceanBreezePalette = LauncherPalette(
    background = Color(0xFFEDF3F8),
    cardSurface = Color(0xFFDEE9F2),
    heroCardSurface = Color(0xFFD4E3F0),
    heroWeatherSurface = Color(0xFFC4D8EA),
    pillSurface = Color(0xFFD2E0EC),
    accent = Color(0xFF2469A8),
    accentSoft = Color(0x332469A8),
    textPrimary = Color(0xFF15202B),
    textSecondary = Color(0xFF516375),
    divider = Color(0xFFBDD0E0),
    badgeBg = Color(0xFF1D5A92),
    badgeText = Color(0xFFFFFFFF),
    isDark = false
)

val LavenderDuskPalette = LauncherPalette(
    background = Color(0xFFF4F0F8),
    cardSurface = Color(0xFFE7DFF0),
    heroCardSurface = Color(0xFFDFD4EC),
    heroWeatherSurface = Color(0xFFD3C5E4),
    pillSurface = Color(0xFFDDD3E8),
    accent = Color(0xFF6E47B8),
    accentSoft = Color(0x336E47B8),
    textPrimary = Color(0xFF20182B),
    textSecondary = Color(0xFF625673),
    divider = Color(0xFFCCC0DA),
    badgeBg = Color(0xFF5E39A3),
    badgeText = Color(0xFFFFFFFF),
    isDark = false
)

val MidnightDarkPalette = LauncherPalette(
    background = Color(0xFF121316),
    cardSurface = Color(0xFF1D1F24),
    heroCardSurface = Color(0xFF25231F),
    heroWeatherSurface = Color(0xFF302C25),
    pillSurface = Color(0xFF2A2D34),
    accent = Color(0xFFE5A93C),
    accentSoft = Color(0x33E5A93C),
    textPrimary = Color(0xFFF2EFE9),
    textSecondary = Color(0xFFA6A095),
    divider = Color(0xFF32353E),
    badgeBg = Color(0xFFE5A93C),
    badgeText = Color(0xFF181612),
    isDark = true
)

val LocalLauncherPalette = staticCompositionLocalOf { WarmCreamPalette }

fun paletteForTheme(option: LauncherThemeOption): LauncherPalette {
    return when (option) {
        LauncherThemeOption.WARM_CREAM -> WarmCreamPalette
        LauncherThemeOption.SAGE_MIST -> SageMistPalette
        LauncherThemeOption.OCEAN_BREEZE -> OceanBreezePalette
        LauncherThemeOption.LAVENDER_DUSK -> LavenderDuskPalette
        LauncherThemeOption.MIDNIGHT_DARK -> MidnightDarkPalette
    }
}

@Composable
fun MalayalamLauncherTheme(
    themeOption: LauncherThemeOption = LauncherThemeOption.WARM_CREAM,
    content: @Composable () -> Unit
) {
    val palette = paletteForTheme(themeOption)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.cardSurface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.cardSurface,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalLauncherPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
