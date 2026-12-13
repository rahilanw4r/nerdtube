package com.bootscreen.nerdtube

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.ImportRunner
import com.bootscreen.nerdtube.data.ImportState
import com.bootscreen.nerdtube.data.ImportStatus
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.ui.NerdTubeApp
import com.bootscreen.nerdtube.ui.theme.NerdTubeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        // Hold the splash only until we know whether an import is needed; progress is then shown in-app.
        splashScreen.setKeepOnScreenCondition { ImportStatus.state.value is ImportState.Checking }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences = remember(this) { AppPreferences(this) }
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LaunchedEffect(useDarkBars) {
                val barStyle = if (useDarkBars) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            NerdTubeTheme(themeMode = themeMode) {
                NerdTubeApp(
                    themeMode = themeMode,
                    onThemeModeChange = {
                        themeMode = it
                        preferences.themeMode = it
                    },
                    onRetryImport = { ImportRunner.start(this) }
                )
            }
        }

        ImportRunner.start(this)
    }
}
