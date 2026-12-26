package com.medira.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val MediraNavy = Color(0xFF0A1D37)
val MediraDeepNavy = Color(0xFF07162B)
val MediraCyan = Color(0xFF06B6D4)
val MediraTurquoise = Color(0xFF14B8A6)
val MediraCanvasLight = Color(0xFFF8FAFC)
val MediraBorderLight = Color(0xFFE2E8F0)
val MediraBorderDark = Color(0xFF1E293B)
val MediraDanger = Color(0xFFDC2626)

private val LightColors = lightColorScheme(
    primary = MediraNavy,
    secondary = MediraCyan,
    tertiary = MediraTurquoise,
    background = MediraCanvasLight,
    surface = Color.White,
    surfaceVariant = Color(0xFFF1F5F9),
    onPrimary = Color.White,
    onSecondary = MediraDeepNavy,
    onBackground = MediraNavy,
    onSurface = MediraNavy,
    outline = MediraBorderLight
)

private val DarkColors = darkColorScheme(
    primary = MediraCyan,
    secondary = MediraTurquoise,
    tertiary = MediraCyan,
    background = MediraDeepNavy,
    surface = Color(0xFF0F2442),
    surfaceVariant = Color(0xFF173154),
    onPrimary = MediraDeepNavy,
    onSecondary = MediraDeepNavy,
    onBackground = Color.White,
    onSurface = Color.White,
    outline = MediraBorderDark
)

private val MediraTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun MediraTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MediraTypography,
        content = content
    )
}
