package com.bootscreen.nerdtube.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.ui.components.VideoRow

@Composable
fun SearchScreen(repository: CatalogueRepository, onVideoClick: (String) -> Unit) {
    val vm: SearchViewModel = viewModel(factory = SearchViewModel.factory(repository))
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Search", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = vm.query,
                onValueChange = vm::onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ),
                placeholder = { Text("Titles, channels, topics or HN comments") }
            )
        }
        if (vm.loading) item { CircularProgressIndicator() }
        if (vm.searched && !vm.loading) {
            item {
                Text(
                    "${vm.results.size} results · ranked by relevance",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (vm.results.isEmpty()) item { Text("No matches. Try fewer or different keywords.") }
            items(vm.results, key = { it.vid }) { video -> VideoRow(video) { onVideoClick(video.vid) } }
        }
    }
}
