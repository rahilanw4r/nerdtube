package com.bootscreen.nerdtube.ui.detail

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SLEEP_OPTIONS = listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")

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

    var isFullscreenRequested by remember { mutableStateOf(false) }
    val isFullscreen = isFullscreenRequested || isLandscape || inPipMode

    var controlsVisible by remember(vid) { mutableStateOf(true) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var seekFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isSpeedBoostActive by remember { mutableStateOf(false) }
    var preBoostSpeed by remember { mutableFloatStateOf(playerState.playbackSpeed) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "playerDragY"
    )

    val scope = rememberCoroutineScope()

    // Exit fullscreen on system back before collapsing player
    BackHandler(enabled = isFullscreenRequested && !inPipMode) {
        isFullscreenRequested = false
    }

    // Apply requested orientation when user toggles fullscreen button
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

    // Hide system bars in fullscreen or landscape playback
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

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, playerState.isPlaying, isScrubbing, showSpeedMenu, showSleepMenu) {
        if (controlsVisible && playerState.isPlaying && !isScrubbing && !showSpeedMenu && !showSleepMenu) {
            delay(3200L)
            controlsVisible = false
        }
    }

    // Clear seek feedback pill
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(650L)
            seekFeedback = null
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

    // Fallback HTML5 custom fullscreen view (only used in web fallback mode)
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
    val progressFraction = if (isScrubbing) {
        scrubFraction
    } else if (playerState.durationSeconds > 0) {
        (playerState.positionSeconds.toFloat() / playerState.durationSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, if (isFullscreen) 0 else animatedDragY.roundToInt()) }
            .background(if (isFullscreen) Color.Black else MaterialTheme.colorScheme.background)
            .then(if (!isFullscreen && !inPipMode) Modifier.statusBarsPadding() else Modifier)
    ) {
        // Video Player Container (shared across portrait & fullscreen so WebView never recreates)
        Box(
            Modifier
                .then(
                    if (isFullscreen) Modifier.fillMaxSize()
                    else Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
                .background(Color.Black)
                .then(
                    if (!inPipMode && !playerState.isUsingWebFallback && playerState.errorMessage == null) {
                        Modifier
                            .pointerInput(vid, preferences.seekIntervalSeconds) {
                                var boostTriggered = false
                                detectTapGestures(
                                    onTap = {
                                        controlsVisible = !controlsVisible
                                    },
                                    onDoubleTap = { offset ->
                                        val step = preferences.seekIntervalSeconds
                                        if (offset.x < size.width / 2f) {
                                            playerController.seekBy(-step)
                                            seekFeedback = false to "-${step}s"
                                        } else {
                                            playerController.seekBy(step)
                                            seekFeedback = true to "+${step}s"
                                        }
                                    },
                                    onLongPress = {
                                        boostTriggered = true
                                        preBoostSpeed = playerState.playbackSpeed
                                        isSpeedBoostActive = true
                                        playerController.setPlaybackSpeed(2.0f)
                                    },
                                    onPress = {
                                        boostTriggered = false
                                        tryAwaitRelease()
                                        if (boostTriggered) {
                                            isSpeedBoostActive = false
                                            playerController.setPlaybackSpeed(preBoostSpeed)
                                        }
                                    }
                                )
                            }
                            .then(
                                if (!isFullscreen) {
                                    Modifier.pointerInput(vid) {
                                        detectVerticalDragGestures(
                                            onVerticalDrag = { _, dragAmount ->
                                                val next = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                                dragOffsetY = next
                                            },
                                            onDragEnd = {
                                                if (dragOffsetY > 140f) {
                                                    dragOffsetY = 0f
                                                    onCollapse()
                                                } else {
                                                    dragOffsetY = 0f
                                                }
                                            },
                                            onDragCancel = { dragOffsetY = 0f }
                                        )
                                    }
                                } else Modifier
                            )
                    } else Modifier
                )
        ) {
            AndroidView(
                factory = { ctx ->
                    runCatching {
                        playerController.getOrCreateWebView().also { wv ->
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            wv.onResume()
                            wv.resumeTimers()
                        }
                    }.getOrElse {
                        View(ctx).apply { setBackgroundColor(android.graphics.Color.BLACK) }
                    }
                },
                onRelease = { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                },
                modifier = Modifier.fillMaxSize()
            )

            // 2x Speed Boost Pill (YouTube-style hold to 2x)
            if (isSpeedBoostActive) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC0F0F0F)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "2x speed",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            Icons.Rounded.FastForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Double-tap seek feedback pill (left or right side)
            if (seekFeedback != null) {
                val (isForward, label) = seekFeedback!!
                Surface(
                    modifier = Modifier
                        .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 36.dp),
                    shape = RoundedCornerShape(50),
                    color = Color(0xB3000000)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isForward) {
                            Icon(
                                Icons.Rounded.FastRewind,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = label,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (isForward) {
                            Icon(
                                Icons.Rounded.FastForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Buffering indicator when controls are hidden
            if (playerState.isBuffering && !controlsVisible && playerState.errorMessage == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(34.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            }

            // YouTube-style Player Overlay Controls
            if (!inPipMode && !playerState.isUsingWebFallback && playerState.errorMessage == null) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(0x99000000),
                                    0.35f to Color(0x22000000),
                                    0.65f to Color(0x22000000),
                                    1f to Color(0xB3000000)
                                )
                            )
                    ) {
                        // Top bar: Minimize / Title / Speed / Sleep / Queue / PiP
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (isFullscreenRequested) isFullscreenRequested = false
                                    else onCollapse()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Minimize player",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            if (isFullscreen) {
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }

                            // Playback speed pill
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showSpeedMenu = true },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x66000000)
                                ) {
                                    Text(
                                        text = if (playerState.playbackSpeed == 1.0f) "1x" else "${playerState.playbackSpeed}x",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                DropdownMenu(showSpeedMenu, { showSpeedMenu = false }) {
                                    SPEED_OPTIONS.forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x" + if (spd == playerState.playbackSpeed) " ✓" else "") },
                                            onClick = { playerController.setPlaybackSpeed(spd); showSpeedMenu = false }
                                        )
                                    }
                                }
                            }

                            // Sleep timer
                            Box {
                                IconButton(
                                    onClick = { showSleepMenu = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Bedtime,
                                        contentDescription = "Sleep timer",
                                        tint = if (playerState.sleepTimerMinutesRemaining > 0) MaterialTheme.colorScheme.primary else Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                DropdownMenu(showSleepMenu, { showSleepMenu = false }) {
                                    SLEEP_OPTIONS.forEach { (mins, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                playerController.setSleepTimer(mins)
                                                showSleepMenu = false
                                                onShowToast(if (mins > 0) "Sleep timer set for $mins min" else "Sleep timer off")
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = onOpenQueue, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = "Queue",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            if (preferences.pipEnabled) {
                                IconButton(onClick = onEnterPip, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        Icons.Outlined.PictureInPictureAlt,
                                        contentDescription = "Picture in picture",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        // Center transport: Previous, Play/Pause, Next
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(28.dp)
                        ) {
                            IconButton(
                                onClick = { playerController.previous() },
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(Color(0x66000000), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x88000000))
                                    .clickable { playerController.togglePlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (playerState.isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { playerController.next() },
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(Color(0x66000000), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Bottom bar: Timestamps + Fullscreen toggle
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val displaySec = if (isScrubbing && playerState.durationSeconds > 0) {
                                (scrubFraction * playerState.durationSeconds).roundToInt()
                            } else {
                                playerState.positionSeconds
                            }
                            Text(
                                text = "${formatDuration(displaySec).ifBlank { "0:00" }} / ${formatDuration(playerState.durationSeconds).ifBlank { "--:--" }}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )

                            IconButton(
                                onClick = { isFullscreenRequested = !isFullscreenRequested },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                // Slim YouTube-style scrub bar along the bottom edge of the video
                if (playerState.durationSeconds > 0) {
                    PlayerScrubBar(
                        progress = progressFraction,
                        expanded = controlsVisible || isScrubbing,
                        onScrubStart = { frac ->
                            isScrubbing = true
                            scrubFraction = frac
                            controlsVisible = true
                        },
                        onScrubChange = { frac ->
                            scrubFraction = frac
                        },
                        onScrubEnd = {
                            val target = (scrubFraction * playerState.durationSeconds).roundToInt()
                            playerController.seekTo(target)
                            isScrubbing = false
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            // Web fallback minimize button
            if (!inPipMode && playerState.isUsingWebFallback && playerState.errorMessage == null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCollapse),
                    shape = CircleShape,
                    color = Color(0x990F0F0F)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Error overlay with web fallback & external YouTube options
            if (playerState.errorMessage != null) {
                Box(
                    Modifier.fillMaxSize().background(Color(0xCC0F0F0F)),
                    contentAlignment = Alignment.Center
                ) {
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
                                Text("YouTube app", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (isFullscreen) return

        // Video metadata, actions & related videos (portrait only)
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

@Composable
private fun PlayerScrubBar(
    progress: Float,
    expanded: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableStateOf(1) }
    val clamped = progress.coerceIn(0f, 1f)
    val trackHeight = if (expanded) 3.5.dp else 2.dp
    val accentColor = Color(0xFFFF2D55)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (expanded) 22.dp else 4.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .then(
                if (expanded) {
                    Modifier
                        .pointerInput(widthPx) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / widthPx.toFloat()).coerceIn(0f, 1f)
                                onScrubStart(frac)
                                onScrubEnd()
                            }
                        }
                        .pointerInput(widthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    onScrubStart((offset.x / widthPx.toFloat()).coerceIn(0f, 1f))
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    onScrubChange((change.position.x / widthPx.toFloat()).coerceIn(0f, 1f))
                                },
                                onDragEnd = onScrubEnd,
                                onDragCancel = onScrubEnd
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.BottomStart
    ) {
        // Track background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .background(Color(0x55FFFFFF))
        )
        // Active progress fill
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(trackHeight)
                .background(accentColor)
        )
        // Thumb dot when expanded
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset {
                            val xPx = (clamped * widthPx).roundToInt() - 6.dp.roundToPx()
                            IntOffset(xPx.coerceAtLeast(0), 0)
                        }
                        .size(12.dp)
                        .background(accentColor, CircleShape)
                )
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
