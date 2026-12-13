package com.bootscreen.nerdtube.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.ui.components.CarouselVideoCard
import com.bootscreen.nerdtube.ui.components.VideoRow

@Composable
fun HomeScreen(
    repository: CatalogueRepository,
    onOpenSettings: () -> Unit,
    onVideoClick: (String) -> Unit
) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
    LaunchedEffect(vm) { vm.refresh() }
    val shelves = vm.shelves
    val error = vm.error

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HeroBanner(modifier = Modifier.padding(horizontal = 16.dp))
        }

        if (vm.loading && shelves.picks.isEmpty()) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round
                )
            }
        }

        if (!vm.loading && error != null && shelves.picks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Catalogue server unreachable", style = MaterialTheme.typography.titleMedium)
                        Text(
                            error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.refresh() }, shape = RoundedCornerShape(12.dp)) {
                                Text("Retry")
                            }
                            OutlinedButton(onClick = onOpenSettings, shape = RoundedCornerShape(12.dp)) {
                                Text("Server settings")
                            }
                        }
                    }
                }
            }
        } else if (!vm.loading && shelves.picks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "No videos found in the online catalogue.",
                        modifier = Modifier.padding(20.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (shelves.picks.isNotEmpty()) {
            val featured = shelves.picks.first()
            val rest = shelves.picks.drop(1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShelfHeader(
                        title = "Highly recommended",
                        subtitle = "Strongest recommendation signals from Hacker News.",
                        count = shelves.picks.size
                    )
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        VideoRow(featured) { onVideoClick(featured.vid) }
                    }
                    if (rest.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(rest, key = { "pick-" + it.vid }) { video ->
                                CarouselVideoCard(video) { onVideoClick(video.vid) }
                            }
                        }
                    }
                }
            }
        }

        if (shelves.mostRecommended.isNotEmpty()) {
            item {
                ShelfSection(
                    title = "Most recommended",
                    subtitle = "Videos recommended by the most Hacker News commenters.",
                    videos = shelves.mostRecommended,
                    onVideoClick = onVideoClick
                )
            }
        }

        if (shelves.recent.isNotEmpty()) {
            item {
                ShelfSection(
                    title = "Recently recommended",
                    subtitle = "Videos appearing in recent Hacker News conversations.",
                    videos = shelves.recent,
                    onVideoClick = onVideoClick
                )
            }
        }
    }
}

@Composable
private fun HeroBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Text(
                    "CURATED FROM HACKER NEWS",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "Ideas worth your time.",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Long-form talks, lectures, and deep dives recommended by curious people. No Shorts, no algorithmic feed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ShelfSection(
    title: String,
    subtitle: String,
    videos: List<VideoItem>,
    onVideoClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShelfHeader(title = title, subtitle = subtitle, count = videos.size)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { "$title-${it.vid}" }) { video ->
                CarouselVideoCard(video) { onVideoClick(video.vid) }
            }
        }
    }
}

@Composable
private fun ShelfHeader(title: String, subtitle: String, count: Int) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "$count",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
