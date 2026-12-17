package com.bootscreen.nerdtube.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.bootscreen.nerdtube.BuildConfig
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.player.PlayerTrackModels
import com.bootscreen.nerdtube.ui.components.LiquidGlassPillButton
import com.bootscreen.nerdtube.ui.home.YtChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SEEK_INTERVALS = listOf(5, 10, 15, 30)
private val SPEED_CHOICES = PlayerTrackModels.ALL_SPEED_OPTIONS

@OptIn(ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    dao: NerdTubeDao,
    repository: CatalogueRepository,
    preferences: AppPreferences,
    middleFrameThumbnails: Boolean,
    onMiddleFrameThumbnailsChange: (Boolean) -> Unit,
    compactFeed: Boolean,
    onCompactFeedChange: (Boolean) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChange: (Boolean) -> Unit,
    onOpenDeveloper: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var historyCount by remember { mutableIntStateOf(0) }
    var autoplayNext by remember { mutableStateOf(preferences.autoplayNext) }
    var rememberPosition by remember { mutableStateOf(preferences.rememberPosition) }
    var keepScreenOn by remember { mutableStateOf(preferences.keepScreenOn) }
    var pipEnabled by remember { mutableStateOf(preferences.pipEnabled) }
    var preferredSpeed by remember { mutableStateOf(preferences.preferredSpeed) }
    var seekInterval by remember { mutableIntStateOf(preferences.seekIntervalSeconds) }
    var pauseWatchHistory by remember { mutableStateOf(preferences.pauseWatchHistory) }
    var pauseSearchHistory by remember { mutableStateOf(preferences.pauseSearchHistory) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    LaunchedEffect(dao) {
        historyCount = runCatching { dao.historyCount() }.getOrDefault(0)
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all personal data?") },
            text = { Text("This deletes your watch history, search history, liked videos, Watch later list, and hidden preferences.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching {
                            dao.clearAllLibrary()
                            dao.clearSearchHistory()
                        }
                        historyCount = 0
                        showClearAllDialog = false
                        onShowToast("All personal data cleared")
                    }
                }) { Text("Clear all") }
            },
            dismissButton = { TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") } }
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
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsToggleRow(
                    title = "Dynamic colors",
                    subtitle = "Adapt accent colors to your wallpaper",
                    checked = dynamicColors,
                    onCheckedChange = onDynamicColorsChange
                )
            }
            SettingsToggleRow(
                title = "Compact interface",
                subtitle = "Use smaller horizontal cards on Home",
                checked = compactFeed,
                onCheckedChange = onCompactFeedChange
            )
            SettingsToggleRow(
                title = "Video frame thumbnails",
                subtitle = "Show a still from inside each video",
                checked = middleFrameThumbnails,
                onCheckedChange = onMiddleFrameThumbnailsChange
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Playback")
            SettingsToggleRow(
                title = "Autoplay next video",
                subtitle = "Automatically play the next video in queue",
                checked = autoplayNext,
                onCheckedChange = { autoplayNext = it; preferences.autoplayNext = it }
            )
            SettingsToggleRow(
                title = "Remember playback position",
                subtitle = "Resume videos where you left off",
                checked = rememberPosition,
                onCheckedChange = { rememberPosition = it; preferences.rememberPosition = it }
            )
            SettingsToggleRow(
                title = "Keep screen on",
                subtitle = "Prevent screen timeout while watching",
                checked = keepScreenOn,
                onCheckedChange = { keepScreenOn = it; preferences.keepScreenOn = it }
            )
            SettingsToggleRow(
                title = "Picture-in-Picture",
                subtitle = "Continue watching in a small window when leaving the app",
                checked = pipEnabled,
                onCheckedChange = { pipEnabled = it; preferences.pipEnabled = it }
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Default speed", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SPEED_CHOICES.forEach { spd ->
                        YtChip(
                            label = if (spd == 1.0f) "Normal" else "${spd}x",
                            selected = kotlin.math.abs(preferredSpeed - spd) < 0.01f,
                            onClick = { preferredSpeed = spd; preferences.preferredSpeed = spd }
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Double-tap seek interval", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SEEK_INTERVALS.forEach { secs ->
                        YtChip(
                            label = "${secs}s",
                            selected = seekInterval == secs,
                            onClick = { seekInterval = secs; preferences.seekIntervalSeconds = secs }
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Privacy")
            SettingsToggleRow(
                title = "Pause watch history",
                subtitle = "Stop recording watched videos and playback positions",
                checked = pauseWatchHistory,
                onCheckedChange = { pauseWatchHistory = it; preferences.pauseWatchHistory = it }
            )
            SettingsToggleRow(
                title = "Pause search history",
                subtitle = "Stop saving local search queries",
                checked = pauseSearchHistory,
                onCheckedChange = { pauseSearchHistory = it; preferences.pauseSearchHistory = it }
            )
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "All personal data stays on this device ($historyCount watched).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPillButton(onClick = {
                        scope.launch {
                            dao.clearHistory()
                            historyCount = 0
                            onShowToast("Watch history cleared")
                        }
                    }) { Text("Clear watch history", style = MaterialTheme.typography.labelLarge) }

                    LiquidGlassPillButton(onClick = {
                        scope.launch {
                            dao.clearSearchHistory()
                            onShowToast("Search history cleared")
                        }
                    }) { Text("Clear search history", style = MaterialTheme.typography.labelLarge) }

                    LiquidGlassPillButton(onClick = {
                        scope.launch {
                            dao.resetHiddenRecommendations()
                            onShowToast("Hidden recommendations restored")
                        }
                    }) { Text("Reset hidden", style = MaterialTheme.typography.labelLarge) }
                }
                LiquidGlassPillButton(onClick = { showClearAllDialog = true }) {
                    Text("Clear all personal data", style = MaterialTheme.typography.labelLarge)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Storage")
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPillButton(onClick = {
                    scope.launch {
                        val loader = Coil.imageLoader(context)
                        loader.memoryCache?.clear()
                        withContext(Dispatchers.IO) {
                            loader.diskCache?.clear()
                        }
                        onShowToast("Thumbnail cache cleared")
                    }
                }) { Text("Clear thumbnail cache", style = MaterialTheme.typography.labelLarge) }

                LiquidGlassPillButton(onClick = {
                    repository.clearCache()
                    onShowToast("Metadata cache cleared")
                }) { Text("Clear metadata cache", style = MaterialTheme.typography.labelLarge) }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        }

        item {
            SectionHeader("Developer & Support")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDeveloper)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = "Developer",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Developer", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Creator & Developer · @RahilAnw4r",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open Creator & Developer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline
            )
        }

        item {
            SectionHeader("About")
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("NerdTube ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Discover. Watch. Learn. Organize.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Catalogue metadata powered by HackerTube (ODC-By 1.0). Not affiliated with HackerTube, Hacker News, YouTube or Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Licence: Apache-2.0 Open Source",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { openHttpsExternal(context, DeveloperLinks.PRIVACY_POLICY) }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Privacy Policy", style = MaterialTheme.typography.bodyMedium)
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open Privacy Policy",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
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
