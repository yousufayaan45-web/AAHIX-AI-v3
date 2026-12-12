package com.mohammedyousuf.aahix.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AahixColors {
    val PureBlack = Color(0xFF050508)
    val SurfaceDark = Color(0xFF0C0F18)
    val SurfaceElevated = Color(0xFF141927)
    val HairlineBorder = Color(0xFF232A3E)
    val NeonBlue = Color(0xFF3B82F6)
    val ElectricCyan = Color(0xFF06B6D4)
    val NeonPurple = Color(0xFF8B5CF6)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val OfflineAmber = Color(0xFFF59E0B)
    val ErrorRed = Color(0xFFEF4444)
    val SuccessGreen = Color(0xFF22C55E)
}

private val AahixDarkColorScheme = darkColorScheme(
    primary = AahixColors.ElectricCyan,
    secondary = AahixColors.NeonBlue,
    tertiary = AahixColors.NeonPurple,
    background = AahixColors.PureBlack,
    surface = AahixColors.SurfaceDark,
    surfaceVariant = AahixColors.SurfaceElevated,
    onPrimary = AahixColors.PureBlack,
    onSecondary = AahixColors.TextPrimary,
    onBackground = AahixColors.TextPrimary,
    onSurface = AahixColors.TextPrimary,
    onSurfaceVariant = AahixColors.TextSecondary,
    outline = AahixColors.HairlineBorder,
    error = AahixColors.ErrorRed
)

private val AahixTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun AahixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AahixDarkColorScheme,
        typography = AahixTypography,
        content = content
    )
}
