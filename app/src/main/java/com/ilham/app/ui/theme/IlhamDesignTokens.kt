package com.ilham.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Ilham Design System Tokens — derived directly from the app's emerald & gold emblem.
 * Designed for calm, extended Quran reading (warm parchment light mode & deep night dark mode).
 *
 * Palette doctrine (mirrors the leading Islamic apps — Muslim Pro, Athan, Quran.com):
 * deep emerald carries the brand, antique gold is a scarce accent reserved for
 * dark grounds (borders, icons, dividers — it fails contrast on white), and a
 * deep lapis blue supports secondary actions.
 */
object IlhamColors {
    // Primary Brand Colors (Emerald)
    val EmeraldDeep = Color(0xFF0D382E)
    val EmeraldPrimary = Color(0xFF145244)
    val EmeraldSoft = Color(0xFF1E6E5C)
    val EmeraldContainer = Color(0xFFD5EBE4)
    val OnEmeraldContainer = Color(0xFF07231C)

    // Secondary Accent Colors (Antique Gold)
    val GoldAntique = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFE7CC70)
    val GoldMuted = Color(0xFFB5942E)
    val GoldContainer = Color(0xFFF7EED2)
    val OnGoldContainer = Color(0xFF3E2F00)

    // Tertiary Support (Deep Lapis Blue — secondary actions, links, info)
    val LapisDeep = Color(0xFF1B4F72)
    val LapisContainer = Color(0xFFDCE9F2)
    val OnLapisContainer = Color(0xFF0E2E44)

    // Light Surfaces (Warm Parchment Ivory — easy on eyes during long reading)
    val IvoryBackground = Color(0xFFFBF9F4)
    val IvorySurface = Color(0xFFFFFFFF)
    val IvorySurfaceVariant = Color(0xFFF1ECE1)
    val IvoryOutline = Color(0xFFDED6C6)
    val InkPrimary = Color(0xFF16211E)
    val InkSecondary = Color(0xFF4F5E59)

    // Dark Surfaces (Deep Emerald Night — OLED & nighttime reading friendly)
    val NightBackground = Color(0xFF091411)
    val NightSurface = Color(0xFF10201C)
    val NightSurfaceVariant = Color(0xFF162C26)
    val NightOutline = Color(0xFF28463E)
    val NightInkPrimary = Color(0xFFEDEBE4)
    val NightInkSecondary = Color(0xFF9EB3AC)

    // Active Word Highlighting during recitation
    val WordHighlightLight = Color(0xFFF4E4AE)
    val WordHighlightDark = Color(0xFF3A3114)
}

val IlhamLightColorScheme: ColorScheme = lightColorScheme(
    primary = IlhamColors.EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = IlhamColors.EmeraldContainer,
    onPrimaryContainer = IlhamColors.OnEmeraldContainer,
    secondary = IlhamColors.GoldMuted,
    onSecondary = Color.White,
    secondaryContainer = IlhamColors.GoldContainer,
    onSecondaryContainer = IlhamColors.OnGoldContainer,
    tertiary = IlhamColors.LapisDeep,
    onTertiary = Color.White,
    tertiaryContainer = IlhamColors.LapisContainer,
    onTertiaryContainer = IlhamColors.OnLapisContainer,
    background = IlhamColors.IvoryBackground,
    onBackground = IlhamColors.InkPrimary,
    surface = IlhamColors.IvorySurface,
    onSurface = IlhamColors.InkPrimary,
    surfaceVariant = IlhamColors.IvorySurfaceVariant,
    onSurfaceVariant = IlhamColors.InkSecondary,
    outline = IlhamColors.IvoryOutline,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val IlhamDarkColorScheme: ColorScheme = darkColorScheme(
    primary = IlhamColors.GoldLight,
    onPrimary = IlhamColors.EmeraldDeep,
    primaryContainer = IlhamColors.EmeraldPrimary,
    onPrimaryContainer = Color(0xFFE6F4F0),
    secondary = IlhamColors.GoldAntique,
    onSecondary = IlhamColors.EmeraldDeep,
    secondaryContainer = IlhamColors.WordHighlightDark,
    onSecondaryContainer = IlhamColors.GoldLight,
    tertiary = Color(0xFF9CC3E5),
    onTertiary = Color(0xFF0A2C44),
    tertiaryContainer = IlhamColors.LapisDeep,
    onTertiaryContainer = Color(0xFFD6E9F2),
    background = IlhamColors.NightBackground,
    onBackground = IlhamColors.NightInkPrimary,
    surface = IlhamColors.NightSurface,
    onSurface = IlhamColors.NightInkPrimary,
    surfaceVariant = IlhamColors.NightSurfaceVariant,
    onSurfaceVariant = IlhamColors.NightInkSecondary,
    outline = IlhamColors.NightOutline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val IlhamShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object IlhamGradients {
    val emeraldHero: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                IlhamColors.EmeraldDeep,
                IlhamColors.EmeraldPrimary,
                Color(0xFF1F5D4B)
            )
        )

    val splashBackground: Brush
        get() = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF07221B),
                IlhamColors.EmeraldDeep,
                Color(0xFF114438)
            )
        )

    val goldAccent: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(
                IlhamColors.GoldMuted,
                IlhamColors.GoldAntique,
                IlhamColors.GoldLight
            )
        )

    /** Edge-fading hairline used for dividers and ornamental rules. */
    val hairlineFade: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                IlhamColors.GoldAntique.copy(alpha = 0.55f),
                IlhamColors.GoldLight.copy(alpha = 0.8f),
                IlhamColors.GoldAntique.copy(alpha = 0.55f),
                Color.Transparent
            )
        )
}

object IlhamSpacing {
    val ScreenHorizontal = 16.dp
    val CardPadding = 16.dp
    val SectionGap = 18.dp
    val ItemGap = 10.dp
    val PillCorner = 24.dp
}

object IlhamMotion {
    /** Total splash visibility budget before [onFinished] fires. */
    const val SplashDurationMs = 1400
    const val ScreenTransitionMs = 300
    const val HighlightTransitionMs = 160

    /** Material 3 emphasized easing — used everywhere for a coherent feel. */
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    /** Emphasized decelerate — entrances that should land softly. */
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
}
