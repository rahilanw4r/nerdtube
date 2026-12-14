package com.bootscreen.nerdtube.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.ui.components.EmptyStateView
import com.bootscreen.nerdtube.ui.components.ErrorStateView
import com.bootscreen.nerdtube.ui.components.LoadingFeedSkeleton
import com.bootscreen.nerdtube.ui.components.VideoCardActions
import com.bootscreen.nerdtube.ui.components.VideoRow
import com.bootscreen.nerdtube.ui.home.YtChip

private val SORT_OPTIONS = listOf(
    "recommended" to "Recommended",
    "discussed" to "Most discussed",
    "recommenders" to "Most recommended",
    "recent" to "Recent activity"
)

@Composable
fun BrowseScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    hiddenRefreshKey: Int,
    actions: VideoCardActions
) {
    val vm: BrowseViewModel = viewModel(factory = BrowseViewModel.factory(repository))
    var sortMenu by remember { mutableStateOf(false) }
    var hiddenIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var progressMap by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }

    LaunchedEffect(dao, hiddenRefreshKey, vm.videos.size) {
        hiddenIds = runCatching { dao.hiddenVideoIds().toSet() }.getOrDefault(emptySet())
        progressMap = runCatching {
            dao.allLibraryEntries().associate { it.vid to it.progressFraction }
        }.getOrDefault(emptyMap())
    }

    val visibleVideos = remember(vm.videos, hiddenIds) {
        vm.videos.filterNot { it.vid in hiddenIds }
    }

    val sortLabel = SORT_OPTIONS.firstOrNull { it.first == vm.sort }?.second ?: "Recommended"
    val hasActiveFilters = vm.type.isNotEmpty() || vm.topicName.isNotEmpty() || vm.sort != "recommended"

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "type-all") {
                YtChip("All formats", vm.type.isEmpty()) { vm.selectType("") }
            }
            items(vm.types, key = { "type-$it" }) { value ->
                YtChip(
                    label = value.replaceFirstChar { c -> c.uppercase() },
                    selected = vm.type == value,
                    onClick = { vm.selectType(value) }
                )
            }
        }
        if (vm.topics.isNotEmpty()) {
            LazyRow(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "topic-all") {
                    YtChip("All subjects", vm.topicName.isEmpty()) { vm.selectTopic("") }
                }
                items(vm.topics, key = { "topic-${it.id}" }) { topic ->
                    YtChip(topic.name, vm.topicName == topic.name) { vm.selectTopic(topic.name) }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(onClick = { sortMenu = true }) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(sortLabel)
                }
                DropdownMenu(sortMenu, { sortMenu = false }) {
                    SORT_OPTIONS.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { vm.selectSort(key); sortMenu = false }
                        )
                    }
                }
            }
            if (hasActiveFilters) {
                TextButton(onClick = { vm.clearFilters() }) {
                    Text("Reset")
                }
            }
        }

        when {
            vm.loading && visibleVideos.isEmpty() -> {
                LoadingFeedSkeleton(count = 3)
            }
            vm.error != null && visibleVideos.isEmpty() -> {
                ErrorStateView(
                    title = "Unable to load catalogue",
                    message = vm.error.orEmpty(),
                    onRetry = { vm.retry() }
                )
            }
            visibleVideos.isEmpty() -> {
                EmptyStateView(
                    title = "No matching videos",
                    subtitle = "Try clearing one of your subject or format filters.",
                    actionLabel = if (hasActiveFilters) "Clear filters" else null,
                    onAction = if (hasActiveFilters) ({ vm.clearFilters() }) else null
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(visibleVideos, key = { _, v -> v.vid }) { index, video ->
                        if (index >= visibleVideos.size - 4 && vm.hasMore && !vm.loadingMore) {
                            LaunchedEffect(visibleVideos.size) { vm.loadMore() }
                        }
                        VideoRow(
                            video = video,
                            progressFraction = progressMap[video.vid] ?: 0f,
                            actions = actions,
                            onClick = { actions.onPlay(video) }
                        )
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
