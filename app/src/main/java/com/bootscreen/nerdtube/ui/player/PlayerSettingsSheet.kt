package com.bootscreen.nerdtube.ui.player

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.player.CaptionTrack
import com.bootscreen.nerdtube.player.PlayerTrackModels
import com.bootscreen.nerdtube.player.PlayerUiState
import com.bootscreen.nerdtube.player.TranslationLanguage

enum class SettingsSheetPage {
    MAIN, QUALITY, SPEED, CAPTIONS, AUTO_TRANSLATE, SLEEP, HELP
}

private val SLEEP_OPTIONS = listOf(
    0 to "Off",
    15 to "15 minutes",
    30 to "30 minutes",
    45 to "45 minutes",
    60 to "60 minutes",
    -1 to "End of video"
)

private val CAPTION_SIZES = listOf(
    -1 to "Small",
    0 to "Normal",
    1 to "Medium",
    2 to "Large",
    3 to "Huge"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettingsSheet(
    state: PlayerUiState,
    initialPage: SettingsSheetPage = SettingsSheetPage.MAIN,
    onDismiss: () -> Unit,
    onSelectQuality: (String) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectCaptionTrack: (CaptionTrack?) -> Unit,
    onSelectTranslationLanguage: (TranslationLanguage?) -> Unit,
    onSelectCaptionFontSize: (Int) -> Unit,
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

    var page by remember(initialPage) { mutableStateOf(initialPage) }
    var translateQuery by remember { mutableStateOf("") }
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Settings", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = state.currentVideo?.title.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                        val qualityTrailing = when {
                            state.preferredQualityCode == "auto" && state.qualityLabel.isNotBlank() && state.qualityLabel != "Auto" ->
                                "Auto · YouTube: ${state.qualityLabel}"
                            state.qualityLabel.isNotBlank() -> state.qualityLabel
                            else -> "Auto"
                        }
                        SheetSettingRow(
                            icon = Icons.Outlined.HighQuality,
                            label = "Quality",
                            trailingValue = qualityTrailing,
                            showChevron = true,
                            onClick = { page = SettingsSheetPage.QUALITY }
                        )
                        SheetSettingRow(
                            icon = Icons.Outlined.Speed,
                            label = "Playback speed",
                            trailingValue = if (state.playbackSpeed == 1.0f) "Normal" else "${state.playbackSpeed}x",
                            showChevron = true,
                            onClick = { page = SettingsSheetPage.SPEED }
                        )
                        val captionsAvailable = state.captionTracks.isNotEmpty()
                        val captionTrailing = when {
                            !captionsAvailable -> "Unavailable"
                            state.activeTranslationLanguage != null ->
                                "Auto-translate · ${state.activeTranslationLanguage.languageName}"
                            state.captionsEnabled && state.activeCaptionTrack != null ->
                                state.activeCaptionTrack.displayName
                            else -> "Off"
                        }
                        SheetSettingRow(
                            icon = Icons.Outlined.ClosedCaption,
                            label = "Captions",
                            trailingValue = captionTrailing,
                            showChevron = captionsAvailable,
                            enabled = captionsAvailable,
                            onClick = { if (captionsAvailable) page = SettingsSheetPage.CAPTIONS }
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
                        val sleepTrailing = when {
                            state.sleepEndOfVideo -> "End of video"
                            state.sleepTimerMinutesRemaining > 0 -> "${state.sleepTimerMinutesRemaining} min"
                            else -> "Off"
                        }
                        SheetSettingRow(
                            icon = Icons.Outlined.Bedtime,
                            label = "Sleep timer",
                            trailingValue = sleepTrailing,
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

                    SettingsSheetPage.QUALITY -> {
                        SheetSubpageHeader(title = "Quality", onBack = { page = SettingsSheetPage.MAIN })
                        SheetOptionRow(
                            label = if (state.qualityLabel.isNotBlank() && state.qualityLabel != "Auto") {
                                "Auto (${state.qualityLabel})"
                            } else {
                                "Auto"
                            },
                            selected = true,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectQuality("auto")
                                page = SettingsSheetPage.MAIN
                            }
                        )
                        Text(
                            text = "YouTube automatically adjusts video quality based on your connection, device and the video. Manual resolution selection isn't supported in this embedded player.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                        )
                        SheetSettingRow(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            label = "Change quality in YouTube",
                            trailingValue = null,
                            showChevron = true,
                            onClick = {
                                onOpenInYouTube()
                                onDismiss()
                            }
                        )
                    }

                    SettingsSheetPage.SPEED -> {
                        SheetSubpageHeader(title = "Playback speed", onBack = { page = SettingsSheetPage.MAIN })
                        state.availableSpeeds.forEach { spd ->
                            val selected = kotlin.math.abs(state.playbackSpeed - spd) < 0.01f
                            SheetOptionRow(
                                label = if (spd == 1.0f) "Normal" else "${spd}x",
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSpeed(spd)
                                    page = SettingsSheetPage.MAIN
                                }
                            )
                        }
                    }

                    SettingsSheetPage.CAPTIONS -> {
                        SheetSubpageHeader(title = "Captions", onBack = { page = SettingsSheetPage.MAIN })
                        SheetOptionRow(
                            label = "Off",
                            selected = !state.captionsEnabled,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectCaptionTrack(null)
                                page = SettingsSheetPage.MAIN
                            }
                        )
                        state.captionTracks.forEach { track ->
                            val selected = state.captionsEnabled &&
                                state.activeCaptionTrack?.languageCode.equals(track.languageCode, ignoreCase = true)
                            SheetOptionRow(
                                label = track.label,
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectCaptionTrack(track)
                                    page = SettingsSheetPage.MAIN
                                }
                            )
                        }
                        if (state.translationLanguages.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline
                            )
                            SheetSettingRow(
                                icon = Icons.Outlined.Translate,
                                label = "Auto-translate",
                                trailingValue = state.activeTranslationLanguage?.languageName ?: "Off",
                                showChevron = true,
                                onClick = {
                                    translateQuery = ""
                                    page = SettingsSheetPage.AUTO_TRANSLATE
                                }
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.FormatSize, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("Caption size", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CAPTION_SIZES.forEach { (sizeCode, label) ->
                                FilterChip(
                                    selected = state.captionFontSize == sizeCode,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectCaptionFontSize(sizeCode)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    SettingsSheetPage.AUTO_TRANSLATE -> {
                        SheetSubpageHeader(title = "Auto-translate", onBack = { page = SettingsSheetPage.CAPTIONS })
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (translateQuery.isEmpty()) {
                                    Text(
                                        "Search language",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = translateQuery,
                                    onValueChange = { translateQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        val filtered = remember(state.translationLanguages, translateQuery) {
                            val q = translateQuery.trim()
                            if (q.isEmpty()) state.translationLanguages
                            else state.translationLanguages.filter {
                                it.languageName.contains(q, ignoreCase = true) ||
                                    it.languageCode.contains(q, ignoreCase = true)
                            }
                        }
                        SheetOptionRow(
                            label = "Off",
                            selected = state.activeTranslationLanguage == null,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTranslationLanguage(null)
                                page = SettingsSheetPage.CAPTIONS
                            }
                        )
                        filtered.forEach { lang ->
                            SheetOptionRow(
                                label = lang.languageName,
                                selected = state.activeTranslationLanguage?.languageCode.equals(lang.languageCode, ignoreCase = true),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTranslationLanguage(lang)
                                    page = SettingsSheetPage.CAPTIONS
                                }
                            )
                        }
                    }

                    SettingsSheetPage.SLEEP -> {
                        SheetSubpageHeader(title = "Sleep timer", onBack = { page = SettingsSheetPage.MAIN })
                        SLEEP_OPTIONS.forEach { (mins, label) ->
                            val selected = when {
                                mins == 0 -> !state.sleepEndOfVideo && state.sleepTimerMinutesRemaining == 0
                                mins < 0 -> state.sleepEndOfVideo
                                else -> !state.sleepEndOfVideo && state.sleepTimerMinutesRemaining in 1..mins
                            }
                            SheetOptionRow(
                                label = label,
                                selected = selected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSleepTimer(mins)
                                    val msg = when {
                                        mins < 0 -> "Playback will pause at end of video"
                                        mins > 0 -> "Sleep timer set for $mins min"
                                        else -> "Sleep timer off"
                                    }
                                    onShowToast(msg)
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
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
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
