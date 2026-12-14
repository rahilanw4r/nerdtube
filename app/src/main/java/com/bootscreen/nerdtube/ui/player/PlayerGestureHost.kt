package com.bootscreen.nerdtube.ui.player

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Handles vertical player gestures without conflicting with horizontal seek bar drags:
 * - Portrait drag down: drives [onDragCollapseDelta] and snaps to mini or expanded on release.
 * - Portrait swipe up: calls [onEnterFullscreen].
 * - Fullscreen landscape swipe up OR swipe down: calls [onExitFullscreen].
 */
@Composable
fun PlayerGestureHost(
    isFullscreen: Boolean,
    enabled: Boolean,
    onDragCollapseDelta: suspend (Float) -> Unit,
    onDragCollapseEnd: suspend (velocity: Float) -> Unit,
    onEnterFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    val draggableState = rememberDraggableState { delta ->
        accumulatedDrag += delta
        if (!isFullscreen && accumulatedDrag > 0f) {
            scope.launch { onDragCollapseDelta(delta) }
        }
    }

    Box(
        modifier = modifier.then(
            if (enabled) {
                Modifier.draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { accumulatedDrag = 0f },
                    onDragStopped = { velocity ->
                        if (isFullscreen) {
                            if (abs(accumulatedDrag) > 120f || abs(velocity) > 800f) {
                                onExitFullscreen()
                            }
                        } else {
                            if (accumulatedDrag < -140f || velocity < -900f) {
                                scope.launch {
                                    onDragCollapseEnd(-1200f)
                                    onEnterFullscreen()
                                }
                            } else {
                                scope.launch { onDragCollapseEnd(velocity) }
                            }
                        }
                        accumulatedDrag = 0f
                    }
                )
            } else Modifier
        ),
        content = content
    )
}
