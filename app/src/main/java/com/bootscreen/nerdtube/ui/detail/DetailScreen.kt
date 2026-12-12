package com.bootscreen.nerdtube.ui.detail

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bootscreen.nerdtube.data.MentionEntity
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoEntity
import com.bootscreen.nerdtube.data.SimilarVideosIndex
import com.bootscreen.nerdtube.ui.components.VideoRow
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(dao: NerdTubeDao, vid: String, onBack: () -> Unit, onVideoClick: (String) -> Unit) {
    val context = LocalContext.current
    var video by remember(vid) { mutableStateOf<VideoEntity?>(null) }
    var comments by remember(vid) { mutableStateOf<List<MentionEntity>>(emptyList()) }
    var similarVideos by remember(vid) { mutableStateOf<List<VideoEntity>>(emptyList()) }
    var loading by remember(vid) { mutableStateOf(true) }
    var isLiked by remember(vid) { mutableStateOf(false) }
    var isWatchLater by remember(vid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao, vid) {
        loading = true
        video = dao.video(vid)
        comments = dao.recommendationsFor(vid)
        val similarIds = SimilarVideosIndex.relatedVideoIds(context, vid)
        val similarById = if (similarIds.isEmpty()) emptyMap() else dao.videosByIds(similarIds).associateBy { it.vid }
        similarVideos = similarIds.mapNotNull { similarById[it] }.filter { it.vid != vid && it.shelfLife != "news" }
        dao.recordWatch(vid, System.currentTimeMillis())
        val saved = dao.libraryEntry(vid)
        isLiked = saved?.likedAt != null
        isWatchLater = saved?.watchLaterAt != null
        loading = false
    }

    if (loading) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Loading video details…")
        }
        return
    }

    val item = video
    if (item == null) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("VIDEO NOT FOUND", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("This video is not present in the installed dataset.", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = onBack) { Text("Go back") }
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (item.vid.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
                YouTubeEmbed(vid = item.vid)
            } else {
                Text(
                    "Embedded playback is unavailable because this record has an invalid YouTube video ID.",
                    Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(item.title, style = MaterialTheme.typography.headlineSmall)
                if (item.channel.isNotBlank()) Text(item.channel, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val facts = listOfNotNull(
                    item.contentType.takeIf { it.isNotBlank() }?.replaceFirstChar { c -> c.uppercase() },
                    item.level.takeIf { it.isNotBlank() }?.replaceFirstChar { c -> c.uppercase() },
                    item.primaryTopic.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (facts.isNotBlank()) Text(facts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    "${item.hnRecommenders} recommenders · ${item.hnMentions} mentions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            if (isLiked) dao.removeLike(item.vid) else dao.addLike(item.vid, System.currentTimeMillis())
                            isLiked = !isLiked
                        }
                    }) { Text(if (isLiked) "Liked" else "Like") }
                    OutlinedButton(onClick = {
                        scope.launch {
                            if (isWatchLater) dao.removeWatchLater(item.vid) else dao.addWatchLater(item.vid, System.currentTimeMillis())
                            isWatchLater = !isWatchLater
                        }
                    }) { Text(if (isWatchLater) "Saved for later" else "Watch later") }
                }
                if (item.summary.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("ABOUT THIS VIDEO", style = MaterialTheme.typography.labelMedium)
                    Text(item.summary, style = MaterialTheme.typography.bodyMedium)
                }
                if (item.whyHn.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("WHY PEOPLE RECOMMEND IT", style = MaterialTheme.typography.labelMedium)
                    Text(item.whyHn, style = MaterialTheme.typography.bodyMedium)
                }
                if (item.quoteText?.isNotBlank() == true) {
                    Spacer(Modifier.height(4.dp))
                    Text("FEATURED RECOMMENDATION", style = MaterialTheme.typography.labelMedium)
                    Text("“${item.quoteText}”", style = MaterialTheme.typography.bodyMedium)
                    val quoteLink = item.quoteHnCommentId?.let { "https://news.ycombinator.com/item?id=$it" }
                    if (quoteLink != null) {
                        TextButtonLink("Open original comment", quoteLink)
                    }
                }
                val tags = runCatching {
                    org.json.JSONArray(item.tagsJson).let { array -> (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() } }
                }.getOrDefault(emptyList())
                if (tags.isNotEmpty()) {
                    Text("TOPICS", style = MaterialTheme.typography.labelMedium)
                    Text(tags.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val years = listOfNotNull(item.hnFirstYear?.toString(), item.hnLastYear?.toString()).distinct().joinToString(" – ")
                if (years.isNotBlank()) Text("Recommended on Hacker News: $years", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            }
        }
        if (similarVideos.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    Text("MORE LIKE THIS", style = MaterialTheme.typography.titleLarge)
                    Text("Nearest neighbours from the dataset's on-device video embeddings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(similarVideos, key = { "similar-${it.vid}" }) { related ->
                VideoRow(related) { onVideoClick(related.vid) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Text("THE HACKER NEWS DISCUSSION", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${comments.size} recommendation comments from the dataset",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (comments.isEmpty()) {
            item {
                Text(
                    "No recommendation comments are available for this video in the installed export.",
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        items(comments, key = { "${it.hnCommentId}-${it.vid}" }) { comment ->
            RecommendationComment(comment) {
                openExternal(context, comment.hnUrl)
            }
        }
        item {
            Button(
                onClick = { openExternal(context, item.url) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            ) { Text("Open video on YouTube") }
        }
    }
}

@Composable
private fun RecommendationComment(comment: MentionEntity, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(comment.author.ifBlank { "Hacker News user" }, style = MaterialTheme.typography.titleSmall)
                Text(comment.month, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (comment.storyTitle.isNotBlank()) Text(comment.storyTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            val body = comment.text.ifBlank { comment.quote.ifBlank { comment.why } }
            if (body.isNotBlank()) Text(body, style = MaterialTheme.typography.bodyMedium)
            if (comment.why.isNotBlank() && comment.why != body) {
                Text("Context: ${comment.why}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onOpen) { Text("Open Hacker News thread") }
        }
    }
}

@Composable
private fun TextButtonLink(label: String, url: String) {
    val context = LocalContext.current
    androidx.compose.material3.TextButton(onClick = { openExternal(context, url) }) { Text(label) }
}

private fun openExternal(context: android.content.Context, url: String) {
    if (url.isBlank()) return
    val uri = runCatching { url.toUri() }.getOrNull() ?: return
    val allowedHosts = setOf(
        "youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be",
        "news.ycombinator.com"
    )
    val host = uri.host?.lowercase() ?: return
    if (uri.scheme != "https" || host !in allowedHosts) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbed(vid: String) {
    val context = LocalContext.current
    val webView = remember(vid) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.safeBrowsingEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient = WebChromeClient()
            // YouTube's embedded player may rely on third-party cookies in WebView.
            android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    return !target.startsWith("https://www.youtube-nocookie.com/") &&
                        !target.startsWith("https://www.youtube.com/")
                }
            }
            val html = """
                <!doctype html><html><head>
                <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
                <style>html,body{margin:0;padding:0;background:#000;width:100%;height:100%;overflow:hidden}
                iframe{border:0;width:100%;height:100%}</style></head><body>
                <iframe src="https://www.youtube-nocookie.com/embed/$vid?playsinline=1&rel=0&enablejsapi=1&origin=https%3A%2F%2Fcom.bootscreen.nerdtube&widget_referrer=https%3A%2F%2Fcom.bootscreen.nerdtube%2F"
                title="YouTube video player" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
                </body></html>
            """.trimIndent()
            loadDataWithBaseURL("https://com.bootscreen.nerdtube/", html, "text/html", "UTF-8", null)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { webView.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { webView.onResume() }
    AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .aspectRatio(16f / 9f).clip(RoundedCornerShape(24.dp))
    )
    DisposableEffect(webView) {
        onDispose { webView.onPause(); webView.destroy() }
    }
}
