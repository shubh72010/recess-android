package com.recess.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warm paper + canteen green + saffron accent. No gradients, no glass.
private val Green = Color(0xFF17604A)
private val GreenInk = Color(0xFF06281D)
private val GreenSoft = Color(0xFFCBEBDC)
private val Saffron = Color(0xFF9A5A12)
private val SaffronSoft = Color(0xFFF7E3C4)
private val Slate = Color(0xFF3F5D7A)
private val Paper = Color(0xFFFAF6EF)
private val PaperDark = Color(0xFF101312)

private val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = GreenSoft,
    onPrimaryContainer = GreenInk,
    secondary = Saffron,
    onSecondary = Color.White,
    secondaryContainer = SaffronSoft,
    onSecondaryContainer = Color(0xFF3A2204),
    tertiary = Slate,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD7E4F2),
    onTertiaryContainer = Color(0xFF102534),
    background = Paper,
    onBackground = Color(0xFF1B1D19),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1B1D19),
    surfaceVariant = Color(0xFFEFE9DE),
    onSurfaceVariant = Color(0xFF4C4A42),
    outline = Color(0xFFD5CEC0),
    outlineVariant = Color(0xFFE7E1D6),
    error = Color(0xFFA3372E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDA),
    onErrorContainer = Color(0xFF3D0603),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CD6B2),
    onPrimary = Color(0xFF04301F),
    primaryContainer = Color(0xFF1B4B39),
    onPrimaryContainer = Color(0xFFC6F2DE),
    secondary = Color(0xFFF0BE76),
    onSecondary = Color(0xFF3C2504),
    secondaryContainer = Color(0xFF5A3B12),
    onSecondaryContainer = Color(0xFFFBE3C4),
    tertiary = Color(0xFFA8C6E4),
    onTertiary = Color(0xFF0E2434),
    tertiaryContainer = Color(0xFF274153),
    onTertiaryContainer = Color(0xFFD7E4F2),
    background = PaperDark,
    onBackground = Color(0xFFE5E7E2),
    surface = Color(0xFF151917),
    onSurface = Color(0xFFE5E7E2),
    surfaceVariant = Color(0xFF232825),
    onSurfaceVariant = Color(0xFFB9BDB6),
    outline = Color(0xFF3C4340),
    outlineVariant = Color(0xFF2A2F2C),
    error = Color(0xFFF2B8B2),
    onError = Color(0xFF561411),
    errorContainer = Color(0xFF6B1F1A),
    onErrorContainer = Color(0xFFF9DEDA),
)

private val RecessTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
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
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val RecessShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
)

@Composable
fun RecessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RecessTypography,
        shapes = RecessShapes,
        content = content,
    )
}
