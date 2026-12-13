package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class KeyVaultExtendedColors(
    val cardBorder: Color,
    val codeBoxBg: Color,
    val navBarBg: Color,
    val heroGlowStart: Color,
    val heroGlowEnd: Color,
    val emeraldBadgeBg: Color,
    val emeraldBadgeText: Color,
    val amberText: Color,
    val amberBg: Color,
    val cyanMono: Color,
    val dangerBg: Color,
    val tealPillBg: Color,
    val tealPillText: Color
)

val LocalKeyVaultColors = staticCompositionLocalOf {
    KeyVaultExtendedColors(
        cardBorder = ObsidianBorder,
        codeBoxBg = ObsidianCodeBox,
        navBarBg = ObsidianNavBar,
        heroGlowStart = HeroGlowDarkStart,
        heroGlowEnd = HeroGlowDarkEnd,
        emeraldBadgeBg = EmeraldBadgeBgDark,
        emeraldBadgeText = EmeraldBadgeTextDark,
        amberText = AmberWarm,
        amberBg = AmberBadgeBg,
        cyanMono = CyanAccent,
        dangerBg = CoralBgDark,
        tealPillBg = TealActionBg,
        tealPillText = TealActionFg
    )
}

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = EmeraldMint,
    onPrimary = EmeraldMintDeep,
    primaryContainer = TealActionBg,
    onPrimaryContainer = TealActionFg,
    secondary = CyanAccent,
    onSecondary = ObsidianBackground,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = ObsidianTextPrimary,
    background = ObsidianBackground,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = CoralRed,
    onError = Color.White,
    errorContainer = CoralBgDark,
    onErrorContainer = CoralRed
)

private val CrispSlateLightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = TealLightActionBg,
    onPrimaryContainer = TealLightActionFg,
    secondary = CyanLightAccent,
    onSecondary = Color.White,
    secondaryContainer = SlateSurfaceElevated,
    onSecondaryContainer = SlateTextPrimary,
    background = SlateBackground,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    outlineVariant = SlateBorder,
    error = CoralLight,
    onError = Color.White,
    errorContainer = CoralBgLight,
    onErrorContainer = CoralLight
)

private val ObsidianExtendedColors = KeyVaultExtendedColors(
    cardBorder = ObsidianBorder,
    codeBoxBg = ObsidianCodeBox,
    navBarBg = ObsidianNavBar,
    heroGlowStart = HeroGlowDarkStart,
    heroGlowEnd = HeroGlowDarkEnd,
    emeraldBadgeBg = EmeraldBadgeBgDark,
    emeraldBadgeText = EmeraldBadgeTextDark,
    amberText = AmberWarm,
    amberBg = AmberBadgeBg,
    cyanMono = CyanAccent,
    dangerBg = CoralBgDark,
    tealPillBg = TealActionBg,
    tealPillText = TealActionFg
)

private val SlateExtendedColors = KeyVaultExtendedColors(
    cardBorder = SlateBorder,
    codeBoxBg = SlateCodeBox,
    navBarBg = SlateNavBar,
    heroGlowStart = HeroGlowLightStart,
    heroGlowEnd = HeroGlowLightEnd,
    emeraldBadgeBg = EmeraldBadgeBgLight,
    emeraldBadgeText = EmeraldBadgeTextLight,
    amberText = AmberLight,
    amberBg = AmberBadgeBgLight,
    cyanMono = CyanLightAccent,
    dangerBg = CoralBgLight,
    tealPillBg = TealLightActionBg,
    tealPillText = TealLightActionFg
)

val KeyVaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun KeyVaultTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ObsidianDarkColorScheme else CrispSlateLightColorScheme
    val extendedColors = if (darkTheme) ObsidianExtendedColors else SlateExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalKeyVaultColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KeyVaultTypography,
            shapes = KeyVaultShapes,
            content = content
        )
    }
}
