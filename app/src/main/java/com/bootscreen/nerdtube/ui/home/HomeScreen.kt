package com.bootscreen.nerdtube.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.ui.components.VideoRow

@Composable
fun HomeScreen(repository: CatalogueRepository, onVideoClick: (String) -> Unit) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
    LaunchedEffect(vm) { vm.refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }
    val shelves = vm.shelves

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 7.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        "CURATED FOR THE CURIOUS",
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.52f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Ideas worth\nyour time.", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        "Long-form videos recommended by curious people. No endless short-form feed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                    )
                }
            }
        }
        if (vm.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (!vm.loading && shelves.picks.isEmpty()) item { Text("No videos found in the catalogue.") }

        if (shelves.personal.isNotEmpty()) {
            item { Heading("Picked for you", "Related to videos you've liked, saved or watched. Recommendations are calculated on this device.") }
            items(shelves.personal, key = { "personal-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
        if (shelves.picks.isNotEmpty()) {
            item { Heading("Highly recommended", "Strong recommendation signals from Hacker News.") }
            items(shelves.picks, key = { "pick-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
        if (shelves.hidden.isNotEmpty()) {
            item { Heading("Hidden gems", "Worth exploring, with a smaller recommendation footprint.") }
            items(shelves.hidden, key = { "hidden-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
        if (shelves.discussed.isNotEmpty()) {
            item { Heading("Often discussed", "Videos appearing in the most Hacker News conversations.") }
            items(shelves.discussed, key = { "discussed-" + it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String) {
    Column(Modifier.padding(top = 14.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
