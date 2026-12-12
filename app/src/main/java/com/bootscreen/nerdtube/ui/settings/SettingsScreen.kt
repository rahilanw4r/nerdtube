package com.bootscreen.nerdtube.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.BuildConfig
import com.bootscreen.nerdtube.data.DatasetStateEntity
import com.bootscreen.nerdtube.data.NerdTubeDao
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    dao: NerdTubeDao,
    middleFrameThumbnails: Boolean,
    onMiddleFrameThumbnailsChange: (Boolean) -> Unit
) {
    var dataset by remember { mutableStateOf<DatasetStateEntity?>(null) }
    var historyCount by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao) {
        dataset = runCatching { dao.datasetState() }.getOrNull()
        historyCount = runCatching { dao.historyCount() }.getOrDefault(0)
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear watch history?") },
            text = { Text("This removes viewing history only. Liked videos and Watch later items remain saved.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { dao.clearHistory() }.onSuccess {
                            historyCount = 0
                            cleared = true
                            showClearDialog = false
                        }
                    }
                }) { Text("Clear history") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Text("NerdTube keeps your library and catalogue on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Show a frame from the video")
                            Text(
                                "Use a still from the middle of each video instead of the uploader's thumbnail. Some videos may not have one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = middleFrameThumbnails, onCheckedChange = onMiddleFrameThumbnailsChange)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your data", style = MaterialTheme.typography.titleMedium)
                    Text("Likes, Watch later and watch history are stored locally. No account or cloud sync is used.")
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Watch history")
                        Text(historyCount.toString(), style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedButton(onClick = { showClearDialog = true }, enabled = historyCount > 0) {
                        Text("Clear watch history")
                    }
                    if (cleared) Text("Watch history cleared.", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Catalogue", style = MaterialTheme.typography.titleMedium)
                    val current = dataset
                    if (current == null) {
                        Text("Dataset information is not available yet.")
                    } else {
                        StatLine("Videos", current.videoCount.toString())
                        StatLine("Hacker News mentions", current.mentionCount.toString())
                        StatLine("Related-video links", current.relatedCount.toString())
                        StatLine("Export date", current.exportDate)
                        StatLine("Imported", DateFormat.getDateTimeInstance().format(Date(current.importedAtEpochMillis)))
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("About NerdTube", style = MaterialTheme.typography.titleMedium)
                    Text("A video discovery app for curious minds. Video recommendations are derived from the HackerTube dataset and Hacker News discussions.")
                    Text("Dataset: HackerTube and open-index/hacker-news. Licensed under ODC-By 1.0. Hacker News comments remain the work of their authors.")
                    Text("NerdTube is independent and is not affiliated with HackerTube, Hacker News, Y Combinator, YouTube or Google.")
                    Text("Playback is provided by YouTube's official privacy-enhanced embed. NerdTube does not download or re-host videos.")
                }
            }
        }
        item {
            Text("NerdTube ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
