package com.bootscreen.nerdtube.ui.player

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.player.PlayerUiState

private enum class SettingsSheetPage {
    MAIN, SPEED, SLEEP, HELP
}

private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SLEEP_OPTIONS = listOf(
    0 to "Off",
    15 to "15 minutes",
    30 to "30 minutes",
    45 to "45 minutes",
    60 to "60 minutes"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettingsSheet(
    state: PlayerUiState,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleCaptions: () -> Unit,
    onToggleLoop: (Boolean) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onOpenInYouTube: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var page by remember { mutableStateOf(SettingsSheetPage.MAIN) }
    val vid = state.currentVideo?.vid.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetMaxWidth = if (isLandscape) 420.dp else BottomSheetDefaults.SheetMaxWidth,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != SettingsSheetPage.MAIN
                if (forward) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }.using(SizeTransform(clip = false))
            },
            label = "settingsSheetPage"
        ) { activePage ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                when (activePage) {
                    SettingsSheetPage.MAIN -> {
                        SheetSettingRow(
                            icon = Icons.Outlined.HighQuality,
                            label = "Quality",
                            trailingValue = state.qualityLabel.ifBlank { "Auto" },
                            showChevron = false,
                            onClick = {
                                onShowToast("Quality is managed automatically by the embedded player")
                            }
                        )
                        SheetSettingRow(
                            icon = Icons.Outlined.Speed,
                            label = "Playback speed",
                            trailingValue = if (state.playbackSpeed == 1.0f) "Normal" else "${state.playbackSpeed}x",
                            showChevron = true,
                            onClick = { page = SettingsSheetPage.SPEED }
                        )
                        SheetSettingRow(
                            icon = Icons.Outlined.ClosedCaption,
                            label = "Captions",
                            trailingValue = when {
                                state.captionsEnabled -> "On"
                                state.captionsAvailable -> "Off"
                                else -> "Auto"
                            },
                            showChevron = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCaptions()
                            }
                        )
                        SheetSwitchRow(
                            icon = Icons.Outlined.Loop,
                            label = "Loop video",
                            checked = state.loopVideo,
                            onCheckedChange = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLoop(it)
                            }
                        )
                        SheetSettingRow(
                            icon = Icons.Outlined.Bedtime,
                            label = "Sleep timer",
                            trailingValue = if (state.sleepTimerMinutesRemaining > 0) "${state.sleepTimerMinutesRemaining}m" else "Off",
                            showChevron = true,
                            onClick = { page = SettingsSheetPage.SLEEP }
                        )
                        SheetSettingRow(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy video URL",
                            trailingValue = null,
                            showChevron = false,
                            onClick = {
                                if (vid.isNotBlank()) {
                                    clipboard.setText(AnnotatedString("https://www.youtube.com/watch?v=$vid"))
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onShowToast("Video URL copied")
                                }
                                onDismiss()
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        SheetSettingRow(
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            label = "Help and feedback",
                            trailingValue = null,
                            showChevron = true,
                            onClick = { page = SettingsSheetPage.HELP }
                        )
                    }

                    SettingsSheetPage.SPEED -> {
                        SheetSubpageHeader(title = "Playback speed", onBack = { page = SettingsSheetPage.MAIN })
                        SPEED_OPTIONS.forEach { spd ->
                            val selected = state.playbackSpeed == spd
                            SheetOptionRow(
                                label = if (spd == 1.0f) "Normal (1x)" else "${spd}x",
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSpeed(spd)
                                    page = SettingsSheetPage.MAIN
                                }
                            )
                        }
                    }

                    SettingsSheetPage.SLEEP -> {
                        SheetSubpageHeader(title = "Sleep timer", onBack = { page = SettingsSheetPage.MAIN })
                        SLEEP_OPTIONS.forEach { (mins, label) ->
                            val selected = (mins == 0 && state.sleepTimerMinutesRemaining == 0) ||
                                (mins > 0 && state.sleepTimerMinutesRemaining > 0 &&
                                    state.sleepTimerMinutesRemaining <= mins)
                            SheetOptionRow(
                                label = label,
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSleepTimer(mins)
                                    onShowToast(if (mins > 0) "Sleep timer set for $mins min" else "Sleep timer off")
                                    page = SettingsSheetPage.MAIN
                                }
                            )
                        }
                    }

                    SettingsSheetPage.HELP -> {
                        SheetSubpageHeader(title = "Help and feedback", onBack = { page = SettingsSheetPage.MAIN })
                        Text(
                            text = "NerdTube streams educational videos through the official YouTube embedded player without ads or tracking.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )
                        SheetSettingRow(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            label = "Open in YouTube",
                            trailingValue = null,
                            showChevron = false,
                            onClick = {
                                onDismiss()
                                onOpenInYouTube()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetSubpageHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun SheetSettingRow(
    icon: ImageVector,
    label: String,
    trailingValue: String?,
    showChevron: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (!trailingValue.isNullOrBlank()) {
            Text(
                trailingValue,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SheetSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SheetOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
        } else {
            Spacer(Modifier.size(20.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
