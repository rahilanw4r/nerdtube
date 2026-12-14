package com.bootscreen.nerdtube.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.SearchHistoryEntity
import com.bootscreen.nerdtube.ui.components.EmptyStateView
import com.bootscreen.nerdtube.ui.components.ErrorStateView
import com.bootscreen.nerdtube.ui.components.LoadingFeedSkeleton
import com.bootscreen.nerdtube.ui.components.VideoCardActions
import com.bootscreen.nerdtube.ui.components.VideoRow
import com.bootscreen.nerdtube.ui.home.YtChip
import kotlinx.coroutines.launch

private enum class DurationFilter(val label: String) {
    ANY("Any length"),
    SHORT("< 10 min"),
    MEDIUM("10–30 min"),
    LONG("30+ min")
}

private enum class SearchSort(val label: String) {
    RELEVANCE("Relevance"),
    RECOMMENDATIONS("Most recommended"),
    DURATION("Longest")
}

private val SUGGESTED_QUERIES = listOf(
    "Compilers",
    "Distributed systems",
    "Linear algebra",
    "Databases",
    "Security",
    "Linux",
    "Graphics",
    "Hardware"
)

@Composable
fun SearchScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    preferences: AppPreferences,
    actions: VideoCardActions,
    onBack: () -> Unit
) {
    val vm: SearchViewModel = viewModel(factory = SearchViewModel.factory(repository))
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var recentSearches by remember { mutableStateOf<List<SearchHistoryEntity>>(emptyList()) }
    var durationFilter by remember { mutableStateOf(DurationFilter.ANY) }
    var searchSort by remember { mutableStateOf(SearchSort.RELEVANCE) }

    LaunchedEffect(dao) {
        recentSearches = runCatching { dao.recentSearches(15) }.getOrDefault(emptyList())
    }

    val recordQuery: (String) -> Unit = { q ->
        val trimmed = q.trim()
        if (trimmed.isNotEmpty() && !preferences.pauseSearchHistory) {
            scope.launch {
                runCatching { dao.saveSearchQuery(SearchHistoryEntity(trimmed, System.currentTimeMillis())) }
                recentSearches = runCatching { dao.recentSearches(15) }.getOrDefault(emptyList())
            }
        }
    }

    val filteredResults = remember(vm.results, durationFilter, searchSort) {
        val durFiltered = when (durationFilter) {
            DurationFilter.ANY -> vm.results
            DurationFilter.SHORT -> vm.results.filter { it.durationSeconds in 1..599 }
            DurationFilter.MEDIUM -> vm.results.filter { it.durationSeconds in 600..1800 }
            DurationFilter.LONG -> vm.results.filter { it.durationSeconds > 1800 }
        }
        when (searchSort) {
            SearchSort.RELEVANCE -> durFiltered
            SearchSort.RECOMMENDATIONS -> durFiltered.sortedByDescending { it.hnRecommenders }
            SearchSort.DURATION -> durFiltered.sortedByDescending { it.durationSeconds }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (vm.query.isEmpty()) {
                        Text(
                            "Search NerdTube",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = vm.query,
                        onValueChange = vm::onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboard?.hide()
                            recordQuery(vm.query)
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (vm.query.isNotEmpty()) {
                    IconButton(
                        onClick = { vm.onQueryChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (vm.searched && vm.results.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DurationFilter.entries.forEach { df ->
                    YtChip(df.label, durationFilter == df) { durationFilter = df }
                }
                SearchSort.entries.forEach { sort ->
                    YtChip(sort.label, searchSort == sort) { searchSort = sort }
                }
            }
        }

        when {
            vm.loading -> LoadingFeedSkeleton(count = 3)
            !vm.searched -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    if (recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Recent searches", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = {
                                    scope.launch {
                                        dao.clearSearchHistory()
                                        recentSearches = emptyList()
                                    }
                                }) { Text("Clear") }
                            }
                        }
                        items(recentSearches, key = { "hist-${it.query}" }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        keyboard?.hide()
                                        vm.onQueryChange(item.query)
                                    }
                                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Text(item.query, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    scope.launch {
                                        dao.deleteSearchQuery(item.query)
                                        recentSearches = dao.recentSearches(15)
                                    }
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Suggested topics",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(SUGGESTED_QUERIES) { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboard?.hide()
                                    recordQuery(term)
                                    vm.onQueryChange(term)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(term, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            vm.error != null -> {
                ErrorStateView(
                    title = "Search unavailable",
                    message = vm.error.orEmpty(),
                    onRetry = { vm.onQueryChange(vm.query) }
                )
            }
            filteredResults.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.Search,
                    title = "No results for \"${vm.query}\"",
                    subtitle = "Try broader keywords or clear duration filters.",
                    actionLabel = if (durationFilter != DurationFilter.ANY) "Reset filter" else null,
                    onAction = if (durationFilter != DurationFilter.ANY) ({ durationFilter = DurationFilter.ANY }) else null
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(filteredResults, key = { _, v -> v.vid }) { index, video ->
                        if (index >= filteredResults.size - 4 && vm.hasMore && !vm.loadingMore) {
                            LaunchedEffect(filteredResults.size) { vm.loadMore() }
                        }
                        VideoRow(
                            video = video,
                            actions = actions,
                            onClick = {
                                recordQuery(vm.query)
                                actions.onPlay(video)
                            }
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
