package com.bootscreen.nerdtube.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.bootscreen.nerdtube.data.LibraryEntryEntity
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.PlaylistEntity
import com.bootscreen.nerdtube.data.PlaylistItemEntity
import com.bootscreen.nerdtube.data.formatDuration
import com.bootscreen.nerdtube.player.PlayerController
import com.bootscreen.nerdtube.ui.components.CompactVideoRow
import com.bootscreen.nerdtube.ui.components.EmptyStateView
import com.bootscreen.nerdtube.ui.components.VideoCardActions
import com.bootscreen.nerdtube.ui.home.YtChip
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    dao: NerdTubeDao,
    playerController: PlayerController,
    actions: VideoCardActions
) {
    val tabs = listOf("Playlists", "Watch later", "Liked", "History", "Stats")
    var selectedTab by remember { mutableIntStateOf(0) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf<List<LibraryEntryEntity>>(emptyList()) }
    var playlists by remember { mutableStateOf<List<PlaylistEntity>>(emptyList()) }
    var activePlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var activePlaylistItems by remember { mutableStateOf<List<PlaylistItemEntity>>(emptyList()) }
    var libraryQuery by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistNameDraft by remember { mutableStateOf("") }
    var playlistSubjectDraft by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedTab, refreshKey, activePlaylist, dao) {
        loading = true
        when {
            activePlaylist != null -> {
                activePlaylistItems = runCatching { dao.playlistItems(activePlaylist!!.id) }.getOrDefault(emptyList())
            }
            selectedTab == 0 -> {
                playlists = runCatching { dao.playlists() }.getOrDefault(emptyList())
            }
            selectedTab == 1 -> {
                entries = runCatching { dao.watchLaterVideos() }.getOrDefault(emptyList())
            }
            selectedTab == 2 -> {
                entries = runCatching { dao.likedVideos() }.getOrDefault(emptyList())
            }
            selectedTab == 3 -> {
                entries = runCatching { dao.watchHistory() }.getOrDefault(emptyList())
            }
            selectedTab == 4 -> {
                entries = runCatching { dao.allLibraryEntries() }.getOrDefault(emptyList())
            }
        }
        loading = false
    }

    if (showCreatePlaylist || editingPlaylist != null) {
        val editing = editingPlaylist
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false; editingPlaylist = null },
            title = { Text(if (editing == null) "New learning playlist" else "Rename playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = playlistNameDraft,
                        onValueChange = { playlistNameDraft = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = playlistSubjectDraft,
                        onValueChange = { playlistSubjectDraft = it },
                        label = { Text("Subject (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = playlistNameDraft.trim().isNotEmpty(),
                    onClick = {
                        scope.launch {
                            if (editing == null) {
                                dao.insertPlaylist(
                                    PlaylistEntity(
                                        name = playlistNameDraft.trim(),
                                        subject = playlistSubjectDraft.trim()
                                    )
                                )
                            } else {
                                dao.updatePlaylist(
                                    editing.id,
                                    playlistNameDraft.trim(),
                                    playlistSubjectDraft.trim()
                                )
                                if (activePlaylist?.id == editing.id) {
                                    activePlaylist = editing.copy(
                                        name = playlistNameDraft.trim(),
                                        subject = playlistSubjectDraft.trim()
                                    )
                                }
                            }
                            showCreatePlaylist = false
                            editingPlaylist = null
                            refreshKey++
                        }
                    }
                ) { Text(if (editing == null) "Create" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false; editingPlaylist = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val openPlaylist = activePlaylist
    if (openPlaylist != null) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { activePlaylist = null }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column(Modifier.weight(1f)) {
                    Text(openPlaylist.name, style = MaterialTheme.typography.titleLarge)
                    if (openPlaylist.subject.isNotBlank()) {
                        Text(openPlaylist.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = {
                    playlistNameDraft = openPlaylist.name
                    playlistSubjectDraft = openPlaylist.subject
                    editingPlaylist = openPlaylist
                }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Rename")
                }
                IconButton(onClick = {
                    scope.launch {
                        dao.deletePlaylistItems(openPlaylist.id)
                        dao.deletePlaylist(openPlaylist.id)
                        activePlaylist = null
                        refreshKey++
                    }
                }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete playlist")
                }
            }
            if (activePlaylistItems.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { playerController.playPlaylist(activePlaylistItems.map { it.toVideoItem() }, shuffle = false) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play all")
                    }
                    OutlinedButton(
                        onClick = { playerController.playPlaylist(activePlaylistItems.map { it.toVideoItem() }, shuffle = true) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }
            if (activePlaylistItems.isEmpty()) {
                EmptyStateView(
                    icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    title = "Playlist is empty",
                    subtitle = "Use the 3-dot menu on any video to add it here."
                )
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                    itemsIndexed(activePlaylistItems, key = { _, item -> item.vid }) { index, item ->
                        CompactVideoRow(
                            video = item.toVideoItem(),
                            onClick = { actions.onPlay(item.toVideoItem()) },
                            trailing = {
                                Row {
                                    if (index > 0) {
                                        IconButton(onClick = {
                                            scope.launch {
                                                val prev = activePlaylistItems[index - 1]
                                                dao.updatePlaylistItemPosition(openPlaylist.id, item.vid, index - 1)
                                                dao.updatePlaylistItemPosition(openPlaylist.id, prev.vid, index)
                                                refreshKey++
                                            }
                                        }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (index < activePlaylistItems.lastIndex) {
                                        IconButton(onClick = {
                                            scope.launch {
                                                val next = activePlaylistItems[index + 1]
                                                dao.updatePlaylistItemPosition(openPlaylist.id, item.vid, index + 1)
                                                dao.updatePlaylistItemPosition(openPlaylist.id, next.vid, index)
                                                refreshKey++
                                            }
                                        }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            dao.removePlaylistItem(openPlaylist.id, item.vid)
                                            refreshKey++
                                        }
                                    }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, label ->
                YtChip(
                    label = label,
                    selected = selectedTab == index,
                    onClick = { selectedTab = index; libraryQuery = "" }
                )
            }
        }

        if (selectedTab in 1..3 && entries.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = libraryQuery,
                    onValueChange = { libraryQuery = it },
                    placeholder = { Text("Filter library…") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                )
                if (selectedTab == 3) {
                    TextButton(onClick = {
                        scope.launch {
                            dao.clearHistory()
                            refreshKey++
                        }
                    }) { Text("Clear") }
                }
            }
        }

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
            }
            selectedTab == 0 -> {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playlistNameDraft = ""
                                    playlistSubjectDraft = ""
                                    showCreatePlaylist = true
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Create learning playlist", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                    }
                    if (playlists.isEmpty()) {
                        item {
                            Text(
                                "Organize educational videos into focused subject collections.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activePlaylist = pl },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, contentDescription = null)
                                    Column(Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                        if (pl.subject.isNotBlank()) {
                                            Text(pl.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            selectedTab == 4 -> {
                val watched = entries.filter { it.lastWatchedAt != null }
                val totalSeconds = watched.sumOf { it.positionSeconds }
                val completed = watched.count { it.durationSeconds > 0 && it.positionSeconds >= it.durationSeconds - 20 }
                val topSubjects = watched
                    .mapNotNull { it.primaryTopic.takeIf { t -> t.isNotBlank() } }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(5)

                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Local learning statistics", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Calculated privately on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatLine("Videos watched", watched.size.toString())
                                StatLine("Videos completed", completed.toString())
                                StatLine("Tracked watch time", formatDuration(totalSeconds).ifBlank { "0:00" })
                                StatLine("Liked videos", entries.count { it.likedAt != null }.toString())
                                StatLine("Watch later", entries.count { it.watchLaterAt != null }.toString())
                            }
                        }
                    }
                    if (topSubjects.isNotEmpty()) {
                        item {
                            Text("Recent subjects", style = MaterialTheme.typography.titleSmall)
                        }
                        items(topSubjects) { (subject, count) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(subject, style = MaterialTheme.typography.bodyMedium)
                                Text("$count videos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            else -> {
                val filtered = remember(entries, libraryQuery) {
                    val q = libraryQuery.trim().lowercase()
                    if (q.isEmpty()) entries
                    else entries.filter {
                        it.title.lowercase().contains(q) ||
                            it.channel.lowercase().contains(q) ||
                            it.primaryTopic.lowercase().contains(q)
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        title = when (selectedTab) {
                            1 -> "Nothing saved for Watch later"
                            2 -> "No liked videos yet"
                            else -> "Watch history is empty"
                        },
                        subtitle = "Videos you save, like, or watch appear here locally."
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(filtered, key = { it.vid }) { entry ->
                            val video = entry.toVideoItem()
                            CompactVideoRow(
                                video = video,
                                progressFraction = entry.progressFraction,
                                onClick = { actions.onPlay(video) },
                                trailing = {
                                    IconButton(onClick = {
                                        scope.launch {
                                            when (selectedTab) {
                                                1 -> dao.removeWatchLater(video.vid)
                                                2 -> dao.removeLike(video.vid)
                                                else -> dao.clearHistoryFor(video.vid)
                                            }
                                            refreshKey++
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
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
