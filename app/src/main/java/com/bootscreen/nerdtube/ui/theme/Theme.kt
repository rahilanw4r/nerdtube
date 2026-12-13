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
    primary = EmberLight,
    onPrimary = Color.White,
    primaryContainer = EmberContainerLight,
    onPrimaryContainer = OnEmberContainerLight,
    secondary = TealLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F3F0),
    onSecondaryContainer = Color(0xFF073B37),
    background = WarmPaper,
    onBackground = DeepInk,
    surface = WarmSurface,
    onSurface = DeepInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = WarmOutline,
    outlineVariant = Color(0xFFE7E2D6)
)

private val DarkColors = darkColorScheme(
    primary = EmberDark,
    onPrimary = Color(0xFF2B0E00),
    primaryContainer = EmberContainerDark,
    onPrimaryContainer = OnEmberContainerDark,
    secondary = TealDark,
    onSecondary = Color(0xFF042B28),
    secondaryContainer = Color(0xFF133333),
    onSecondaryContainer = Color(0xFFB3F3EC),
    background = ObsidianBg,
    onBackground = CrispInk,
    surface = ObsidianSurface,
    onSurface = CrispInk,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianMuted,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1E2636)
)

private val NerdShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val NerdTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.1).sp,
            lineHeight = 36.sp
        ),
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = base.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            lineHeight = 22.sp
        ),
        titleSmall = base.titleSmall.copy(
            fontWeight = FontWeight.SemiBold
        ),
        labelMedium = base.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp
        ),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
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
