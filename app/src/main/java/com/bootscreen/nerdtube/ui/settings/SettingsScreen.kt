package com.bootscreen.nerdtube.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.ui.components.LiquidGlassPillButton
import com.bootscreen.nerdtube.ui.home.YtChip
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    dao: NerdTubeDao,
    repository: CatalogueRepository,
    middleFrameThumbnails: Boolean,
    onMiddleFrameThumbnailsChange: (Boolean) -> Unit,
    compactFeed: Boolean,
    onCompactFeedChange: (Boolean) -> Unit,
    autoplay: Boolean,
    onAutoplayChange: (Boolean) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    var historyCount by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao) {
        historyCount = runCatching { dao.historyCount() }.getOrDefault(0)
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear watch history?") },
            text = { Text("Liked videos and saved items remain in your Library.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { dao.clearHistory() }.onSuccess {
                            historyCount = 0
                            statusMessage = "Watch history cleared."
                            showClearDialog = false
                        }
                    }
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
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
            SettingsToggleRow(
                title = "Compact feed",
                subtitle = "Show smaller horizontal cards on Home",
                checked = compactFeed,
                onCheckedChange = onCompactFeedChange
            )
            SettingsToggleRow(
                title = "Video frame thumbnails",
                subtitle = "Use a frame from inside each video",
                checked = middleFrameThumbnails,
                onCheckedChange = onMiddleFrameThumbnailsChange
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Playback")
            SettingsToggleRow(
                title = "Autoplay on open",
                subtitle = "Start playing automatically when opening a video",
                checked = autoplay,
                onCheckedChange = onAutoplayChange
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Storage & privacy")
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Likes, saved videos, and watch history stay on this device ($historyCount watched).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPillButton(
                        onClick = { if (historyCount > 0) showClearDialog = true }
                    ) {
                        Text("Clear history", style = MaterialTheme.typography.labelLarge)
                    }
                    LiquidGlassPillButton(
                        onClick = {
                            repository.clearCache()
                            statusMessage = "Feed cache cleared."
                        }
                    ) {
                        Text("Refresh cache", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPillButton(
                        onClick = {
                            scope.launch {
                                runCatching { dao.clearLikes() }.onSuccess {
                                    statusMessage = "Liked videos cleared."
                                }
                            }
                        }
                    ) {
                        Text("Clear likes", style = MaterialTheme.typography.labelLarge)
                    }
                    LiquidGlassPillButton(
                        onClick = {
                            scope.launch {
                                runCatching { dao.clearWatchLater() }.onSuccess {
                                    statusMessage = "Saved downloads cleared."
                                }
                            }
                        }
                    ) {
                        Text("Clear saved", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (statusMessage != null) {
                    Text(
                        statusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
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
                    "Curated long-form video discovery. No ads, no Shorts, no tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
