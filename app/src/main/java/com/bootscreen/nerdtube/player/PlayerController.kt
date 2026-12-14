package com.bootscreen.nerdtube.player

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("Repeat all"),
    ONE("Repeat one")
}

data class PlayerUiState(
    val currentVideo: VideoItem? = null,
    val queue: List<VideoItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val sleepTimerMinutesRemaining: Int = 0,
    val errorMessage: String? = null,
    val isPlayerExpanded: Boolean = false
)

/**
 * Single app-scoped video player controller managing WebView playback,
 * queue state, MediaSession, AudioFocus, sleep timer, and progress persistence.
 */
class PlayerController(
    context: Context,
    private val dao: NerdTubeDao,
    private val preferences: AppPreferences
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(
        PlayerUiState(playbackSpeed = preferences.preferredSpeed)
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _fullscreenView = MutableStateFlow<View?>(null)
    val fullscreenView: StateFlow<View?> = _fullscreenView.asStateFlow()
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private var webView: WebView? = null
    private var playerReady = false
    private var usingFallback = false
    private var pendingVid: String? = null
    private var pendingStartSeconds: Int = 0
    private var lastSavedSecond = -10
    private var sleepTimerJob: Job? = null
    private var readyTimeoutJob: Job? = null

    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
            AudioManager.AUDIOFOCUS_GAIN -> play()
        }
    }

    private val mediaSession = MediaSession(appContext, "NerdTubeMediaSession").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onPlay() = play()
            override fun onPause() = pause()
            override fun onSkipToNext() = next()
            override fun onSkipToPrevious() = previous()
            override fun onSeekTo(pos: Long) = seekTo((pos / 1000L).toInt())
        })
        isActive = true
    }

    fun getOrCreateWebView(): WebView {
        webView?.let { return it }
        return createWebView().also { webView = it }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        return WebView(appContext).apply {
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
            addJavascriptInterface(PlayerJsBridge(), "NerdPlayerBridge")
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null) {
                        customViewCallback = callback
                        _fullscreenView.value = view
                    }
                }

                override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    _fullscreenView.value = null
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    return url.startsWith("https://www.youtube.com/watch") || url.startsWith("https://youtu.be/")
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        _state.update { it.copy(errorMessage = "Unable to load video player.", isBuffering = false) }
                    }
                }
            }
            loadDataWithBaseURL(
                "https://nerdtube-api.rahilanw4r.workers.dev",
                buildIframeHtml(),
                "text/html",
                "UTF-8",
                "https://nerdtube-api.rahilanw4r.workers.dev"
            )
        }
    }

    fun playVideo(video: VideoItem, expandPlayer: Boolean = true) {
        val existingIdx = _state.value.queue.indexOfFirst { it.vid == video.vid }
        if (existingIdx >= 0) {
            _state.update {
                it.copy(
                    currentVideo = video,
                    currentIndex = existingIdx,
                    errorMessage = null,
                    isBuffering = true,
                    isPlayerExpanded = expandPlayer
                )
            }
        } else {
            val newQueue = _state.value.queue + video
            _state.update {
                it.copy(
                    currentVideo = video,
                    queue = newQueue,
                    currentIndex = newQueue.lastIndex,
                    errorMessage = null,
                    isBuffering = true,
                    isPlayerExpanded = expandPlayer
                )
            }
        }
        loadIntoPlayer(video)
    }

    fun playPlaylist(videos: List<VideoItem>, shuffle: Boolean = false) {
        if (videos.isEmpty()) return
        val ordered = if (shuffle) videos.shuffled() else videos
        val first = ordered.first()
        _state.update {
            it.copy(
                currentVideo = first,
                queue = ordered,
                currentIndex = 0,
                shuffleEnabled = shuffle,
                errorMessage = null,
                isBuffering = true,
                isPlayerExpanded = true
            )
        }
        loadIntoPlayer(first)
    }

    fun playNext(video: VideoItem) {
        _state.update { current ->
            val list = current.queue.toMutableList()
            val insertAt = if (current.currentIndex >= 0) current.currentIndex + 1 else 0
            list.add(insertAt.coerceAtMost(list.size), video)
            current.copy(queue = list)
        }
    }

    fun addToQueue(video: VideoItem) {
        _state.update { current ->
            if (current.queue.any { it.vid == video.vid }) current
            else current.copy(queue = current.queue + video)
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { current ->
            if (index !in current.queue.indices) return@update current
            val updated = current.queue.toMutableList().apply { removeAt(index) }
            val newIndex = when {
                updated.isEmpty() -> -1
                index < current.currentIndex -> current.currentIndex - 1
                index == current.currentIndex -> current.currentIndex.coerceAtMost(updated.lastIndex)
                else -> current.currentIndex
            }
            val nextVideo = if (newIndex in updated.indices) updated[newIndex] else null
            if (index == current.currentIndex && nextVideo != null) {
                loadIntoPlayer(nextVideo)
            } else if (nextVideo == null) {
                pause()
            }
            current.copy(queue = updated, currentIndex = newIndex, currentVideo = nextVideo)
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        _state.update { current ->
            if (from !in current.queue.indices || to !in current.queue.indices || from == to) return@update current
            val list = current.queue.toMutableList()
            val item = list.removeAt(from)
            list.add(to, item)
            val newIndex = list.indexOfFirst { it.vid == current.currentVideo?.vid }
            current.copy(queue = list, currentIndex = newIndex)
        }
    }

    fun clearQueue() {
        val current = _state.value.currentVideo
        _state.update {
            if (current != null) it.copy(queue = listOf(current), currentIndex = 0)
            else it.copy(queue = emptyList(), currentIndex = -1)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        val target = queue[index]
        _state.update {
            it.copy(currentVideo = target, currentIndex = index, errorMessage = null, isBuffering = true)
        }
        loadIntoPlayer(target)
    }

    fun next() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val nextIndex = when {
            current.repeatMode == RepeatMode.ONE -> current.currentIndex
            current.shuffleEnabled && current.queue.size > 1 -> {
                (current.queue.indices - current.currentIndex).random()
            }
            current.currentIndex + 1 < current.queue.size -> current.currentIndex + 1
            current.repeatMode == RepeatMode.ALL -> 0
            else -> return
        }
        jumpToQueueIndex(nextIndex)
    }

    fun previous() {
        val current = _state.value
        if (current.positionSeconds > 5) {
            seekTo(0)
            return
        }
        if (current.queue.isEmpty()) return
        val prevIndex = when {
            current.currentIndex - 1 >= 0 -> current.currentIndex - 1
            current.repeatMode == RepeatMode.ALL -> current.queue.lastIndex
            else -> 0
        }
        jumpToQueueIndex(prevIndex)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _state.update { it.copy(isPlayerExpanded = expanded) }
    }

    fun closePlayer() {
        pause()
        sleepTimerJob?.cancel()
        _state.update {
            it.copy(
                currentVideo = null,
                isPlaying = false,
                isBuffering = false,
                positionSeconds = 0,
                durationSeconds = 0,
                isPlayerExpanded = false,
                sleepTimerMinutesRemaining = 0,
                errorMessage = null
            )
        }
    }

    fun play() {
        requestAudioFocus()
        evalJs("if (window.ntPlayer && window.ntPlayer.playVideo) window.ntPlayer.playVideo();")
    }

    fun pause() {
        evalJs("if (window.ntPlayer && window.ntPlayer.pauseVideo) window.ntPlayer.pauseVideo();")
        _state.update { it.copy(isPlaying = false) }
        updateMediaSessionPlaybackState(false)
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    fun seekTo(seconds: Int) {
        val clamped = seconds.coerceAtLeast(0)
        _state.update { it.copy(positionSeconds = clamped) }
        evalJs("if (window.ntPlayer && window.ntPlayer.seekTo) window.ntPlayer.seekTo($clamped, true);")
    }

    fun seekBy(deltaSeconds: Int) {
        seekTo((_state.value.positionSeconds + deltaSeconds).coerceAtLeast(0))
    }

    fun setPlaybackSpeed(speed: Float) {
        preferences.preferredSpeed = speed
        _state.update { it.copy(playbackSpeed = speed) }
        evalJs("if (window.ntPlayer && window.ntPlayer.setPlaybackRate) window.ntPlayer.setPlaybackRate($speed);")
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = 0) }
            return
        }
        _state.update { it.copy(sleepTimerMinutesRemaining = minutes) }
        sleepTimerJob = scope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining--
                _state.update { it.copy(sleepTimerMinutesRemaining = remaining) }
            }
            pause()
        }
    }

    fun onLifecyclePause(isInPip: Boolean) {
        if (!isInPip) {
            webView?.onPause()
        }
    }

    fun onLifecycleResume() {
        webView?.onResume()
    }

    fun release() {
        sleepTimerJob?.cancel()
        abandonAudioFocus()
        mediaSession.release()
        webView?.destroy()
        webView = null
    }

    private fun loadIntoPlayer(video: VideoItem) {
        readyTimeoutJob?.cancel()
        if (!video.vid.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Invalid video ID."
                )
            }
            return
        }
        requestAudioFocus()
        updateMediaSessionMetadata(video)
        lastSavedSecond = -10
        readyTimeoutJob = scope.launch {
            delay(12_000L)
            if (_state.value.currentVideo?.vid == video.vid && _state.value.isBuffering) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        errorMessage = "Embedded player timed out. You can open it in YouTube."
                    )
                }
            }
        }
        scope.launch {
            val savedEntry = if (preferences.rememberPosition) {
                runCatching { dao.libraryEntry(video.vid) }.getOrNull()
            } else null
            val startAt = if (savedEntry != null && savedEntry.positionSeconds > 5 &&
                (savedEntry.durationSeconds == 0 || savedEntry.positionSeconds < savedEntry.durationSeconds - 15)
            ) {
                savedEntry.positionSeconds
            } else 0

            if (!preferences.pauseWatchHistory) {
                runCatching { dao.recordWatch(video) }
            }

            _state.update {
                it.copy(
                    positionSeconds = startAt,
                    durationSeconds = video.durationSeconds
                )
            }
            if (usingFallback) {
                usingFallback = false
                playerReady = false
                pendingVid = video.vid
                pendingStartSeconds = startAt
                mainHandler.post {
                    webView?.loadDataWithBaseURL(
                        "https://nerdtube-api.rahilanw4r.workers.dev",
                        buildIframeHtml(),
                        "text/html",
                        "UTF-8",
                        "https://nerdtube-api.rahilanw4r.workers.dev"
                    )
                }
            } else if (playerReady) {
                evalJs("if (window.ntLoadVideo) window.ntLoadVideo('${video.vid}', $startAt, ${preferences.preferredSpeed});")
            } else {
                pendingVid = video.vid
                pendingStartSeconds = startAt
                getOrCreateWebView()
            }
        }
    }

    private fun evalJs(script: String) {
        mainHandler.post {
            webView?.evaluateJavascript(script, null)
        }
    }

    private fun requestAudioFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    }

    private fun updateMediaSessionMetadata(video: VideoItem) {
        val meta = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, video.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, video.channel)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, video.durationSeconds * 1000L)
            .build()
        mediaSession.setMetadata(meta)
    }

    private fun updateMediaSessionPlaybackState(playing: Boolean) {
        val ps = if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO
        mediaSession.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(ps, _state.value.positionSeconds * 1000L, _state.value.playbackSpeed)
                .build()
        )
    }

    private inner class PlayerJsBridge {
        @JavascriptInterface
        fun onPlayerReady() {
            mainHandler.post {
                playerReady = true
                val vid = pendingVid
                if (vid != null) {
                    val start = pendingStartSeconds
                    pendingVid = null
                    evalJs("if (window.ntLoadVideo) window.ntLoadVideo('$vid', $start, ${_state.value.playbackSpeed});")
                }
            }
        }

        @JavascriptInterface
        fun onStateChange(ytState: Int) {
            mainHandler.post {
                when (ytState) {
                    1 -> { // PLAYING
                        readyTimeoutJob?.cancel()
                        _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
                        updateMediaSessionPlaybackState(true)
                    }
                    2 -> { // PAUSED
                        readyTimeoutJob?.cancel()
                        _state.update { it.copy(isPlaying = false, isBuffering = false) }
                        updateMediaSessionPlaybackState(false)
                    }
                    3 -> { // BUFFERING
                        _state.update { it.copy(isBuffering = true) }
                    }
                    0 -> { // ENDED
                        _state.update { it.copy(isPlaying = false, isBuffering = false) }
                        updateMediaSessionPlaybackState(false)
                        if (preferences.autoplayNext || _state.value.repeatMode != RepeatMode.OFF) {
                            next()
                        }
                    }
                }
            }
        }

        @JavascriptInterface
        fun onProgress(currentSec: Int, durationSec: Int) {
            mainHandler.post {
                val vid = _state.value.currentVideo?.vid ?: return@post
                _state.update {
                    it.copy(
                        positionSeconds = currentSec.coerceAtLeast(0),
                        durationSeconds = if (durationSec > 0) durationSec else it.durationSeconds
                    )
                }
                if (!preferences.pauseWatchHistory && kotlin.math.abs(currentSec - lastSavedSecond) >= 5) {
                    lastSavedSecond = currentSec
                    scope.launch {
                        runCatching { dao.updatePlaybackPosition(vid, currentSec, durationSec) }
                    }
                }
            }
        }

        @JavascriptInterface
        fun onError(code: Int) {
            mainHandler.post {
                readyTimeoutJob?.cancel()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "Playback unavailable in embedded player (error $code)."
                    )
                }
            }
        }
    }

    fun openWebFallback(vid: String) {
        readyTimeoutJob?.cancel()
        usingFallback = true
        playerReady = false
        _state.update { it.copy(errorMessage = null, isBuffering = false) }
        mainHandler.post {
            webView?.loadUrl("https://m.youtube.com/watch?v=$vid")
        }
    }

    private fun buildIframeHtml(): String = """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
            #player { width:100%; height:100%; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ntPlayer = null;
            var progressTimer = null;
            function onYouTubeIframeAPIReady() {
              ntPlayer = new YT.Player('player', {
                width: '100%',
                height: '100%',
                playerVars: {
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  fs: 1,
                  enablejsapi: 1,
                  origin: 'https://nerdtube-api.rahilanw4r.workers.dev',
                  widget_referrer: 'https://nerdtube-api.rahilanw4r.workers.dev/'
                },
                events: {
                  onReady: function() {
                    NerdPlayerBridge.onPlayerReady();
                    if (!progressTimer) {
                      progressTimer = setInterval(function() {
                        if (ntPlayer && ntPlayer.getCurrentTime) {
                          var cur = Math.floor(ntPlayer.getCurrentTime() || 0);
                          var dur = Math.floor(ntPlayer.getDuration() || 0);
                          NerdPlayerBridge.onProgress(cur, dur);
                        }
                      }, 1000);
                    }
                  },
                  onStateChange: function(e) {
                    NerdPlayerBridge.onStateChange(e.data);
                  },
                  onError: function(e) {
                    NerdPlayerBridge.onError(e.data);
                  }
                }
              });
            }
            window.ntLoadVideo = function(vid, startSec, speed) {
              if (!ntPlayer) return;
              ntPlayer.loadVideoById({ videoId: vid, startSeconds: startSec || 0 });
              if (speed && ntPlayer.setPlaybackRate) {
                setTimeout(function() { ntPlayer.setPlaybackRate(speed); }, 400);
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
