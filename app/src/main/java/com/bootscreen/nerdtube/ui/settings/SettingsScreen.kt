package com.bootscreen.nerdtube.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.BuildConfig
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueMetaResponse
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    middleFrameThumbnails: Boolean,
    onMiddleFrameThumbnailsChange: (Boolean) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    apiBaseUrl: String,
    onApiBaseUrlChange: (String) -> Unit
) {
    var meta by remember { mutableStateOf<CatalogueMetaResponse?>(null) }
    var serverStatus by remember { mutableStateOf<String?>(null) }
    var urlDraft by remember(apiBaseUrl) { mutableStateOf(apiBaseUrl) }
    var testingServer by remember { mutableStateOf(false) }
    var historyCount by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao, repository, apiBaseUrl) {
        historyCount = runCatching { dao.historyCount() }.getOrDefault(0)
        runCatching { repository.meta() }
            .onSuccess {
                meta = it
                serverStatus = "Connected (${it.videoCount} videos)"
            }
            .onFailure {
                meta = null
                serverStatus = "Offline / unreachable"
            }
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Catalogue, search, and recommendations are fetched online. Your personal library stays on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            SettingsCard(title = "Catalogue server") {
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("API Base URL") },
                    placeholder = { Text(AppPreferences.DEFAULT_API_BASE_URL) },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            onApiBaseUrlChange(urlDraft)
                            testingServer = true
                            serverStatus = "Testing…"
                            scope.launch {
                                runCatching { repository.meta() }
                                    .onSuccess {
                                        meta = it
                                        serverStatus = "Connected (${it.videoCount} videos)"
                                    }
                                    .onFailure { err ->
                                        meta = null
                                        serverStatus = err.message ?: "Connection failed"
                                    }
                                testingServer = false
                            }
                        },
                        enabled = !testingServer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (testingServer) "Checking…" else "Save & test")
                    }
                    if (urlDraft != AppPreferences.DEFAULT_API_BASE_URL) {
                        OutlinedButton(
                            onClick = {
                                urlDraft = AppPreferences.DEFAULT_API_BASE_URL
                                onApiBaseUrlChange(AppPreferences.DEFAULT_API_BASE_URL)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text("Reset")
                        }
                    }
                }
                if (serverStatus != null) {
                    Text(
                        serverStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (meta != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            SettingsCard(title = "Appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Theme", style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = themeMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onThemeModeChange(mode) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                    shadowElevation = if (selected) 2.dp else 0.dp
                                ) {
                                    Box(
                                        Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Show a frame from the video", style = MaterialTheme.typography.bodyMedium)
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
        item {
            SettingsCard(title = "Your data") {
                Text(
                    "Likes, Watch later and watch history are stored locally. No account or cloud sync is used.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Watch history", style = MaterialTheme.typography.bodyMedium)
                    Text(historyCount.toString(), style = MaterialTheme.typography.titleSmall)
                }
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    enabled = historyCount > 0,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Clear watch history")
                }
                if (cleared) {
                    Text("Watch history cleared.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            SettingsCard(title = "Online catalogue") {
                val current = meta
                if (current == null) {
                    Text("Connect to a NerdTube server to view catalogue stats.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    StatLine("Videos", current.videoCount.toString())
                    StatLine("Hacker News mentions", current.mentionCount.toString())
                    StatLine("Recommenders", current.recommendersCount.toString())
                }
            }
        }
        item {
            SettingsCard(title = "About NerdTube") {
                Text(
                    "A video discovery app for curious minds. Video recommendations are derived from the HackerTube dataset and Hacker News discussions.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Dataset: HackerTube and open-index/hacker-news. Licensed under ODC-By 1.0. Hacker News comments remain the work of their authors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "NerdTube is independent and is not affiliated with HackerTube, Hacker News, Y Combinator, YouTube or Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Playback is provided by YouTube's official privacy-enhanced embed. NerdTube does not download or re-host videos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Text(
                "NerdTube ${BuildConfig.VERSION_NAME}",
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
