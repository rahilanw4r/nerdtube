package com.bootscreen.nerdtube.ui.detail

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.MentionItem
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.ui.components.ChannelAvatar
import com.bootscreen.nerdtube.ui.components.CompactVideoRow
import kotlinx.coroutines.launch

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
    var descriptionExpanded by remember(vid) { mutableStateOf(false) }
    var showAllComments by remember(vid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(repository, dao, vid, reloadKey) {
        loading = true
        loadError = null
        try {
            val detail = repository.videoDetail(vid)
            video = detail.video
            comments = detail.mentions
            similarVideos = runCatching { repository.relatedVideos(vid, limit = 10) }.getOrDefault(emptyList())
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
            loadError = err.message ?: "Unable to load video."
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Pinned full-bleed YouTube player at the top, just like YouTube mobile
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            if (vid.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
                YouTubeEmbed(vid = vid)
            }
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
            }
            return
        }

        val item = video
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        loadError ?: "Video unavailable",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (loadError != null) {
                            Button(onClick = { reloadKey++ }, shape = RoundedCornerShape(50)) { Text("Retry") }
                        }
                        OutlinedButton(onClick = onBack, shape = RoundedCornerShape(50)) { Text("Go back") }
                    }
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)

                    val years = listOfNotNull(item.hnFirstYear?.toString(), item.hnLastYear?.toString())
                        .distinct()
                        .joinToString("–")
                    val subline = listOfNotNull(
                        "${item.hnRecommenders} HN recommenders".takeIf { item.hnRecommenders > 0 },
                        "${item.hnMentions} comments".takeIf { item.hnMentions > 0 },
                        years.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (subline.isNotBlank()) {
                        Text(
                            subline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (item.channel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChannelAvatar(item.channel, modifier = Modifier.size(32.dp))
                            Column {
                                Text(item.channel, style = MaterialTheme.typography.titleSmall)
                                if (item.primaryTopic.isNotBlank()) {
                                    Text(
                                        item.primaryTopic,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        YtActionPill(
                            icon = if (isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                            label = if (isLiked) "Liked" else "Like",
                            active = isLiked,
                            onClick = {
                                scope.launch {
                                    if (isLiked) dao.removeLike(item.vid)
                                    else dao.addLike(
                                        vid = item.vid,
                                        title = item.title,
                                        channel = item.channel,
                                        primaryTopic = item.primaryTopic,
                                        contentType = item.contentType,
                                        hnRecommenders = item.hnRecommenders,
                                        hnMentions = item.hnMentions,
                                        timestamp = System.currentTimeMillis()
                                    )
                                    isLiked = !isLiked
                                }
                            }
                        )
                        YtActionPill(
                            icon = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            label = if (isWatchLater) "Saved" else "Watch later",
                            active = isWatchLater,
                            onClick = {
                                scope.launch {
                                    if (isWatchLater) dao.removeWatchLater(item.vid)
                                    else dao.addWatchLater(
                                        vid = item.vid,
                                        title = item.title,
                                        channel = item.channel,
                                        primaryTopic = item.primaryTopic,
                                        contentType = item.contentType,
                                        hnRecommenders = item.hnRecommenders,
                                        hnMentions = item.hnMentions,
                                        timestamp = System.currentTimeMillis()
                                    )
                                    isWatchLater = !isWatchLater
                                }
                            }
                        )
                        YtActionPill(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = "YouTube",
                            active = false,
                            onClick = {
                                openExternal(context, item.url.ifBlank { "https://www.youtube.com/watch?v=${item.vid}" })
                            }
                        )
                    }

                    if (item.whyHn.isNotBlank() || item.summary.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { descriptionExpanded = !descriptionExpanded },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (item.whyHn.isNotBlank()) "Why HN recommends it" else "Description",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Icon(
                                        if (descriptionExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val previewText = item.whyHn.ifBlank { item.summary }
                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = if (descriptionExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (descriptionExpanded) {
                                    if (item.summary.isNotBlank() && item.whyHn.isNotBlank()) {
                                        Text(
                                            item.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val quoteText = item.quote?.text
                                    if (!quoteText.isNullOrBlank()) {
                                        Text(
                                            "“$quoteText”",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (comments.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showAllComments = !showAllComments },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "HN Comments · ${comments.size}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (showAllComments) "Hide" else "Show all",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (!showAllComments) {
                                val top = comments.first()
                                val body = top.text.ifBlank { top.quote.ifBlank { top.why } }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChannelAvatar(top.author.ifBlank { "H" }, modifier = Modifier.size(24.dp))
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showAllComments) {
                items(comments, key = { "${it.hnCommentId}-${it.author}-${it.month}" }) { comment ->
                    CommentRow(comment) { openExternal(context, comment.hnUrl) }
                }
            }

            if (similarVideos.isNotEmpty()) {
                item {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        "Up next",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                items(similarVideos, key = { "related-${it.vid}" }) { related ->
                    CompactVideoRow(related, onClick = { onVideoClick(related.vid) })
                }
            }
        }
    }
}

@Composable
private fun YtActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun CommentRow(comment: MentionItem, onOpen: () -> Unit) {
    val authorName = comment.author.ifBlank { "hn_user" }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChannelAvatar(authorName, modifier = Modifier.size(24.dp))
            Text(
                "@$authorName · ${comment.month}".trimEnd(' ', '·'),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val body = comment.text.ifBlank { comment.quote.ifBlank { comment.why } }
        if (body.isNotBlank()) {
            Text(body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 32.dp))
        }
        if (comment.hnUrl.isNotBlank()) {
            TextButton(
                onClick = onOpen,
                modifier = Modifier.padding(start = 24.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Open on HN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
        }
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
        modifier = Modifier.fillMaxSize()
    )
    DisposableEffect(webView) {
        onDispose { webView.onPause(); webView.destroy() }
    }
}
