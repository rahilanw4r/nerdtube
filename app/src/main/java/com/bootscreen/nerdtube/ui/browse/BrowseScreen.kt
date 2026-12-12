package com.bootscreen.nerdtube.ui.browse

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.ui.components.VideoRow

private val SORT_OPTIONS = listOf(
    "score" to "Recommended",
    "discussed" to "Most discussed",
    "recommenders" to "Most recommenders",
    "recent" to "Recent HN activity"
)

@Composable
fun BrowseScreen(repository: CatalogueRepository, onVideoClick: (String) -> Unit) {
    val vm: BrowseViewModel = viewModel(factory = BrowseViewModel.factory(repository))
    var sortMenu by remember { mutableStateOf(false) }
    val sortLabel = SORT_OPTIONS.firstOrNull { it.first == vm.sort }?.second ?: "Recommended"

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Explore the catalogue", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Find talks, tutorials and ideas by topic or recommendation signal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Text("TYPE", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(vm.type.isEmpty(), { vm.selectType("") }, label = { Text("All") })
                vm.types.forEach { value ->
                    FilterChip(vm.type == value, { vm.selectType(value) }, label = { Text(value.replaceFirstChar { c -> c.uppercase() }) })
                }
            }
        }
        item {
            Text("TOPIC", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(vm.topic.isEmpty(), { vm.selectTopic("") }, label = { Text("All topics") })
                vm.topics.forEach { value ->
                    FilterChip(vm.topic == value, { vm.selectTopic(value) }, label = { Text(value) })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { sortMenu = true }) { Text("Sort: $sortLabel") }
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        SORT_OPTIONS.forEach { (key, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { vm.selectSort(key); sortMenu = false })
                        }
                    }
                }
                TextButton(onClick = { vm.clearFilters() }) { Text("Clear filters") }
            }
        }
        item {
            Text(
                vm.videos.size.toString() + " videos",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (vm.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (!vm.loading && vm.videos.isEmpty()) item { Text("No videos match these filters. Try clearing one.") }
        items(vm.videos, key = { it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        if (!vm.loading && vm.hasMore) {
            item {
                OutlinedButton(onClick = { vm.loadMore() }, modifier = Modifier.fillMaxWidth(), enabled = !vm.loadingMore) {
                    if (vm.loadingMore) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Load more")
                }
            }
        }
    }
}
