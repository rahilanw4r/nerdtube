package com.bootscreen.nerdtube.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.ui.components.CompactVideoRow
import com.bootscreen.nerdtube.ui.home.YtChip
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(dao: NerdTubeDao, onVideoClick: (String) -> Unit) {
    val tabs = listOf("Watch later", "Liked", "History")
    var selectedTab by remember { mutableIntStateOf(0) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedTab, refreshKey, dao) {
        loading = true
        videos = runCatching {
            when (selectedTab) {
                0 -> dao.watchLaterVideos().map { it.toVideoItem() }
                1 -> dao.likedVideos().map { it.toVideoItem() }
                else -> dao.watchHistory().map { it.toVideoItem() }
            }
        }.getOrDefault(emptyList())
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { index, label ->
                    YtChip(
                        label = label,
                        selected = selectedTab == index,
                        onClick = { selectedTab = index }
                    )
                }
            }
            if (selectedTab == 2 && videos.isNotEmpty()) {
                TextButton(onClick = {
                    scope.launch {
                        dao.clearHistory()
                        refreshKey++
                    }
                }) { Text("Clear") }
            }
        }

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
            }
            videos.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = when (selectedTab) {
                        0 -> "No videos saved for Watch later"
                        1 -> "No liked videos yet"
                        else -> "Watch history is empty"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(videos, key = { it.vid }) { video ->
                    CompactVideoRow(
                        video = video,
                        onClick = { onVideoClick(video.vid) },
                        trailing = {
                            IconButton(onClick = {
                                scope.launch {
                                    runCatching {
                                        when (selectedTab) {
                                            0 -> dao.removeWatchLater(video.vid)
                                            1 -> dao.removeLike(video.vid)
                                            else -> dao.clearHistoryFor(video.vid)
                                        }
                                    }.onSuccess { refreshKey++ }
                                }
                            }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
