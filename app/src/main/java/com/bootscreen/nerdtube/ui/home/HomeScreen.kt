package com.bootscreen.nerdtube.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.LibraryEntryEntity
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.ui.components.CompactVideoRow
import com.bootscreen.nerdtube.ui.components.EmptyStateView
import com.bootscreen.nerdtube.ui.components.ErrorStateView
import com.bootscreen.nerdtube.ui.components.LiquidGlassPillButton
import com.bootscreen.nerdtube.ui.components.LoadingFeedSkeleton
import com.bootscreen.nerdtube.ui.components.VideoCardActions
import com.bootscreen.nerdtube.ui.components.VideoRow
import com.bootscreen.nerdtube.ui.components.VideoThumbnailBox
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    compactFeed: Boolean,
    hiddenRefreshKey: Int,
    actions: VideoCardActions,
    onOpenSettings: () -> Unit
) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
    var continueWatching by remember { mutableStateOf<List<LibraryEntryEntity>>(emptyList()) }
    var hiddenIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var progressMap by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(dao, hiddenRefreshKey, vm.videos.size) {
        continueWatching = runCatching { dao.continueWatching(10) }.getOrDefault(emptyList())
        hiddenIds = runCatching { dao.hiddenVideoIds().toSet() }.getOrDefault(emptySet())
        progressMap = runCatching {
            dao.allLibraryEntries().associate { it.vid to it.progressFraction }
        }.getOrDefault(emptyMap())
    }

    val visibleVideos = remember(vm.videos, hiddenIds) {
        vm.videos.filterNot { it.vid in hiddenIds }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeFeedFilter.entries.forEach { preset ->
                val selected = vm.selectedChip == "preset:${preset.name}" ||
                    (vm.selectedChip == "all" && preset == HomeFeedFilter.ALL)
                YtChip(
                    label = preset.label,
                    selected = selected,
                    onClick = { vm.selectPreset(preset) }
                )
            }
            vm.topics.forEach { topic ->
                val selected = vm.selectedChip == "topic:${topic.id}"
                YtChip(
                    label = topic.name,
                    selected = selected,
                    onClick = { vm.selectTopic(topic) }
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                repository.clearCache()
                vm.refresh()
                refreshing = false
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                vm.loading && visibleVideos.isEmpty() -> {
                    LoadingFeedSkeleton(count = 3)
                }
                vm.error != null && visibleVideos.isEmpty() -> {
                    ErrorStateView(
                        title = "You're offline or server is unreachable",
                        message = vm.error.orEmpty(),
                        onRetry = { vm.refresh() },
                        secondaryLabel = "Settings",
                        onSecondaryClick = onOpenSettings
                    )
                }
                visibleVideos.isEmpty() -> {
                    EmptyStateView(
                        title = "No videos to show",
                        subtitle = "Try another topic or refresh your feed.",
                        actionLabel = "Refresh",
                        onAction = { vm.refresh() }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (continueWatching.isNotEmpty() && vm.selectedChip == "all") {
                            item(key = "continue-watching-header") {
                                Text(
                                    text = "Continue watching",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            item(key = "continue-watching-row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(continueWatching, key = { "cw-${it.vid}" }) { entry ->
                                        val item = entry.toVideoItem()
                                        Column(
                                            modifier = Modifier
                                                .width(164.dp)
                                                .clickable { actions.onPlay(item) },
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            VideoThumbnailBox(
                                                video = item,
                                                progressFraction = entry.progressFraction,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        itemsIndexed(visibleVideos, key = { _, v -> v.vid }) { index, video ->
                            if (index >= visibleVideos.size - 4 && vm.hasMore && !vm.loadingMore) {
                                LaunchedEffect(visibleVideos.size) { vm.loadMore() }
                            }
                            val progress = progressMap[video.vid] ?: 0f
                            if (compactFeed) {
                                CompactVideoRow(
                                    video = video,
                                    progressFraction = progress,
                                    actions = actions,
                                    onClick = { actions.onPlay(video) }
                                )
                            } else {
                                VideoRow(
                                    video = video,
                                    progressFraction = progress,
                                    actions = actions,
                                    onClick = { actions.onPlay(video) }
                                )
                            }
                        }
                        if (vm.loadingMore) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YtChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassPillButton(
        onClick = onClick,
        active = selected,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
