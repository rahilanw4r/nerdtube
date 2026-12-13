package com.bootscreen.nerdtube.ui.browse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.ui.components.VideoRow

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

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = MaterialTheme.colorScheme.outline,
        selectedBorderColor = MaterialTheme.colorScheme.primary
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Explore the catalogue", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Filter talks, documentaries, and tutorials by topic or signal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "TYPE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = vm.type.isEmpty(),
                        onClick = { vm.selectType("") },
                        label = { Text("All") },
                        shape = RoundedCornerShape(12.dp),
                        colors = chipColors,
                        border = chipBorder
                    )
                    vm.types.forEach { value ->
                        FilterChip(
                            selected = vm.type == value,
                            onClick = { vm.selectType(value) },
                            label = { Text(value.replaceFirstChar { c -> c.uppercase() }) },
                            shape = RoundedCornerShape(12.dp),
                            colors = chipColors,
                            border = chipBorder
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "TOPIC",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = vm.topicId.isEmpty(),
                        onClick = { vm.selectTopic("") },
                        label = { Text("All topics") },
                        shape = RoundedCornerShape(12.dp),
                        colors = chipColors,
                        border = chipBorder
                    )
                    vm.topics.forEach { topic ->
                        FilterChip(
                            selected = vm.topicId == topic.id,
                            onClick = { vm.selectTopic(topic.id) },
                            label = { Text(topic.name) },
                            shape = RoundedCornerShape(12.dp),
                            colors = chipColors,
                            border = chipBorder
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { sortMenu = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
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
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                }
                Text(
                    text = "${vm.videos.size}${if (vm.hasMore) "+" else ""} videos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (vm.loading) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round
                )
            }
        }
        if (!vm.loading && vm.error != null && vm.videos.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Unable to load catalogue", style = MaterialTheme.typography.titleMedium)
                        Text(
                            vm.error.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { vm.retry() },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        } else if (!vm.loading && vm.videos.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("No matching videos", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "No videos match the current type and topic filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasActiveFilters) {
                            OutlinedButton(
                                onClick = { vm.clearFilters() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Clear filters")
                            }
                        }
                    }
                }
            }
        }
        items(vm.videos, key = { it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        if (!vm.loading && vm.hasMore) {
            item {
                OutlinedButton(
                    onClick = { vm.loadMore() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vm.loadingMore,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    if (vm.loadingMore) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Load more")
                    }
                }
            }
        }
    }
}
