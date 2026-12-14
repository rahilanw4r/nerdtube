package com.bootscreen.nerdtube.ui.detail

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.bootscreen.nerdtube.ui.player.PlayerSettingsSheet
import com.bootscreen.nerdtube.ui.player.SettingsSheetPage
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    preferences: AppPreferences,
    playerController: PlayerController,
    inPipMode: Boolean,
    collapseProgress: Float,
    isFullscreenRequested: Boolean,
    showSettingsSheet: Boolean,
    settingsSheetInitialPage: SettingsSheetPage,
    onDismissSettingsSheet: () -> Unit,
    onExitFullscreen: () -> Unit,
    actions: VideoCardActions,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onEnterPip: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val playerState by playerController.state.collectAsStateWithLifecycle()
    val current = playerState.currentVideo ?: return
    val vid = current.vid

    var detailVideo by remember(vid) { mutableStateOf<VideoItem?>(current) }
    var relatedVideos by remember(vid) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLiked by remember(vid) { mutableStateOf(false) }
    var isWatchLater by remember(vid) { mutableStateOf(false) }
    var descriptionExpanded by remember(vid) { mutableStateOf(false) }
    var moreActionsExpanded by remember(vid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val isFullscreen = isFullscreenRequested || isLandscape || inPipMode

    BackHandler(enabled = isFullscreenRequested && !inPipMode) {
        onExitFullscreen()
    }

    LaunchedEffect(isFullscreenRequested) {
        val activity = context as? Activity ?: return@LaunchedEffect
        activity.requestedOrientation = if (isFullscreenRequested) {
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

    if (showSettingsSheet) {
        PlayerSettingsSheet(
            state = playerState,
            initialPage = settingsSheetInitialPage,
            onDismiss = onDismissSettingsSheet,
            onSelectQuality = { playerController.setQuality(it) },
            onSelectSpeed = { playerController.setPlaybackSpeed(it) },
            onSelectCaptionTrack = { playerController.selectCaptionTrack(it) },
            onSelectTranslationLanguage = { playerController.selectTranslationLanguage(it) },
            onSelectCaptionFontSize = { playerController.setCaptionFontSize(it) },
            onToggleLoop = { playerController.setLoopVideo(it) },
            onSelectSleepTimer = { playerController.setSleepTimer(it) },
            onOpenInYouTube = { openExternal(context, "https://www.youtube.com/watch?v=$vid") },
            onShowToast = onShowToast
        )
    }

    if (isFullscreen) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }

    val item = detailVideo ?: current
    val contentAlpha = (1f - collapseProgress * 2.2f).coerceIn(0f, 1f)
    val backgroundAlpha = (1f - collapseProgress).coerceIn(0f, 1f)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = backgroundAlpha))
            .statusBarsPadding()
    ) {
        // 16:9 slot where NerdTubeApp's SharedWebView + PlayerControlsOverlay sit
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(if (collapseProgress < 0.05f) Color.Black else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (playerState.errorMessage != null && collapseProgress < 0.1f) {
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

        if (contentAlpha > 0.01f) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = contentAlpha },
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

                            LiquidGlassPillButton(onClick = onOpenQueue) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Queue", style = MaterialTheme.typography.labelLarge)
                            }

                            LiquidGlassPillButton(onClick = { onAddToPlaylist(item) }) {
                                Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Playlist", style = MaterialTheme.typography.labelLarge)
                            }

                            Box {
                                LiquidGlassPillButton(onClick = { moreActionsExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("More", style = MaterialTheme.typography.labelLarge)
                                }
                                DropdownMenu(
                                    expanded = moreActionsExpanded,
                                    onDismissRequest = { moreActionsExpanded = false }
                                ) {
                                    if (preferences.pipEnabled) {
                                        DropdownMenuItem(
                                            text = { Text("Picture-in-picture") },
                                            leadingIcon = { Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = null) },
                                            onClick = {
                                                moreActionsExpanded = false
                                                onEnterPip()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Open in YouTube") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                                        onClick = {
                                            moreActionsExpanded = false
                                            openExternal(context, "https://www.youtube.com/watch?v=$vid")
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share video") },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        onClick = {
                                            moreActionsExpanded = false
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, item.title)
                                                putExtra(Intent.EXTRA_TEXT, "${item.title}\nhttps://www.youtube.com/watch?v=${item.vid}")
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(shareIntent, "Share video"))
                                            }
                                        }
                                    )
                                }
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
