package com.bootscreen.nerdtube.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.data.formatDuration
import com.bootscreen.nerdtube.player.PlayerUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerControlsOverlay(
    state: PlayerUiState,
    seekIntervalSeconds: Int,
    isFullscreen: Boolean,
    controlsVisible: Boolean,
    onControlsVisibleChange: (Boolean) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onSeekBy: (Int) -> Unit,
    onToggleCaptions: () -> Unit,
    onOpenCaptionsSheet: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var seekFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Auto-hide after ~3s while playing
    LaunchedEffect(controlsVisible, state.isPlaying, isScrubbing) {
        if (controlsVisible && state.isPlaying && !isScrubbing) {
            delay(3000L)
            onControlsVisibleChange(false)
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(650L)
            seekFeedback = null
        }
    }

    val playedFraction = if (isScrubbing) {
        scrubFraction
    } else if (state.durationSeconds > 0) {
        (state.positionSeconds.toFloat() / state.durationSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state.currentVideo?.vid, seekIntervalSeconds, controlsVisible) {
                detectTapGestures(
                    onTap = { onControlsVisibleChange(!controlsVisible) },
                    onDoubleTap = { offset ->
                        if (offset.x < size.width / 2f) {
                            onSeekBy(-seekIntervalSeconds)
                            seekFeedback = false to "-${seekIntervalSeconds}s"
                        } else {
                            onSeekBy(seekIntervalSeconds)
                            seekFeedback = true to "+${seekIntervalSeconds}s"
                        }
                    }
                )
            }
    ) {
        // Fallback scrim when DOCUMENT_START_SCRIPT is unsupported and video is paused/starting
        if (!state.supportsDocumentStartScript && !state.isPlaying) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black,
                            0.28f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to Color.Black
                        )
                    )
            )
        }

        // Double-tap seek feedback pill
        if (seekFeedback != null) {
            val (isForward, label) = seekFeedback!!
            Surface(
                modifier = Modifier
                    .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 40.dp),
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
                    Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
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

        // Buffering spinner when controls are hidden
        if (state.isBuffering && !controlsVisible) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center).size(34.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        }

        AnimatedVisibility(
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
                    .then(if (isFullscreen) Modifier.displayCutoutPadding() else Modifier)
            ) {
                // Top bar: Collapse chevron, title (fullscreen), CC, Gear
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCollapse, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (isFullscreen) "Exit fullscreen" else "Minimize player",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    if (isFullscreen) {
                        Text(
                            text = state.currentVideo?.title.orEmpty(),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = onToggleCaptions,
                                onLongClick = onOpenCaptionsSheet
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Outlined.ClosedCaption,
                            contentDescription = "Captions",
                            tint = when {
                                !state.captionsAvailable -> Color(0x66FFFFFF)
                                state.captionsEnabled -> MaterialTheme.colorScheme.primary
                                else -> Color.White
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Video settings",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Center transport: Previous, Play/Pause, Next
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color(0x66000000), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000))
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color(0x66000000), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Bottom row: time + fullscreen toggle
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val displaySec = if (isScrubbing && state.durationSeconds > 0) {
                        (scrubFraction * state.durationSeconds).roundToInt()
                    } else {
                        state.positionSeconds
                    }
                    Text(
                        text = "${formatDuration(displaySec).ifBlank { "0:00" }} / ${formatDuration(state.durationSeconds).ifBlank { "--:--" }}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )

                    IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(40.dp)) {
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

        // Seek bar with buffered + played progress (given horizontal drag priority)
        if (state.durationSeconds > 0) {
            PlayerSeekBar(
                playedFraction = playedFraction,
                bufferedFraction = state.bufferedFraction,
                expanded = controlsVisible || isScrubbing,
                onScrubStart = { frac ->
                    isScrubbing = true
                    scrubFraction = frac
                    onControlsVisibleChange(true)
                },
                onScrubChange = { frac ->
                    scrubFraction = frac
                },
                onScrubEnd = {
                    val target = (scrubFraction * state.durationSeconds).roundToInt()
                    onSeekTo(target)
                    isScrubbing = false
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun PlayerSeekBar(
    playedFraction: Float,
    bufferedFraction: Float,
    expanded: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val played = playedFraction.coerceIn(0f, 1f)
    val buffered = bufferedFraction.coerceIn(played, 1f)
    val trackHeight = if (expanded) 4.dp else 2.dp
    val accentColor = Color(0xFFFF2D55)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (expanded) 24.dp else 4.dp)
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .background(Color(0x44FFFFFF))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(buffered)
                .height(trackHeight)
                .background(Color(0x80FFFFFF))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(played)
                .height(trackHeight)
                .background(accentColor)
        )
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
                            val xPx = (played * widthPx).roundToInt() - 6.dp.roundToPx()
                            IntOffset(xPx.coerceAtLeast(0), 0)
                        }
                        .size(12.dp)
                        .background(accentColor, CircleShape)
                )
            }
        }
    }
}
