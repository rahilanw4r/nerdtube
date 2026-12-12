package com.bootscreen.nerdtube

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.bootscreen.nerdtube.data.DatabaseProvider
import com.bootscreen.nerdtube.data.DatasetImporter
import com.bootscreen.nerdtube.ui.NerdTubeApp
import com.bootscreen.nerdtube.ui.theme.NerdTubeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NerdTubeTheme { NerdTubeApp() } }

        lifecycleScope.launch {
            runCatching {
                DatasetImporter(applicationContext, DatabaseProvider.get(applicationContext)).importIfNeeded()
            }.onFailure { error ->
                Log.e("NerdTube", "Dataset import failed; app remains available.", error)
            }
        }
    }
}
