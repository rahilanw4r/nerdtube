package com.bootscreen.nerdtube.ui.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.BuildConfig
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueMetaResponse
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.ui.home.YtChip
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
            text = { Text("Liked videos and Watch later items remain saved.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { dao.clearHistory() }.onSuccess {
                            historyCount = 0
                            cleared = true
                            showClearDialog = false
                        }
                    }
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            SectionHeader("Appearance")
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    YtChip(
                        label = mode.label,
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) }
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Video frame thumbnails", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Show a still from the middle of each video",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = middleFrameThumbnails, onCheckedChange = onMiddleFrameThumbnailsChange)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Catalogue server")
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    label = { Text("API URL") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onApiBaseUrlChange(urlDraft)
                            testingServer = true
                            serverStatus = "Checking…"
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
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(if (testingServer) "Checking…" else "Save & test")
                    }
                    if (urlDraft != AppPreferences.DEFAULT_API_BASE_URL) {
                        OutlinedButton(
                            onClick = {
                                urlDraft = AppPreferences.DEFAULT_API_BASE_URL
                                onApiBaseUrlChange(AppPreferences.DEFAULT_API_BASE_URL)
                            },
                            shape = RoundedCornerShape(50)
                        ) { Text("Reset") }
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
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("History & privacy")
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Likes, Watch later, and watch history stay on this device ($historyCount watched).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    enabled = historyCount > 0,
                    shape = RoundedCornerShape(50)
                ) { Text("Clear watch history") }
                if (cleared) {
                    Text("Watch history cleared.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("About")
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("NerdTube ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Powered by HackerTube (ODC-By 1.0) and YouTube privacy-enhanced embeds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
