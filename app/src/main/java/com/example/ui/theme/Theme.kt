package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val ChronoDarkColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = ObsidianBg,
    primaryContainer = SignalAmberSoft,
    onPrimaryContainer = SignalAmberOnSoft,
    secondary = WarmSand,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = WarmSand,
    tertiary = SageMint,
    onTertiary = ObsidianBg,
    tertiaryContainer = SageMintContainer,
    onTertiaryContainer = SageMint,
    background = ObsidianBg,
    onBackground = WarmSand,
    surface = ObsidianSurface,
    onSurface = WarmSand,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = MutedPewter,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B303C),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF222630),
    error = CrispCoral,
    onError = ObsidianBg,
    errorContainer = CrispCoralContainer,
    onErrorContainer = CrispCoral
)

private val ChronoLightColorScheme = lightColorScheme(
    primary = BurntAmber,
    onPrimary = Color.White,
    primaryContainer = BurntAmberSoft,
    onPrimaryContainer = BurntAmberOnSoft,
    secondary = InkCharcoal,
    onSecondary = Color.White,
    secondaryContainer = IvorySurfaceContainer,
    onSecondaryContainer = InkCharcoal,
    tertiary = LightMint,
    onTertiary = Color.White,
    tertiaryContainer = LightMintContainer,
    onTertiaryContainer = LightMint,
    background = IvoryBg,
    onBackground = InkCharcoal,
    surface = IvorySurface,
    onSurface = InkCharcoal,
    surfaceVariant = IvorySurfaceContainer,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = IvoryBg,
    surfaceContainer = IvorySurfaceContainer,
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = Color(0xFFDAD5C9),
    outline = IvoryOutline,
    outlineVariant = Color(0xFFE2DDD2),
    error = LightCoral,
    onError = Color.White,
    errorContainer = LightCoralContainer,
    onErrorContainer = LightCoral
)

val ChronoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

data class ChronoExtendedColors(
    val isDark: Boolean,
    val fastestLap: Color,
    val slowestLap: Color,
    val dialTickMajor: Color,
    val dialTickMinor: Color,
    val dialRing: Color
)

val LocalChronoColors = staticCompositionLocalOf {
    ChronoExtendedColors(
        isDark = true,
        fastestLap = SageMint,
        slowestLap = CrispCoral,
        dialTickMajor = WarmSand,
        dialTickMinor = SubtleGraphite,
        dialRing = ObsidianOutline
    )
}

@Composable
fun ChronoTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) ChronoDarkColorScheme else ChronoLightColorScheme
    val extendedColors = if (useDark) {
        ChronoExtendedColors(
            isDark = true,
            fastestLap = SageMint,
            slowestLap = CrispCoral,
            dialTickMajor = WarmSand,
            dialTickMinor = SubtleGraphite,
            dialRing = ObsidianOutline
        )
    } else {
        ChronoExtendedColors(
            isDark = false,
            fastestLap = LightMint,
            slowestLap = LightCoral,
            dialTickMajor = InkCharcoal,
            dialTickMinor = Color(0xFFB3ADA0),
            dialRing = IvoryOutline
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalChronoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChronoTypography,
            shapes = ChronoShapes,
            content = content
        )
    }
}
