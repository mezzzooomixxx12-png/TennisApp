package com.tennistracker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tennistracker.data.CourtSurface

val Parchment = Color(0xFFF1E7D0)
val ParchmentDeep = Color(0xFFE3D5B8)
val PaperCard = Color(0xFFFAF3E3)
val Ink = Color(0xFF2B2117)
val InkSoft = Color(0xFF6B5D4A)
val Forest = Color(0xFF2E4A34)
val ForestSoft = Color(0xFF4F6B54)
val Clay = Color(0xFFB4552D)
val ClayDark = Color(0xFF8C3F20)
val Gold = Color(0xFFC9A227)
val RuleLine = Color(0xFFCBB894)
val NetColor = Color(0xFF3A2E22)

fun surfaceColor(surface: CourtSurface): Color = when (surface) {
    CourtSurface.CLAY -> Clay
    CourtSurface.HARD -> Color(0xFF3F6278)
    CourtSurface.GRASS -> Color(0xFF557A3E)
    CourtSurface.CARPET -> Color(0xFF6E566F)
}

private val VintageColors = lightColorScheme(
    primary = Clay,
    onPrimary = PaperCard,
    secondary = Forest,
    onSecondary = PaperCard,
    tertiary = Gold,
    background = Parchment,
    onBackground = Ink,
    surface = PaperCard,
    onSurface = Ink,
    surfaceVariant = ParchmentDeep,
    onSurfaceVariant = InkSoft,
    outline = RuleLine
)

private val VintageTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 46.sp, letterSpacing = 2.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, letterSpacing = 1.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = 1.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 0.5.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.5.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.5.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.sp)
)

@Composable
fun TennisTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VintageColors,
        typography = VintageTypography,
        content = content
    )
}
