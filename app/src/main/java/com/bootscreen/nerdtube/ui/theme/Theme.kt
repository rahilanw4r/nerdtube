package com.bootscreen.nerdtube.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootscreen.nerdtube.data.ThemeMode

private val LightColors = lightColorScheme(
    primary = SapphireLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E9FF),
    onPrimaryContainer = Color(0xFF13266B),
    secondary = DeepCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F3F8),
    onSecondaryContainer = Color(0xFF073B4C),
    background = MistCanvas,
    onBackground = MistText,
    surface = MistGlass,
    onSurface = MistText,
    surfaceVariant = MistGlassElevated,
    onSurfaceVariant = MistMuted,
    outline = MistBorder,
    outlineVariant = MistBorder
)

private val DarkColors = darkColorScheme(
    primary = SapphireDark,
    onPrimary = Color(0xFF0B1945),
    primaryContainer = Color(0xFF1F2B4D),
    onPrimaryContainer = Color(0xFFDDE5FF),
    secondary = IceCyan,
    onSecondary = Color(0xFF05292B),
    secondaryContainer = Color(0xFF122F38),
    onSecondaryContainer = Color(0xFFB4F3F6),
    background = ObsidianCanvas,
    onBackground = ObsidianText,
    surface = ObsidianGlass,
    onSurface = ObsidianText,
    surfaceVariant = ObsidianGlassElevated,
    onSurfaceVariant = ObsidianMuted,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder
)

private val NerdShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val NerdTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            letterSpacing = (-0.4).sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            letterSpacing = (-0.3).sp
        ),
        titleMedium = base.titleMedium.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        titleSmall = base.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 19.sp
        ),
        bodyMedium = base.bodyMedium.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodySmall = base.bodySmall.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = base.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        ),
        labelMedium = base.labelMedium.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
        ),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp
        )
    )
}

@Composable
fun NerdTubeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = NerdTypography,
        shapes = NerdShapes,
        content = content
    )
}
