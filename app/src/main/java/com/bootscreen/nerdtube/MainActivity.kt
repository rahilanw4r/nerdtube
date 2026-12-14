package com.bootscreen.nerdtube

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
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
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> playerController.togglePlayPause()
                ACTION_PIP_PREVIOUS -> playerController.previous()
                ACTION_PIP_NEXT -> playerController.next()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferences = AppPreferences(this)
        val dao = DatabaseProvider.get(this).dao()
        playerController = PlayerController(this, dao, preferences)

        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY_PAUSE)
            addAction(ACTION_PIP_PREVIOUS)
            addAction(ACTION_PIP_NEXT)
        }
        ContextCompat.registerReceiver(this, pipReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        setContent {
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            var dynamicColors by remember { mutableStateOf(preferences.dynamicColors) }
            var showBrandSplash by remember { mutableStateOf(true) }
            val playerState by playerController.state.collectAsStateWithLifecycle()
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

            LaunchedEffect(playerState.isPlaying, playerState.currentVideo?.vid, preferences.pipEnabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val autoEnter = preferences.pipEnabled && playerState.isPlaying && playerState.currentVideo != null
                    runCatching {
                        setPictureInPictureParams(buildPipParams(playerState.isPlaying, autoEnter))
                    }
                }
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

    private fun buildPipParams(isPlaying: Boolean, autoEnterAllowed: Boolean): PictureInPictureParams {
        val prevIntent = PendingIntent.getBroadcast(
            this,
            1,
            Intent(ACTION_PIP_PREVIOUS).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPauseIntent = PendingIntent.getBroadcast(
            this,
            2,
            Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nextIntent = PendingIntent.getBroadcast(
            this,
            3,
            Intent(ACTION_PIP_NEXT).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actions = listOf(
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_previous),
                "Previous",
                "Previous video",
                prevIntent
            ),
            RemoteAction(
                Icon.createWithResource(
                    this,
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
                ),
                if (isPlaying) "Pause" else "Play",
                if (isPlaying) "Pause video" else "Play video",
                playPauseIntent
            ),
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_next),
                "Next",
                "Next video",
                nextIntent
            )
        )

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(actions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnterAllowed)
        }
        return builder.build()
    }

    private fun enterPipIfPossible() {
        val state = playerController.state.value
        if (preferences.pipEnabled && state.currentVideo != null) {
            val autoEnter = state.isPlaying
            runCatching {
                enterPictureInPictureMode(buildPipParams(state.isPlaying, autoEnter))
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val state = playerController.state.value
            if (preferences.pipEnabled && state.isPlaying && state.currentVideo != null) {
                enterPipIfPossible()
            }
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
        runCatching { unregisterReceiver(pipReceiver) }
        playerController.release()
    }

    private companion object {
        const val ACTION_PIP_PLAY_PAUSE = "com.bootscreen.nerdtube.PIP_PLAY_PAUSE"
        const val ACTION_PIP_PREVIOUS = "com.bootscreen.nerdtube.PIP_PREVIOUS"
        const val ACTION_PIP_NEXT = "com.bootscreen.nerdtube.PIP_NEXT"
    }
}
