package com.bootscreen.nerdtube.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoEntity
import com.bootscreen.nerdtube.ui.components.VideoRow
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(dao: NerdTubeDao, onVideoClick: (String) -> Unit) {
    var personal by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var picks by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var hidden by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var discussed by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    suspend fun refresh() {
        loading = true
        personal = runCatching { dao.personalizedVideos(8) }.getOrDefault(emptyList())
        picks = runCatching { dao.homePicks(12) }.getOrDefault(emptyList())
        hidden = runCatching { dao.browseVideos("", "", "score", 50, 0).filter { it.hnRecommenders in 1..5 }.take(6) }.getOrDefault(emptyList())
        discussed = runCatching { dao.browseVideos("", "", "discussed", 6, 0) }.getOrDefault(emptyList())
        loading = false
    }

    LaunchedEffect(dao) { refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch { refresh() }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("THE HACKERTUBE INDEX", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Ideas worth your time.", style = MaterialTheme.typography.headlineMedium)
            Text("Long-form videos recommended by curious people.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (!loading && picks.isEmpty()) item { Text("No videos found. Check that the dataset finished importing.") }

        if (personal.isNotEmpty()) {
            item { Heading("Picked for you", "Related to videos you've liked, saved or watched. Recommendations are calculated on this device.") }
            items(personal, key = { "personal-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
        if (picks.isNotEmpty()) {
            item { Heading("Highly recommended", "Strong recommendation signals from Hacker News.") }
            items(picks, key = { "pick-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
        if (hidden.isNotEmpty()) {
            item { Heading("Hidden gems", "Worth exploring, with a smaller recommendation footprint.") }
            items(hidden, key = { "hidden-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
        if (discussed.isNotEmpty()) {
            item { Heading("Often discussed", "Videos appearing in the most Hacker News conversations.") }
            items(discussed, key = { "discussed-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String) {
    Column(Modifier.padding(top = 14.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
