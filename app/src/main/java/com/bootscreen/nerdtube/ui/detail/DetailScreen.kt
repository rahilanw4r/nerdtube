package com.bootscreen.nerdtube.ui.detail

import android.annotation.SuppressLint
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.bootscreen.nerdtube.ui.components.LiquidGlassSurface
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
    var isSaved by remember(vid) { mutableStateOf(false) }
    var descriptionExpanded by remember(vid) { mutableStateOf(false) }
    var showAllComments by remember(vid) { mutableStateOf(false) }
    var fullscreenView by remember { mutableStateOf<View?>(null) }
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
            isSaved = saved?.watchLaterAt != null
        } catch (err: Exception) {
            video = null
            loadError = err.message ?: "Unable to load video."
        } finally {
            loading = false
        }
    }

    if (fullscreenView != null) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        fullscreenView?.let { v ->
                            (v.parent as? ViewGroup)?.removeView(v)
                            addView(v, ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            ))
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            if (vid.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
                YouTubeEmbed(
                    vid = vid,
                    onEnterFullscreen = { fullscreenView = it },
                    onExitFullscreen = { fullscreenView = null },
                    onOpenExternal = { openExternal(context, "https://www.youtube.com/watch?v=$vid") }
                )
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                shape = CircleShape,
                color = Color(0x99090B10)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)

                    val years = listOfNotNull(item.hnFirstYear?.toString(), item.hnLastYear?.toString())
                        .distinct()
                        .joinToString("–")
                    val subline = listOfNotNull(
                        "${item.hnRecommenders} picks".takeIf { item.hnRecommenders > 0 },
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
                            ChannelAvatar(item.channel, modifier = Modifier.size(34.dp))
                            Column(Modifier.weight(1f)) {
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
                        GlassActionPill(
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
                        GlassActionPill(
                            icon = if (isSaved) Icons.Rounded.CheckCircle else Icons.Outlined.Download,
                            label = if (isSaved) "Saved" else "Download",
                            active = isSaved,
                            onClick = {
                                scope.launch {
                                    if (isSaved) dao.removeWatchLater(item.vid)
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
                                    isSaved = !isSaved
                                }
                            }
                        )
                        GlassActionPill(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            active = false,
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, item.title)
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${item.title}\nhttps://www.youtube.com/watch?v=${item.vid}"
                                    )
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share video"))
                                }
                            }
                        )
                        GlassActionPill(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = "YouTube",
                            active = false,
                            onClick = {
                                openExternal(context, item.url.ifBlank { "https://www.youtube.com/watch?v=${item.vid}" })
                            }
                        )
                    }

                    if (item.whyHn.isNotBlank() || item.summary.isNotBlank()) {
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { descriptionExpanded = !descriptionExpanded },
                            shape = RoundedCornerShape(16.dp),
                            alpha = 0.72f
                        ) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("About this video", style = MaterialTheme.typography.titleSmall)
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
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showAllComments = !showAllComments },
                        shape = RoundedCornerShape(16.dp),
                        alpha = 0.72f
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Comments · ${comments.size}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (showAllComments) "Hide" else "Show all",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (!showAllComments) {
                                val top = comments.first()
                                val body = top.text.ifBlank { top.quote.ifBlank { top.why } }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChannelAvatar(top.author.ifBlank { "C" }, modifier = Modifier.size(24.dp))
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
                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        "Up next",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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
private fun GlassActionPill(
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
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = androidx.compose.foundation.BorderStroke(
            0.75.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun CommentRow(comment: MentionItem, onOpen: () -> Unit) {
    val authorName = comment.author.ifBlank { "member" }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                Text("View thread", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
private fun YouTubeEmbed(
    vid: String,
    onEnterFullscreen: (View) -> Unit,
    onExitFullscreen: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val context = LocalContext.current
    var embedFailed by remember(vid) { mutableStateOf(false) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val webView = remember(vid) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadsImagesAutomatically = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null) {
                        customViewCallback = callback
                        onEnterFullscreen(view)
                    }
                }

                override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    onExitFullscreen()
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    if (target.startsWith("https://www.youtube.com/watch") || target.startsWith("https://youtu.be/")) {
                        onOpenExternal()
                        return true
                    }
                    return false
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        embedFailed = true
                    }
                }
            }
            val embedUrl = "https://www.youtube.com/embed/$vid?playsinline=1&rel=0&modestbranding=1"
            loadUrl(embedUrl, mapOf("Referer" to "https://www.youtube.com/"))
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { webView.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { webView.onResume() }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
        if (embedFailed) {
            Box(
                Modifier.fillMaxSize().background(Color(0xCC090B10)),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = onOpenExternal, shape = RoundedCornerShape(50)) {
                    Text("Watch in YouTube")
                }
            }
        }
    }

    DisposableEffect(webView) {
        onDispose {
            customViewCallback?.onCustomViewHidden()
            webView.onPause()
            webView.destroy()
        }
    }
}
