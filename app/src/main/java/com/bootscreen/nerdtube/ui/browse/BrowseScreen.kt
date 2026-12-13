package com.bootscreen.nerdtube.ui.browse

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Button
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
import com.bootscreen.nerdtube.ui.components.VideoRow
import com.bootscreen.nerdtube.ui.home.YtChip

private val SORT_OPTIONS = listOf(
    "" to "Recommended",
    "hn" to "Most recommended",
    "recent" to "Recent HN activity",
    "views" to "Most viewed",
    "date" to "Upload date"
)

@Composable
fun BrowseScreen(repository: CatalogueRepository, onVideoClick: (String) -> Unit) {
    val vm: BrowseViewModel = viewModel(factory = BrowseViewModel.factory(repository))
    var sortMenu by remember { mutableStateOf(false) }
    val sortLabel = SORT_OPTIONS.firstOrNull { it.first == vm.sort }?.second ?: "Recommended"
    val hasActiveFilters = vm.type.isNotEmpty() || vm.topicId.isNotEmpty() || vm.sort.isNotEmpty()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            YtChip("All formats", vm.type.isEmpty()) { vm.selectType("") }
            vm.types.forEach { value ->
                YtChip(
                    label = value.replaceFirstChar { c -> c.uppercase() },
                    selected = vm.type == value,
                    onClick = { vm.selectType(value) }
                )
            }
        }
        if (vm.topics.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                YtChip("All topics", vm.topicId.isEmpty()) { vm.selectTopic("") }
                vm.topics.forEach { topic ->
                    YtChip(topic.name, vm.topicId == topic.id) { vm.selectTopic(topic.id) }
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
            vm.loading && vm.videos.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(32.dp))
                }
            }
            vm.error != null && vm.videos.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Unable to load catalogue", style = MaterialTheme.typography.titleMedium)
                        Text(
                            vm.error.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { vm.retry() }, shape = RoundedCornerShape(50)) {
                            Text("Retry")
                        }
                    }
                }
            }
            vm.videos.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("No matching videos", style = MaterialTheme.typography.titleMedium)
                        if (hasActiveFilters) {
                            Button(onClick = { vm.clearFilters() }, shape = RoundedCornerShape(50)) {
                                Text("Clear filters")
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(vm.videos, key = { _, v -> v.vid }) { index, video ->
                        if (index >= vm.videos.size - 4 && vm.hasMore && !vm.loadingMore) {
                            LaunchedEffect(vm.videos.size) { vm.loadMore() }
                        }
                        VideoRow(video) { onVideoClick(video.vid) }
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
