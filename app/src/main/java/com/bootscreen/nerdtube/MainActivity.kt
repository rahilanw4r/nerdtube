package com.bootscreen.nerdtube

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.DatabaseProvider
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.player.PlayerController
import com.bootscreen.nerdtube.ui.NerdTubeApp
import com.bootscreen.nerdtube.ui.NerdTubeLaunchSplash
import com.bootscreen.nerdtube.ui.theme.NerdTubeTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private lateinit var preferences: AppPreferences
    private lateinit var playerController: PlayerController
    private var inPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferences = AppPreferences(this)
        val dao = DatabaseProvider.get(this).dao()
        playerController = PlayerController(this, dao, preferences)

        setContent {
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            var dynamicColors by remember { mutableStateOf(preferences.dynamicColors) }
            var showBrandSplash by remember { mutableStateOf(true) }
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK, ThemeMode.AMOLED -> true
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

            LaunchedEffect(Unit) {
                delay(1_250)
                showBrandSplash = false
            }

            NerdTubeTheme(themeMode = themeMode, dynamicColors = dynamicColors) {
                Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                    NerdTubeApp(
                        preferences = preferences,
                        dao = dao,
                        playerController = playerController,
                        inPipMode = inPipMode,
                        themeMode = themeMode,
                        onThemeModeChange = {
                            themeMode = it
                            preferences.themeMode = it
                        },
                        dynamicColors = dynamicColors,
                        onDynamicColorsChange = {
                            dynamicColors = it
                            preferences.dynamicColors = it
                        },
                        onEnterPip = { enterPipIfPossible() }
                    )

                    AnimatedVisibility(
                        visible = showBrandSplash,
                        enter = fadeIn(animationSpec = tween(260)),
                        exit = fadeOut(animationSpec = tween(360))
                    ) {
                        NerdTubeLaunchSplash()
                    }
                }
            }
        }
    }

    private fun enterPipIfPossible() {
        val state = playerController.state.value
        if (preferences.pipEnabled && state.currentVideo != null) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = playerController.state.value
        if (preferences.pipEnabled && state.isPlaying && state.isPlayerExpanded) {
            enterPipIfPossible()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipMode = isInPictureInPictureMode
    }

    override fun onPause() {
        super.onPause()
        playerController.onLifecyclePause(isInPictureInPictureMode)
    }

    override fun onResume() {
        super.onResume()
        playerController.onLifecycleResume()
    }

    override fun onDestroy() {
        super.onDestroy()
        playerController.release()
    }
}
