package com.bootscreen.nerdtube.ui.browse

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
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
fun BrowseScreen(dao: NerdTubeDao, onVideoClick: (String) -> Unit) {
    var types by remember { mutableStateOf(emptyList<String>()) }
    var topics by remember { mutableStateOf(emptyList<String>()) }
    var type by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("score") }
    var query by remember { mutableStateOf("") }
    var videos by remember { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var limit by remember { mutableIntStateOf(30) }
    var sortMenu by remember { mutableStateOf(false) }
    LaunchedEffect(dao) { types = dao.contentTypes(); topics = dao.topics() }
    LaunchedEffect(type, topic, sort, query, limit) {
        loading = true
        delay(120)
        val match = SearchQueryBuilder.build(query)
        videos = runCatching {
            if (match.isBlank()) dao.browseVideos(type, topic, sort, limit, 0)
            else dao.searchVideos(SimpleSQLiteQuery("SELECT videos.* FROM videos INNER JOIN (SELECT vid, MIN(relevance) AS relevance FROM (SELECT vid, bm25(video_search) AS relevance FROM video_search WHERE video_search MATCH ? UNION ALL SELECT vid, bm25(mention_search) AS relevance FROM mention_search WHERE mention_search MATCH ?) GROUP BY vid) matches ON matches.vid = videos.vid WHERE videos.shelfLife != 'news' AND (? = '' OR videos.contentType = ?) AND (? = '' OR videos.primaryTopic = ?) ORDER BY matches.relevance ASC, videos.score DESC LIMIT ?", arrayOf(match, match, type, type, topic, topic, limit)))
        }.getOrDefault(emptyList())
        loading = false
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("THE CATALOGUE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Browse the long-form.", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(query, { query = it; limit = 30 }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search titles, channels, topics and discussions") })
        }
        item {
            Text("TYPE", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(type.isEmpty(), { type = "" }, label = { Text("All") })
                types.forEach { value -> FilterChip(type == value, { type = if (type == value) "" else value }, label = { Text(value.replaceFirstChar { c -> c.uppercase() }) }) }
            }
        }
        item {
            Text("TOPIC", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(topic.isEmpty(), { topic = "" }, label = { Text("All topics") })
                topics.take(30).forEach { value -> FilterChip(topic == value, { topic = if (topic == value) "" else value }, label = { Text(value) }) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { sortMenu = true }) { Text("Sort: " + when(sort) { "discussed" -> "Most discussed"; "recommenders" -> "Most recommenders"; "recent" -> "Recent HN activity"; else -> "Recommended" }) }
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        listOf("score" to "Recommended", "discussed" to "Most discussed", "recommenders" to "Most recommenders", "recent" to "Recent HN activity").forEach { pair ->
                            DropdownMenuItem(text = { Text(pair.second) }, onClick = { sort = pair.first; sortMenu = false })
                        }
                    }
                }
                TextButton(onClick = { type = ""; topic = ""; sort = "score"; query = ""; limit = 30 }) { Text("Clear filters") }
            }
        }
        item { Text(videos.size.toString() + " videos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (!loading && videos.isEmpty()) item { Text("No matches. Try a broader search or clear a filter.") }
        items(videos, key = { it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        if (videos.size >= limit) item { OutlinedButton(onClick = { limit += 30 }, Modifier.fillMaxWidth()) { Text("Load more") } }
    }
}
