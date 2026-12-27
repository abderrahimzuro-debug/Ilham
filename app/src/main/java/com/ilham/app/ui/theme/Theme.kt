package com.ilham.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Kept exported for full backward compatibility with all existing screens.
val EmeraldPrimary = IlhamColors.EmeraldPrimary
val EmeraldSecondary = IlhamColors.EmeraldSoft
val WarmGold = IlhamColors.GoldAntique
val CreamBackground = IlhamColors.IvoryBackground
val SurfaceWhite = IlhamColors.IvorySurface
val SlateDarkBackground = IlhamColors.NightBackground
val SlateDarkSurface = IlhamColors.NightSurface
val SoftTextDark = IlhamColors.InkPrimary
val SoftTextLight = IlhamColors.NightInkPrimary

private val IlhamTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun IlhamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) IlhamDarkColorScheme else IlhamLightColorScheme,
        typography = IlhamTypography,
        shapes = IlhamShapes,
        content = content
    )
}
