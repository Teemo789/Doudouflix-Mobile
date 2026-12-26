package com.doudouflix.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val DoudouRed = Color(0xFFE50914)
val DoudouRedDark = Color(0xFF8B0009)
val DoudouBlack = Color(0xFF060606)
val DoudouSurface = Color(0xFF121212)
val DoudouSurfaceHigh = Color(0xFF1B1B1B)
val DoudouBorder = Color(0xFF2C2C2C)
val DoudouMuted = Color(0xFFA3A3A3)

private val DoudouColors = darkColorScheme(
    primary = DoudouRed,
    onPrimary = Color.White,
    primaryContainer = DoudouRedDark,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFFF8A80),
    onSecondary = Color(0xFF1A0000),
    background = DoudouBlack,
    onBackground = Color(0xFFF7F7F7),
    surface = DoudouSurface,
    onSurface = Color(0xFFF7F7F7),
    surfaceVariant = DoudouSurfaceHigh,
    onSurfaceVariant = DoudouMuted,
    outline = DoudouBorder,
    outlineVariant = Color(0xFF242424),
    error = Color(0xFFFF5252),
    onError = Color.White,
)

private val DoudouTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 34.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 25.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val DoudouShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DoudouFlixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DoudouColors,
        typography = DoudouTypography,
        shapes = DoudouShapes,
        content = content,
    )
}
