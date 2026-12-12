package com.bootscreen.nerdtube.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Accent, onPrimary = Color.White, background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink, surfaceVariant = Color(0xFFECEEE9), onSurfaceVariant = Muted
)
private val DarkColors = darkColorScheme(
    primary = DarkAccent, onPrimary = Color(0xFF102018), background = DarkBackground,
    onBackground = DarkInk, surface = DarkBackground, onSurface = DarkInk,
    surfaceVariant = Color(0xFF1D221F), onSurfaceVariant = Color(0xFFADB7AF)
)
@Composable
fun NerdTubeTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
