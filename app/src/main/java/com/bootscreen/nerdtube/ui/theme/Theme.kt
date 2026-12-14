package com.bootscreen.nerdtube.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF8F9FA),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF0F1F3),
    onSurfaceVariant = Color(0xFF4A4A4A),
    outline = Color(0xFFE0E0E0),
    outlineVariant = Color(0xFFE0E0E0)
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
    onBackground = Color.White,
    surface = DarkSurface,
    onSurface = Color.White,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFBBBBBB),
    outline = DarkDivider,
    outlineVariant = DarkDivider
)

private val AmoledColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF08143D),
    primaryContainer = Color(0xFF1E294D),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF3EA6FF),
    onSecondary = Color(0xFF06233D),
    secondaryContainer = Color(0xFF172B42),
    onSecondaryContainer = Color(0xFF3EA6FF),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0A0A0A),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF181818),
    onSurfaceVariant = Color(0xFFCCCCCC),
    outline = Color(0xFF2B2B2B),
    outlineVariant = Color(0xFF2B2B2B)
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
            if (themeMode == ThemeMode.AMOLED) {
                dynamic.copy(
                    background = Color.Black,
                    onBackground = Color.White,
                    surface = Color(0xFF0A0A0A),
                    onSurface = Color.White,
                    surfaceVariant = Color(0xFF181818),
                    onSurfaceVariant = Color(0xFFCCCCCC)
                )
            } else dynamic
        }
        themeMode == ThemeMode.AMOLED -> AmoledColors
        useDark -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = NerdTypography,
        shapes = NerdShapes
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
            content()
        }
    }
}
