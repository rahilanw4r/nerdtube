package com.bootscreen.nerdtube

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.bootscreen.nerdtube.data.DatabaseProvider
import com.bootscreen.nerdtube.data.DatasetImporter
import com.bootscreen.nerdtube.ui.NerdTubeApp
import com.bootscreen.nerdtube.ui.theme.NerdTubeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @Volatile
    private var datasetReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !datasetReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent { NerdTubeTheme { NerdTubeApp() } }

        lifecycleScope.launch {
            try {
                DatasetImporter(applicationContext, DatabaseProvider.get(applicationContext)).importIfNeeded()
            } catch (error: Exception) {
                Log.e("NerdTube", "Dataset import failed; app remains available.", error)
            } finally {
                datasetReady = true
            }
        }
    }
}
