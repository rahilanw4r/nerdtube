package com.bootscreen.nerdtube.ui.detail

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.data.formatDuration
import com.bootscreen.nerdtube.player.PlayerController
import com.bootscreen.nerdtube.ui.components.ChannelAvatar
import com.bootscreen.nerdtube.ui.components.CompactVideoRow
import com.bootscreen.nerdtube.ui.components.LiquidGlassPillButton
import com.bootscreen.nerdtube.ui.components.VideoCardActions
import kotlinx.coroutines.launch

private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SLEEP_OPTIONS = listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    preferences: AppPreferences,
    playerController: PlayerController,
    inPipMode: Boolean,
    actions: VideoCardActions,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onEnterPip: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val playerState by playerController.state.collectAsStateWithLifecycle()
    val fullscreenView by playerController.fullscreenView.collectAsStateWithLifecycle()
    val current = playerState.currentVideo ?: return
    val vid = current.vid

    var detailVideo by remember(vid) { mutableStateOf<VideoItem?>(current) }
    var relatedVideos by remember(vid) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLiked by remember(vid) { mutableStateOf(false) }
    var isWatchLater by remember(vid) { mutableStateOf(false) }
    var descriptionExpanded by remember(vid) { mutableStateOf(false) }
    var showPlayerSettingsSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val isFullscreen = fullscreenView != null || isLandscape || inPipMode

    // Rotate to landscape when YouTube native fullscreen is entered
    LaunchedEffect(fullscreenView != null) {
        val activity = context as? Activity ?: return@LaunchedEffect
        activity.requestedOrientation = if (fullscreenView != null) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Hide system bars in fullscreen / landscape / HTML5 custom view
    DisposableEffect(isFullscreen, inPipMode) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen && !inPipMode) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Keep screen on during active playback if enabled
    DisposableEffect(preferences.keepScreenOn, playerState.isPlaying) {
        val window = (context as? Activity)?.window
        if (preferences.keepScreenOn && playerState.isPlaying) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(vid) {
        runCatching { repository.videoDetail(vid) }.onSuccess { detail ->
            detailVideo = detail.video
        }
        relatedVideos = runCatching { repository.relatedVideos(vid, limit = 10) }.getOrDefault(emptyList())
        val saved = runCatching { dao.libraryEntry(vid) }.getOrNull()
        isLiked = saved?.likedAt != null
        isWatchLater = saved?.watchLaterAt != null
    }

    if (fullscreenView != null) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        fullscreenView?.let { v ->
                            (v.parent as? ViewGroup)?.removeView(v)
                            addView(
                                v,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val item = detailVideo ?: current

    if (showPlayerSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showPlayerSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Playback speed", style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SPEED_OPTIONS.forEach { spd ->
                        FilterChip(
                            selected = playerState.playbackSpeed == spd,
                            onClick = { playerController.setPlaybackSpeed(spd) },
                            label = { Text("${spd}x") }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Bedtime, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Sleep timer", style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SLEEP_OPTIONS.forEach { (mins, label) ->
                        FilterChip(
                            selected = (mins == 0 && playerState.sleepTimerMinutesRemaining == 0) ||
                                (mins > 0 && playerState.sleepTimerMinutesRemaining > 0 &&
                                    playerState.sleepTimerMinutesRemaining <= mins),
                            onClick = {
                                playerController.setSleepTimer(mins)
                                onShowToast(if (mins > 0) "Sleep timer set for $mins min" else "Sleep timer off")
                            },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)

                ListItem(
                    headlineContent = { Text("Playback queue (${playerState.queue.size})") },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showPlayerSettingsSheet = false
                        onOpenQueue()
                    }
                )

                if (preferences.pipEnabled) {
                    ListItem(
                        headlineContent = { Text("Picture-in-picture") },
                        leadingContent = { Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showPlayerSettingsSheet = false
                            onEnterPip()
                        }
                    )
                }

                ListItem(
                    headlineContent = { Text("Open in YouTube") },
                    supportingContent = { Text("Watch with native app captions & quality") },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showPlayerSettingsSheet = false
                        openExternal(context, "https://www.youtube.com/watch?v=$vid")
                    }
                )
            }
        }
    }

    if (isFullscreen) {
        // SharedWebView in NerdTubeApp fills the entire screen in landscape/PiP.
        Box(Modifier.fillMaxSize().background(Color.Transparent))
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Clean 44.dp header bar above the video (zero overlap with YouTube's CC/Gear/Title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCollapse, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = item.channel.ifBlank { "Now playing" },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            )
            IconButton(onClick = { playerController.previous() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { playerController.next() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpenQueue, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Queue",
                    modifier = Modifier.size(19.dp)
                )
            }
            if (preferences.pipEnabled) {
                IconButton(onClick = onEnterPip, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Outlined.PictureInPictureAlt,
                        contentDescription = "Picture in picture",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = { showPlayerSettingsSheet = true }, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = "Player settings",
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // 16:9 slot where NerdTubeApp's SharedWebView sits (or error overlay if embed fails)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (playerState.errorMessage != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        playerState.errorMessage.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { playerController.openWebFallback(vid) },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Play in web view")
                        }
                        OutlinedButton(
                            onClick = { openExternal(context, "https://www.youtube.com/watch?v=$vid") },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Open in YouTube", color = Color.White)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)

                    val subline = listOfNotNull(
                        item.contentType.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                        item.level.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                        formatDuration(item.durationSeconds).takeIf { it.isNotEmpty() },
                        item.hnRecommenders.takeIf { it > 0 }?.let { "$it picks" }
                    ).joinToString(" · ")
                    if (subline.isNotBlank()) {
                        Text(
                            subline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (item.channel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChannelAvatar(item.channel, modifier = Modifier.size(34.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.channel, style = MaterialTheme.typography.titleSmall)
                                if (item.primaryTopic.isNotBlank()) {
                                    Text(
                                        item.primaryTopic,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassPillButton(
                            active = isLiked,
                            onClick = {
                                scope.launch {
                                    if (isLiked) dao.removeLike(item.vid)
                                    else dao.addLike(item)
                                    isLiked = !isLiked
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(if (isLiked) "Liked" else "Like", style = MaterialTheme.typography.labelLarge)
                        }

                        LiquidGlassPillButton(
                            active = isWatchLater,
                            onClick = {
                                scope.launch {
                                    if (isWatchLater) dao.removeWatchLater(item.vid)
                                    else dao.addWatchLater(item)
                                    isWatchLater = !isWatchLater
                                    onShowToast(if (isWatchLater) "Saved to Watch later" else "Removed from Watch later")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(if (isWatchLater) "Saved" else "Watch later", style = MaterialTheme.typography.labelLarge)
                        }

                        LiquidGlassPillButton(
                            onClick = {
                                playerController.addToQueue(item)
                                onShowToast("Added to queue")
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Queue", style = MaterialTheme.typography.labelLarge)
                        }

                        LiquidGlassPillButton(onClick = { onAddToPlaylist(item) }) {
                            Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Playlist", style = MaterialTheme.typography.labelLarge)
                        }

                        LiquidGlassPillButton(
                            onClick = { openExternal(context, "https://www.youtube.com/watch?v=$vid") }
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Open in YouTube", style = MaterialTheme.typography.labelLarge)
                        }

                        LiquidGlassPillButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, item.title)
                                    putExtra(Intent.EXTRA_TEXT, "${item.title}\nhttps://www.youtube.com/watch?v=${item.vid}")
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share video"))
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Share", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    val cleanSummary = item.summary.trim()
                    val cleanWhy = sanitizeCommunityText(item.whyHn)
                    val primaryDesc = cleanSummary.ifBlank { cleanWhy }
                    if (primaryDesc.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { descriptionExpanded = !descriptionExpanded }
                                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("About this video", style = MaterialTheme.typography.titleSmall)
                                    Icon(
                                        if (descriptionExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = primaryDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = if (descriptionExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (descriptionExpanded) {
                                    if (cleanWhy.isNotBlank() && cleanWhy != primaryDesc) {
                                        Text(
                                            cleanWhy,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val quoteText = item.quote?.text
                                    if (!quoteText.isNullOrBlank()) {
                                        Text(
                                            "“$quoteText”",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (relatedVideos.isNotEmpty()) {
                item {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        "Related educational videos",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                items(relatedVideos, key = { "related-${it.vid}" }) { related ->
                    CompactVideoRow(
                        video = related,
                        actions = actions,
                        onClick = { actions.onPlay(related) }
                    )
                }
            }
        }
    }
}

private fun sanitizeCommunityText(raw: String): String =
    raw.trim()
        .replace(Regex("\\bHN's\\b"), "The community's")
        .replace(Regex("\\bHN\\b"), "the community")
        .replace(Regex("\\bHacker News\\b", RegexOption.IGNORE_CASE), "the community")
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

private fun openExternal(context: android.content.Context, url: String) {
    if (url.isBlank()) return
    val uri = runCatching { url.toUri() }.getOrNull() ?: return
    val allowedHosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be")
    val host = uri.host?.lowercase() ?: return
    if (uri.scheme != "https" || host !in allowedHosts) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}
