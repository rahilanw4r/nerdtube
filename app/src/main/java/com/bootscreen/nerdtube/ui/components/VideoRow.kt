package com.bootscreen.nerdtube.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bootscreen.nerdtube.R
import com.bootscreen.nerdtube.data.VideoEntity
import com.bootscreen.nerdtube.data.thumbnailUrl

@Composable
fun VideoRow(video: VideoEntity, onClick: () -> Unit = {}) {
    val context = LocalContext.current
    val middleFrame = LocalMiddleFrameThumbnails.current
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp, pressedElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbnailUrl(video.vid, middleFrame))
                    .crossfade(true)
                    .build(),
                placeholder = painterResource(R.drawable.thumbnail_placeholder),
                error = painterResource(R.drawable.thumbnail_placeholder),
                contentDescription = "Thumbnail for ${video.title}",
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                if (video.channel.isNotBlank()) {
                    Text(
                        video.channel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                val metadata = listOfNotNull(
                    video.contentType.takeIf { it.isNotBlank() }?.replaceFirstChar { c -> c.uppercase() },
                    video.primaryTopic.takeIf { it.isNotBlank() },
                    video.hnRecommenders.toString() + " recommenders"
                ).joinToString("  ·  ")
                Text(
                    metadata,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}
