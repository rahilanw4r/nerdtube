package com.bootscreen.nerdtube.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoEntity
import com.bootscreen.nerdtube.ui.components.VideoRow
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(dao: NerdTubeDao, onVideoClick: (String) -> Unit) {
    val tabs = listOf("Watch later", "Liked", "History")
    var selectedTab by remember { mutableIntStateOf(0) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var videos by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedTab, refreshKey, dao) {
        loading = true
        loadFailed = false
        runCatching {
            videos = when (selectedTab) {
                0 -> dao.watchLaterVideos()
                1 -> dao.likedVideos()
                else -> dao.watchHistory()
            }
        }.onFailure {
            videos = emptyList()
            loadFailed = true
        }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Keep what matters.", style = MaterialTheme.typography.headlineMedium)
            Text("Saved videos and your viewing history stay on this device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(label) })
            }
        }
        if (selectedTab == 2 && videos.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    scope.launch {
                        dao.clearHistory()
                        refreshKey++
                    }
                }) { Text("Clear history") }
            }
        }
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            loadFailed -> Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Library unavailable", style = MaterialTheme.typography.titleLarge)
                Text("The local library could not be read. Try opening this screen again.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            videos.isEmpty() -> Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(when (selectedTab) { 0 -> "Nothing saved for later"; 1 -> "No liked videos yet"; else -> "Your history is empty" }, style = MaterialTheme.typography.titleLarge)
                Text(when (selectedTab) { 0 -> "Open a video and add it to Watch later."; 1 -> "Like a video to keep it close."; else -> "Videos you open will appear here." }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                items(videos, key = { it.vid }) { video ->
                    VideoRow(video) { onVideoClick(video.vid) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            scope.launch {
                                runCatching {
                                    when (selectedTab) {
                                        0 -> dao.removeWatchLater(video.vid)
                                        1 -> dao.removeLike(video.vid)
                                        else -> dao.clearHistoryFor(video.vid)
                                    }
                                }.onSuccess { refreshKey++ }
                            }
                        }) { Text(if (selectedTab == 2) "Remove from history" else "Remove") }
                    }
                }
            }
        }
    }
}
