package com.bootscreen.nerdtube.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bootscreen.nerdtube.R
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.data.formatDuration
import com.bootscreen.nerdtube.data.formatPublishedYear
import com.bootscreen.nerdtube.data.formatViews
import com.bootscreen.nerdtube.data.thumbnailUrl

data class VideoCardActions(
    val onPlay: (VideoItem) -> Unit,
    val onPlayNext: ((VideoItem) -> Unit)? = null,
    val onAddToQueue: ((VideoItem) -> Unit)? = null,
    val onWatchLater: ((VideoItem) -> Unit)? = null,
    val onAddToPlaylist: ((VideoItem) -> Unit)? = null,
    val onShare: ((VideoItem) -> Unit)? = null,
    val onHideRecommendation: ((VideoItem) -> Unit)? = null
)

@Composable
fun VideoRow(
    video: VideoItem,
    progressFraction: Float = 0f,
    actions: VideoCardActions? = null,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clickable(onClick = onClick),
            showDuration = true
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            ChannelAvatar(
                name = video.channel.ifBlank { video.primaryTopic },
                modifier = Modifier.size(36.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildMetadataLine(video)
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (actions != null) {
                VideoContextMenuButton(video = video, actions = actions)
            }
        }
    }
}

@Composable
fun CompactVideoRow(
    video: VideoItem,
    progressFraction: Float = 0f,
    actions: VideoCardActions? = null,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        VideoThumbnailBox(
            video = video,
            progressFraction = progressFraction,
            modifier = Modifier
                .width(152.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick),
            showDuration = true
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (video.channel.isNotBlank()) {
                Text(
                    text = video.channel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val sub = listOfNotNull(
                formatViews(video.views).takeIf { it.isNotEmpty() },
                formatPublishedYear(video.published).takeIf { it.isNotEmpty() },
                video.primaryTopic.takeIf { it.isNotBlank() }
            ).take(2).joinToString(" · ")
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (actions != null) {
            VideoContextMenuButton(video = video, actions = actions)
        }
    }
}

@Composable
fun VideoContextMenuButton(video: VideoItem, actions: VideoCardActions) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = "More options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Play") },
                onClick = { expanded = false; actions.onPlay(video) }
            )
            actions.onPlayNext?.let { fn ->
                DropdownMenuItem(
                    text = { Text("Play next") },
                    onClick = { expanded = false; fn(video) }
                )
            }
            actions.onAddToQueue?.let { fn ->
                DropdownMenuItem(
                    text = { Text("Add to queue") },
                    onClick = { expanded = false; fn(video) }
                )
            }
            actions.onWatchLater?.let { fn ->
                DropdownMenuItem(
                    text = { Text("Watch later") },
                    onClick = { expanded = false; fn(video) }
                )
            }
            actions.onAddToPlaylist?.let { fn ->
                DropdownMenuItem(
                    text = { Text("Add to playlist") },
                    onClick = { expanded = false; fn(video) }
                )
            }
            actions.onShare?.let { fn ->
                DropdownMenuItem(
                    text = { Text("Share") },
                    onClick = { expanded = false; fn(video) }
                )
            }
            actions.onHideRecommendation?.let { fn ->
                DropdownMenuItem(
                    text = { Text("Hide recommendation") },
                    onClick = { expanded = false; fn(video) }
                )
            }
        }
    }
}

@Composable
fun ChannelAvatar(name: String, modifier: Modifier = Modifier) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "N"
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun VideoThumbnailBox(
    video: VideoItem,
    modifier: Modifier = Modifier,
    progressFraction: Float = 0f,
    showDuration: Boolean = true
) {
    val context = LocalContext.current
    val middleFrame = LocalMiddleFrameThumbnails.current
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(thumbnailUrl(video.vid, middleFrame))
                .crossfade(150)
                .build(),
            placeholder = painterResource(R.drawable.thumbnail_placeholder),
            error = painterResource(R.drawable.thumbnail_placeholder),
            contentDescription = video.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        if (showDuration && video.durationSeconds > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = if (progressFraction > 0f) 8.dp else 6.dp, end = 6.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color(0xCC0F0F0F)
            ) {
                Text(
                    text = formatDuration(video.durationSeconds),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
        if (progressFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

private fun buildMetadataLine(video: VideoItem): String =
    listOfNotNull(
        video.channel.takeIf { it.isNotBlank() },
        formatViews(video.views).takeIf { it.isNotEmpty() },
        formatPublishedYear(video.published).takeIf { it.isNotEmpty() },
        video.hnRecommenders.takeIf { it > 0 }?.let { "$it picks" },
        video.primaryTopic.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
