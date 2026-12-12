package com.bootscreen.nerdtube

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bootscreen.nerdtube.data.ImportRunner
import com.bootscreen.nerdtube.data.ImportState
import com.bootscreen.nerdtube.data.ImportStatus
import com.bootscreen.nerdtube.ui.NerdTubeApp
import com.bootscreen.nerdtube.ui.theme.NerdTubeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        // Hold the splash only until we know whether an import is needed; progress is then shown in-app.
        splashScreen.setKeepOnScreenCondition { ImportStatus.state.value is ImportState.Checking }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent { NerdTubeTheme { NerdTubeApp(onRetryImport = { ImportRunner.start(this) }) } }

        ImportRunner.start(this)
    }
}
