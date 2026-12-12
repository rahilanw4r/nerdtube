package com.bootscreen.nerdtube.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Color(0xFF19346F),
    secondary = Color(0xFF168C91),
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color(0xFFF9FBFF),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9EEF7),
    onSurfaceVariant = Muted,
    outline = Color(0xFFD5DDEC)
)

private val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF14244B),
    primaryContainer = Color(0xFF23365F),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFF75D4D0),
    onSecondary = Color(0xFF062F31),
    background = DarkBackground,
    onBackground = DarkInk,
    surface = Color(0xFF121B2D),
    onSurface = DarkInk,
    surfaceVariant = Color(0xFF1D2940),
    onSurfaceVariant = Color(0xFFA8B5CE),
    outline = Color(0xFF35435C)
)

private val NerdShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val NerdTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-1.2).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    )
}

@Composable
fun NerdTubeTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NerdTypography,
        shapes = NerdShapes,
        content = content
    )
}
