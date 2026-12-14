package com.bootscreen.nerdtube.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.PlaylistEntity
import com.bootscreen.nerdtube.data.PlaylistItemEntity
import com.bootscreen.nerdtube.data.VideoItem
import kotlinx.coroutines.launch

@Composable
fun PlaylistPickerDialog(
    video: VideoItem,
    dao: NerdTubeDao,
    onDismiss: () -> Unit,
    onAdded: (String) -> Unit
) {
    var playlists by remember { mutableStateOf<List<PlaylistEntity>>(emptyList()) }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newSubject by remember { mutableStateOf(video.primaryTopic) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao) {
        playlists = runCatching { dao.playlists() }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (creating) "New learning playlist" else "Save to playlist") },
        text = {
            if (creating) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newSubject,
                        onValueChange = { newSubject = it },
                        label = { Text("Subject (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { creating = true }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Create new playlist", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                    }
                    if (playlists.isNotEmpty()) {
                        HorizontalDivider()
                        LazyColumn(Modifier.fillMaxWidth()) {
                            items(playlists, key = { it.id }) { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch {
                                                val pos = dao.nextPlaylistPosition(pl.id)
                                                dao.upsertPlaylistItem(
                                                    PlaylistItemEntity(
                                                        playlistId = pl.id,
                                                        vid = video.vid,
                                                        position = pos,
                                                        title = video.title,
                                                        channel = video.channel,
                                                        primaryTopic = video.primaryTopic,
                                                        contentType = video.contentType,
                                                        durationSeconds = video.durationSeconds,
                                                        views = video.views,
                                                        published = video.published
                                                    )
                                                )
                                                onAdded(pl.name)
                                            }
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, contentDescription = null)
                                    Column {
                                        Text(pl.name, style = MaterialTheme.typography.bodyMedium)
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
        },
        confirmButton = {
            if (creating) {
                TextButton(
                    enabled = newName.trim().isNotEmpty(),
                    onClick = {
                        scope.launch {
                            val name = newName.trim()
                            val id = dao.insertPlaylist(PlaylistEntity(name = name, subject = newSubject.trim()))
                            dao.upsertPlaylistItem(
                                PlaylistItemEntity(
                                    playlistId = id,
                                    vid = video.vid,
                                    position = 0,
                                    title = video.title,
                                    channel = video.channel,
                                    primaryTopic = video.primaryTopic,
                                    contentType = video.contentType,
                                    durationSeconds = video.durationSeconds,
                                    views = video.views,
                                    published = video.published
                                )
                            )
                            onAdded(name)
                        }
                    }
                ) { Text("Create & save") }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (creating) creating = false else onDismiss() }) {
                Text(if (creating) "Back" else "Cancel")
            }
        }
    )
}
