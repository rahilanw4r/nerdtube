package com.bootscreen.nerdtube.ui.detail

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.MentionItem
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.ui.components.CarouselVideoCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    repository: CatalogueRepository,
    dao: NerdTubeDao,
    vid: String,
    onBack: () -> Unit,
    onVideoClick: (String) -> Unit
) {
    val context = LocalContext.current
    var video by remember(vid) { mutableStateOf<VideoItem?>(null) }
    var comments by remember(vid) { mutableStateOf<List<MentionItem>>(emptyList()) }
    var similarVideos by remember(vid) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var loading by remember(vid) { mutableStateOf(true) }
    var loadError by remember(vid) { mutableStateOf<String?>(null) }
    var reloadKey by remember(vid) { mutableIntStateOf(0) }
    var isLiked by remember(vid) { mutableStateOf(false) }
    var isWatchLater by remember(vid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(repository, dao, vid, reloadKey) {
        loading = true
        loadError = null
        try {
            val detail = repository.videoDetail(vid)
            video = detail.video
            comments = detail.mentions
            similarVideos = runCatching { repository.relatedVideos(vid, limit = 8) }.getOrDefault(emptyList())
            val loaded = detail.video
            dao.recordWatch(
                vid = loaded.vid,
                title = loaded.title,
                channel = loaded.channel,
                primaryTopic = loaded.primaryTopic,
                contentType = loaded.contentType,
                hnRecommenders = loaded.hnRecommenders,
                hnMentions = loaded.hnMentions,
                timestamp = System.currentTimeMillis()
            )
            val saved = dao.libraryEntry(vid)
            isLiked = saved?.likedAt != null
            isWatchLater = saved?.watchLaterAt != null
        } catch (err: Exception) {
            video = null
            loadError = err.message ?: "Unable to load video details."
        } finally {
            loading = false
        }
    }

    if (loading) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                strokeCap = StrokeCap.Round
            )
            Text("Loading video details…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val item = video
    if (item == null) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (loadError != null) "UNABLE TO LOAD VIDEO" else "VIDEO NOT FOUND",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                loadError ?: "This video is not available in the online catalogue.",
                style = MaterialTheme.typography.titleLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loadError != null) {
                    Button(onClick = { reloadKey++ }, shape = RoundedCornerShape(12.dp)) { Text("Retry") }
                }
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) { Text("Go back") }
            }
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            if (item.vid.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
                YouTubeEmbed(vid = item.vid)
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "Embedded playback is unavailable because this record has an invalid YouTube video ID.",
                        Modifier.padding(18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)
                    if (item.channel.isNotBlank()) {
                        Text(
                            item.channel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val badges = listOfNotNull(
                        item.contentType.takeIf { it.isNotBlank() }?.replaceFirstChar { c -> c.uppercase() },
                        item.level.takeIf { it.isNotBlank() }?.replaceFirstChar { c -> c.uppercase() },
                        item.primaryTopic.takeIf { it.isNotBlank() }
                    )
                    if (badges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            badges.forEachIndexed { idx, label ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (idx == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (idx == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    val years = listOfNotNull(item.hnFirstYear?.toString(), item.hnLastYear?.toString())
                        .distinct()
                        .joinToString(" – ")
                    val signalText = buildString {
                        append("${item.hnRecommenders} recommenders · ${item.hnMentions} mentions")
                        if (years.isNotBlank()) append(" · HN $years")
                    }
                    Text(
                        signalText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLiked) {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        dao.removeLike(item.vid)
                                        isLiked = false
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Liked")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        dao.addLike(
                                            vid = item.vid,
                                            title = item.title,
                                            channel = item.channel,
                                            primaryTopic = item.primaryTopic,
                                            contentType = item.contentType,
                                            hnRecommenders = item.hnRecommenders,
                                            hnMentions = item.hnMentions,
                                            timestamp = System.currentTimeMillis()
                                        )
                                        isLiked = true
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Like")
                            }
                        }

                        if (isWatchLater) {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        dao.removeWatchLater(item.vid)
                                        isWatchLater = false
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Saved")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        dao.addWatchLater(
                                            vid = item.vid,
                                            title = item.title,
                                            channel = item.channel,
                                            primaryTopic = item.primaryTopic,
                                            contentType = item.contentType,
                                            hnRecommenders = item.hnRecommenders,
                                            hnMentions = item.hnMentions,
                                            timestamp = System.currentTimeMillis()
                                        )
                                        isWatchLater = true
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save")
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        OutlinedButton(
                            onClick = { openExternal(context, item.url.ifBlank { "https://www.youtube.com/watch?v=${item.vid}" }) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open on YouTube", modifier = Modifier.size(16.dp))
                        }
                    }

                    if (item.summary.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            "ABOUT THIS VIDEO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(item.summary, style = MaterialTheme.typography.bodyMedium)
                    }

                    if (item.whyHn.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "WHY PEOPLE RECOMMEND IT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(item.whyHn, style = MaterialTheme.typography.bodyMedium)
                    }

                    val quoteText = item.quote?.text
                    if (!quoteText.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(Modifier.height(IntrinsicSize.Min)) {
                                Box(
                                    Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Column(
                                    Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "FEATURED RECOMMENDATION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "“$quoteText”",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic
                                    )
                                    val quoteLink = item.quote.hnCommentId?.let { "https://news.ycombinator.com/item?id=$it" }
                                    if (quoteLink != null) {
                                        TextButtonLink("Open original comment", quoteLink)
                                    }
                                }
                            }
                        }
                    }

                    val tags = item.tags.filter { it.isNotBlank() }
                    if (tags.isNotEmpty()) {
                        Text(
                            "TOPICS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        tag,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (similarVideos.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("More like this", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Related videos from Hacker News co-recommendations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(similarVideos, key = { "similar-${it.vid}" }) { related ->
                            CarouselVideoCard(related) { onVideoClick(related.vid) }
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Hacker News discussion", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${comments.size} recommendation comments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (comments.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "No recommendation comments are available for this video.",
                        Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(comments, key = { "${it.hnCommentId}-${it.author}-${it.month}" }) { comment ->
            RecommendationComment(comment) {
                openExternal(context, comment.hnUrl)
            }
        }
    }
}

@Composable
private fun RecommendationComment(comment: MentionItem, onOpen: () -> Unit) {
    val authorName = comment.author.ifBlank { "Hacker News user" }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(26.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                authorName.first().uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(authorName, style = MaterialTheme.typography.titleSmall)
                }
                if (comment.month.isNotBlank()) {
                    Text(
                        comment.month,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (comment.storyTitle.isNotBlank()) {
                Text(
                    comment.storyTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val body = comment.text.ifBlank { comment.quote.ifBlank { comment.why } }
            if (body.isNotBlank()) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
            if (comment.why.isNotBlank() && comment.why != body) {
                Text(
                    "Context: ${comment.why}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onOpen) {
                    Text("Open HN thread")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun TextButtonLink(label: String, url: String) {
    val context = LocalContext.current
    TextButton(
        onClick = { openExternal(context, url) },
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(label)
    }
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aspectRatio(16f / 9f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
        )
    }
    DisposableEffect(webView) {
        onDispose { webView.onPause(); webView.destroy() }
    }
}
