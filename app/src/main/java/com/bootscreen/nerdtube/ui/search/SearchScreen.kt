package com.bootscreen.nerdtube.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.SearchQueryBuilder
import com.bootscreen.nerdtube.data.VideoEntity
import androidx.sqlite.db.SimpleSQLiteQuery
import com.bootscreen.nerdtube.ui.components.VideoRow
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(dao: NerdTubeDao, onVideoClick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    LaunchedEffect(query, dao) {
        val match = SearchQueryBuilder.build(query)
        if (match.isBlank()) { results = emptyList(); loading = false; searched = false; return@LaunchedEffect }
        loading = true
        delay(220)
        val sql = "SELECT videos.* FROM videos INNER JOIN (SELECT vid, MIN(relevance) AS relevance FROM (SELECT vid, bm25(video_search) AS relevance FROM video_search WHERE video_search MATCH ? UNION ALL SELECT vid, bm25(mention_search) AS relevance FROM mention_search WHERE mention_search MATCH ?) GROUP BY vid) matches ON matches.vid = videos.vid WHERE videos.shelfLife != 'news' ORDER BY matches.relevance ASC, videos.score DESC LIMIT 60"
        results = runCatching { dao.searchVideos(SimpleSQLiteQuery(sql, arrayOf(match, match))) }.getOrDefault(emptyList())
        loading = false
        searched = true
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("SEARCH THE CATALOGUE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Find something worth your time.", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 10.dp), singleLine = true, placeholder = { Text("Videos, people, topics or HN comments") })
            Text("Search includes titles, channels, summaries, topics and recommendation discussions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (loading) item { CircularProgressIndicator() }
        if (searched && !loading) {
            item { Text("${results.size} results · ranked by relevance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (results.isEmpty()) item { Text("No matches. Try fewer or different keywords.") }
            items(results, key = { it.vid }) { video -> VideoRow(video) { onVideoClick(video.vid) } }
        }
    }
}
