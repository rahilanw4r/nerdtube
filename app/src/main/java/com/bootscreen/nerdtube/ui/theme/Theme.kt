package com.bootscreen.nerdtube.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootscreen.nerdtube.data.ThemeMode

private val LightColors = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5EBFF),
    onPrimaryContainer = Color(0xFF10246E),
    secondary = Color(0xFF065FD4),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEAFB),
    onSecondaryContainer = Color(0xFF065FD4),
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMuted,
    outline = LightDivider,
    outlineVariant = LightDivider
)

private val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF08143D),
    primaryContainer = Color(0xFF1E294D),
    onPrimaryContainer = Color(0xFFDDE5FF),
    secondary = Color(0xFF3EA6FF),
    onSecondary = Color(0xFF06233D),
    secondaryContainer = Color(0xFF172B42),
    onSecondaryContainer = Color(0xFF3EA6FF),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkDivider,
    outlineVariant = DarkDivider
)

private val AmoledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color(0xFF0B0D12),
    surfaceVariant = Color(0xFF181B22)
)

private val NerdShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val NerdTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = base.headlineSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            letterSpacing = (-0.2).sp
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
            fontWeight = FontWeight.Medium,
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
    dynamicColors: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val scheme = when {
        dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (themeMode == ThemeMode.AMOLED) dynamic.copy(background = Color.Black) else dynamic
        }
        themeMode == ThemeMode.AMOLED -> AmoledColors
        useDark -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = NerdTypography,
        shapes = NerdShapes,
        content = content
    )
}
