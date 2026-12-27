package com.ilham.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EmeraldPrimary = Color(0xFF0F5132)
val EmeraldSecondary = Color(0xFF198754)
val WarmGold = Color(0xFFC9A227)
val CreamBackground = Color(0xFFF7F5EF)
val SurfaceWhite = Color(0xFFFFFFFF)
val SlateDarkBackground = Color(0xFF0E1713)
val SlateDarkSurface = Color(0xFF17251F)
val SoftTextDark = Color(0xFF1C2420)
val SoftTextLight = Color(0xFFEDF2EF)

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    secondary = WarmGold,
    onSecondary = Color(0xFF1C1600),
    background = CreamBackground,
    onBackground = SoftTextDark,
    surface = SurfaceWhite,
    onSurface = SoftTextDark
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FB286),
    onPrimary = Color(0xFF072318),
    secondary = WarmGold,
    onSecondary = Color(0xFF1C1600),
    background = SlateDarkBackground,
    onBackground = SoftTextLight,
    surface = SlateDarkSurface,
    onSurface = SoftTextLight
)

private val IlhamTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun IlhamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = IlhamTypography,
        content = content
    )
}
