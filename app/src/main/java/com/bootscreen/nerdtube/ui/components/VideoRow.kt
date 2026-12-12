package com.bootscreen.nerdtube.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bootscreen.nerdtube.data.VideoEntity

@Composable
fun VideoRow(video: VideoEntity, onClick: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)) {
        AsyncImage(
            model = "https://i.ytimg.com/vi/" + video.vid + "/hqdefault.jpg",
            contentDescription = "Thumbnail for " + video.title,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(8.dp))
        Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
        if (video.channel.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(video.channel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Spacer(Modifier.height(4.dp))
        val metadata = listOfNotNull(
            video.contentType.takeIf { it.isNotBlank() }?.replaceFirstChar { c -> c.uppercase() },
            video.primaryTopic.takeIf { it.isNotBlank() },
            video.hnRecommenders.toString() + " recommenders"
        ).joinToString(" · ")
        Text(metadata, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
