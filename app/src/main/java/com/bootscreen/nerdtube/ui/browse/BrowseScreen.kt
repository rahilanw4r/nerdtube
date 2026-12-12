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
import androidx.sqlite.db.SimpleSQLiteQuery
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.SearchQueryBuilder
import com.bootscreen.nerdtube.data.VideoEntity
import com.bootscreen.nerdtube.ui.components.VideoRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 30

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
    var loadingMore by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao) {
        types = dao.contentTypes()
        topics = dao.topics()
    }

    suspend fun fetchPage(offset: Int): List<VideoEntity> {
        val match = SearchQueryBuilder.build(query)
        if (query.isNotBlank() && match.isBlank()) return emptyList()
        if (match.isBlank()) return dao.browseVideos(type, topic, sort, PAGE_SIZE, offset)
        val sql = """
            SELECT videos.* FROM videos
            INNER JOIN (
                SELECT vid, MIN(relevance) AS relevance
                FROM (
                    SELECT vid, bm25(video_search) AS relevance
                    FROM video_search WHERE video_search MATCH ?
                    UNION ALL
                    SELECT vid, bm25(mention_search) AS relevance
                    FROM mention_search WHERE mention_search MATCH ?
                )
                GROUP BY vid
            ) matches ON matches.vid = videos.vid
            WHERE videos.shelfLife != 'news'
              AND (? = '' OR videos.contentType = ?)
              AND (? = '' OR videos.primaryTopic = ?)
            ORDER BY matches.relevance ASC, videos.score DESC
            LIMIT ? OFFSET ?
        """.trimIndent()
        return dao.searchVideos(SimpleSQLiteQuery(sql, arrayOf(match, match, type, type, topic, topic, PAGE_SIZE, offset)))
    }

    LaunchedEffect(type, topic, sort, query, dao) {
        loading = true
        loadingMore = false
        delay(120)
        videos = runCatching { fetchPage(0) }.getOrDefault(emptyList())
        hasMore = videos.size == PAGE_SIZE
        loading = false
    }

    fun loadMore() {
        if (loading || loadingMore) return
        loadingMore = true
        scope.launch {
            val nextPage = runCatching { fetchPage(videos.size) }.getOrDefault(emptyList())
            videos = videos + nextPage
            hasMore = nextPage.size == PAGE_SIZE
            loadingMore = false
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("THE CATALOGUE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Browse the long-form.", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search titles, channels, topics and discussions") })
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
                    OutlinedButton(onClick = { sortMenu = true }) {
                        Text("Sort: " + when(sort) { "discussed" -> "Most discussed"; "recommenders" -> "Most recommenders"; "recent" -> "Recent HN activity"; else -> "Recommended" })
                    }
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        listOf("score" to "Recommended", "discussed" to "Most discussed", "recommenders" to "Most recommenders", "recent" to "Recent HN activity").forEach { pair ->
                            DropdownMenuItem(text = { Text(pair.second) }, onClick = { sort = pair.first; sortMenu = false })
                        }
                    }
                }
                TextButton(onClick = { type = ""; topic = ""; sort = "score"; query = "" }) { Text("Clear filters") }
            }
        }
        item { Text(videos.size.toString() + " videos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (!loading && videos.isEmpty()) item { Text("No matches. Try a broader search or clear a filter.") }
        items(videos, key = { it.vid }) { VideoRow(it) { onVideoClick(it.vid) } }
        if (!loading && hasMore) {
            item {
                OutlinedButton(onClick = ::loadMore, modifier = Modifier.fillMaxWidth(), enabled = !loadingMore) {
                    if (loadingMore) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Load more")
                }
            }
        }
    }
}
