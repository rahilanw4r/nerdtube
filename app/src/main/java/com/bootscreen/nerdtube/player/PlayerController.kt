package com.bootscreen.nerdtube.player

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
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
import org.json.JSONArray
import org.json.JSONObject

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
    val availableSpeeds: List<Float> = PlayerTrackModels.ALL_SPEED_OPTIONS,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val sleepTimerMinutesRemaining: Int = 0,
    val sleepEndOfVideo: Boolean = false,
    val errorMessage: String? = null,
    val isPlayerExpanded: Boolean = false,
    val isUsingWebFallback: Boolean = false,
    val bufferedFraction: Float = 0f,
    val qualityLabel: String = "",
    val currentQualityCode: String = "auto",
    val availableQualities: List<String> = emptyList(),
    val preferredQualityCode: String = "auto",
    val qualityMismatchHint: String? = null,
    val captionsEnabled: Boolean = false,
    val captionsAvailable: Boolean = false,
    val captionTracks: List<CaptionTrack> = emptyList(),
    val activeCaptionTrack: CaptionTrack? = null,
    val translationLanguages: List<TranslationLanguage> = emptyList(),
    val activeTranslationLanguage: TranslationLanguage? = null,
    val captionFontSize: Int = 0,
    val loopVideo: Boolean = false,
    val supportsDocumentStartScript: Boolean = false
)

/**
 * Single app-scoped video player controller managing WebView playback,
 * queue state, MediaSession, sleep timer, quality/caption tracks, and progress persistence.
 */
class PlayerController(
    context: Context,
    private val dao: NerdTubeDao,
    private val preferences: AppPreferences
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val supportsDocStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)

    private val _state = MutableStateFlow(
        PlayerUiState(
            playbackSpeed = preferences.preferredSpeed,
            preferredQualityCode = preferences.preferredQuality,
            captionFontSize = preferences.captionFontSize,
            supportsDocumentStartScript = supportsDocStart
        )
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
    private var qualityVerifyJob: Job? = null
    private var relatedVideoLookup: (suspend (String) -> List<VideoItem>)? = null
    private var autoAppliedCaptionsForVid: String? = null
    private var autoAppliedQualityForVid: String? = null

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

    fun setRelatedVideoLookup(lookup: suspend (String) -> List<VideoItem>) {
        relatedVideoLookup = lookup
    }

    fun getOrCreateWebView(): WebView {
        webView?.let { return it }
        return createWebView().also { webView = it }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        return WebView(appContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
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

            if (supportsDocStart) {
                runCatching {
                    WebViewCompat.addDocumentStartJavaScript(
                        this,
                        HIDE_YOUTUBE_CHROME_SCRIPT,
                        setOf("https://www.youtube.com", "https://www.youtube-nocookie.com")
                    )
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null) {
                        customViewCallback = callback
                        _fullscreenView.value = view
                    }
                }

                override fun onHideCustomView() {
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
        _state.update {
            it.copy(
                currentVideo = video,
                queue = listOf(video),
                currentIndex = 0,
                errorMessage = null,
                isBuffering = true,
                isPlayerExpanded = expandPlayer,
                qualityMismatchHint = null,
                captionTracks = emptyList(),
                activeCaptionTrack = null,
                translationLanguages = emptyList(),
                activeTranslationLanguage = null,
                captionsAvailable = false,
                captionsEnabled = false
            )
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
                isPlayerExpanded = true,
                qualityMismatchHint = null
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
        var videoToLoad: VideoItem? = null
        var shouldPause = false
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
                videoToLoad = nextVideo
            } else if (nextVideo == null) {
                shouldPause = true
            }
            current.copy(queue = updated, currentIndex = newIndex, currentVideo = nextVideo)
        }
        if (videoToLoad != null) {
            loadIntoPlayer(videoToLoad!!)
        } else if (shouldPause) {
            pause()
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
            it.copy(
                currentVideo = target,
                currentIndex = index,
                errorMessage = null,
                isBuffering = true,
                qualityMismatchHint = null
            )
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
        qualityVerifyJob?.cancel()
        _state.update {
            it.copy(
                currentVideo = null,
                isPlaying = false,
                isBuffering = false,
                positionSeconds = 0,
                durationSeconds = 0,
                isPlayerExpanded = false,
                sleepTimerMinutesRemaining = 0,
                sleepEndOfVideo = false,
                errorMessage = null,
                qualityMismatchHint = null
            )
        }
    }

    fun play() {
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

    fun setLoopVideo(enabled: Boolean) {
        _state.update { it.copy(loopVideo = enabled) }
    }

    fun setQuality(levelCode: String) {
        val normalized = levelCode.trim().ifEmpty { "auto" }
        preferences.preferredQuality = normalized
        qualityVerifyJob?.cancel()
        _state.update {
            it.copy(
                preferredQualityCode = normalized,
                qualityMismatchHint = null
            )
        }
        if (normalized == "auto") {
            evalJs("if (window.ntPlayer && window.ntPlayer.setPlaybackQualityRange) window.ntPlayer.setPlaybackQualityRange('default', 'highres');")
            return
        }
        evalJs("if (window.ntPlayer && window.ntPlayer.setPlaybackQualityRange) window.ntPlayer.setPlaybackQualityRange('$normalized', '$normalized');")
        val vid = _state.value.currentVideo?.vid ?: return
        qualityVerifyJob = scope.launch {
            delay(1500L)
            val currentState = _state.value
            if (currentState.currentVideo?.vid != vid || currentState.preferredQualityCode != normalized) return@launch
            if (!currentState.currentQualityCode.equals(normalized, ignoreCase = true)) {
                val curSec = currentState.positionSeconds
                evalJs("if (window.ntReloadWithQuality) window.ntReloadWithQuality('$vid', $curSec, '$normalized', ${currentState.playbackSpeed});")
                delay(2000L)
                val afterReload = _state.value
                if (afterReload.currentVideo?.vid == vid &&
                    afterReload.preferredQualityCode == normalized &&
                    !afterReload.currentQualityCode.equals(normalized, ignoreCase = true) &&
                    afterReload.qualityLabel.isNotBlank()
                ) {
                    _state.update {
                        it.copy(qualityMismatchHint = "YouTube chose ${afterReload.qualityLabel} for this video")
                    }
                }
            }
        }
    }

    fun toggleCaptions() {
        val current = _state.value
        if (current.captionTracks.isEmpty()) return
        if (current.captionsEnabled) {
            selectCaptionTrack(null)
        } else {
            val saved = PlayerTrackModels.selectBestCaptionTrack(
                current.captionTracks,
                preferences.preferredCaptionLanguage
            )
            val target = saved ?: current.captionTracks.first()
            selectCaptionTrack(target)
        }
    }

    fun selectCaptionTrack(track: CaptionTrack?) {
        if (track == null) {
            preferences.preferredCaptionLanguage = ""
            _state.update {
                it.copy(
                    captionsEnabled = false,
                    activeCaptionTrack = null,
                    activeTranslationLanguage = null
                )
            }
            evalJs("if (window.ntSelectCaptionTrack) window.ntSelectCaptionTrack('');")
        } else {
            preferences.preferredCaptionLanguage = track.languageCode
            _state.update {
                it.copy(
                    captionsEnabled = true,
                    activeCaptionTrack = track,
                    activeTranslationLanguage = null
                )
            }
            val safeCode = JSONObject.quote(track.languageCode)
            evalJs("if (window.ntSelectCaptionTrack) window.ntSelectCaptionTrack($safeCode);")
            evalJs("if (window.ntSetCaptionFontSize) window.ntSetCaptionFontSize(${preferences.captionFontSize});")
        }
    }

    fun selectTranslationLanguage(lang: TranslationLanguage?) {
        if (lang == null) {
            _state.update { it.copy(activeTranslationLanguage = null) }
            evalJs("if (window.ntSetTranslationLanguage) window.ntSetTranslationLanguage('');")
        } else {
            _state.update { it.copy(activeTranslationLanguage = lang, captionsEnabled = true) }
            val safeCode = JSONObject.quote(lang.languageCode)
            evalJs("if (window.ntSetTranslationLanguage) window.ntSetTranslationLanguage($safeCode);")
        }
    }

    fun setCaptionFontSize(size: Int) {
        val clamped = size.coerceIn(-1, 3)
        preferences.captionFontSize = clamped
        _state.update { it.copy(captionFontSize = clamped) }
        evalJs("if (window.ntSetCaptionFontSize) window.ntSetCaptionFontSize($clamped);")
    }

    /**
     * @param minutes 0 = off, -1 = end of current video, >0 = countdown in minutes.
     */
    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes == 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = 0, sleepEndOfVideo = false) }
            return
        }
        if (minutes < 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = 0, sleepEndOfVideo = true) }
            return
        }
        _state.update { it.copy(sleepTimerMinutesRemaining = minutes, sleepEndOfVideo = false) }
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
        readyTimeoutJob?.cancel()
        qualityVerifyJob?.cancel()
        mediaSession.release()
        webView?.destroy()
        webView = null
    }

    private fun loadIntoPlayer(video: VideoItem) {
        readyTimeoutJob?.cancel()
        qualityVerifyJob?.cancel()
        autoAppliedCaptionsForVid = null
        autoAppliedQualityForVid = null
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
            val prefQual = preferences.preferredQuality
            if (usingFallback) {
                usingFallback = false
                playerReady = false
                pendingVid = video.vid
                pendingStartSeconds = startAt
                _state.update { it.copy(isUsingWebFallback = false) }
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
                evalJs("if (window.ntLoadVideo) window.ntLoadVideo('${video.vid}', $startAt, ${preferences.preferredSpeed}, '$prefQual');")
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

    private fun handleVideoEnded() {
        val current = _state.value
        if (current.sleepEndOfVideo) {
            _state.update { it.copy(isPlaying = false, isBuffering = false, sleepEndOfVideo = false) }
            updateMediaSessionPlaybackState(false)
            return
        }
        if (current.loopVideo) {
            seekTo(0)
            play()
            return
        }
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
        updateMediaSessionPlaybackState(false)
        val hasNextInQueue = current.currentIndex + 1 < current.queue.size ||
            current.repeatMode != RepeatMode.OFF
        if (hasNextInQueue && (preferences.autoplayNext || current.repeatMode != RepeatMode.OFF)) {
            next()
        } else if (preferences.autoplayNext && current.currentVideo != null) {
            val endedVid = current.currentVideo.vid
            val lookup = relatedVideoLookup ?: return
            scope.launch {
                val related = runCatching { lookup(endedVid) }.getOrDefault(emptyList())
                val first = related.firstOrNull { it.vid != endedVid } ?: return@launch
                if (_state.value.currentVideo?.vid == endedVid && !_state.value.isPlaying) {
                    playVideo(first, expandPlayer = _state.value.isPlayerExpanded)
                }
            }
        }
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
                    val prefQual = preferences.preferredQuality
                    evalJs("if (window.ntLoadVideo) window.ntLoadVideo('$vid', $start, ${_state.value.playbackSpeed}, '$prefQual');")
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
                        val vid = _state.value.currentVideo?.vid
                        if (vid != null && autoAppliedQualityForVid != vid) {
                            autoAppliedQualityForVid = vid
                            val prefQ = preferences.preferredQuality
                            if (prefQ != "auto") {
                                evalJs("if (window.ntPlayer && window.ntPlayer.setPlaybackQualityRange) window.ntPlayer.setPlaybackQualityRange('$prefQ', '$prefQ');")
                            }
                        }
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
                        handleVideoEnded()
                    }
                }
            }
        }

        @JavascriptInterface
        fun onProgress(
            currentSec: Int,
            durationSec: Int,
            buffered: Float,
            qualityRaw: String,
            availableQualitiesCsv: String,
            playbackRate: Float,
            availableRatesCsv: String
        ) {
            mainHandler.post {
                val vid = _state.value.currentVideo?.vid ?: return@post
                val mappedQuality = PlayerTrackModels.mapQualityLabel(qualityRaw)
                val parsedQualities = PlayerTrackModels.filterAvailableQualityLevels(
                    availableQualitiesCsv.split(",").filter { it.isNotBlank() }
                )
                val parsedRates = availableRatesCsv.split(",")
                    .mapNotNull { it.trim().toFloatOrNull() }
                val filteredSpeeds = PlayerTrackModels.filterSpeedOptions(parsedRates)

                _state.update {
                    it.copy(
                        positionSeconds = currentSec.coerceAtLeast(0),
                        durationSeconds = if (durationSec > 0) durationSec else it.durationSeconds,
                        bufferedFraction = buffered.coerceIn(0f, 1f),
                        currentQualityCode = qualityRaw.ifBlank { it.currentQualityCode },
                        qualityLabel = if (mappedQuality.isNotBlank()) mappedQuality else it.qualityLabel,
                        availableQualities = if (parsedQualities.isNotEmpty()) parsedQualities else it.availableQualities,
                        playbackSpeed = if (playbackRate > 0f) playbackRate else it.playbackSpeed,
                        availableSpeeds = filteredSpeeds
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
        fun onCaptionsMetadata(tracksJson: String, translationJson: String, activeCode: String) {
            mainHandler.post {
                val tracks = runCatching {
                    val arr = JSONArray(tracksJson)
                    (0 until arr.length()).mapNotNull { i ->
                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                        val code = obj.optString("languageCode")
                        if (code.isBlank()) return@mapNotNull null
                        val name = obj.optString("languageName")
                            .ifBlank { obj.optString("displayName") }
                            .ifBlank { code }
                        CaptionTrack(
                            languageCode = code,
                            displayName = name,
                            kind = obj.optString("kind")
                        )
                    }
                }.getOrDefault(emptyList())

                val translations = runCatching {
                    val arr = JSONArray(translationJson)
                    (0 until arr.length()).mapNotNull { i ->
                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                        val code = obj.optString("languageCode")
                        val name = obj.optString("languageName").ifBlank { code }
                        if (code.isBlank()) return@mapNotNull null
                        TranslationLanguage(code, name)
                    }
                }.getOrDefault(emptyList())

                val vid = _state.value.currentVideo?.vid
                if (vid != null && tracks.isNotEmpty() && autoAppliedCaptionsForVid != vid) {
                    autoAppliedCaptionsForVid = vid
                    val prefLang = preferences.preferredCaptionLanguage
                    val match = PlayerTrackModels.selectBestCaptionTrack(tracks, prefLang)
                    if (match != null) {
                        val safeCode = JSONObject.quote(match.languageCode)
                        evalJs("if (window.ntSelectCaptionTrack) window.ntSelectCaptionTrack($safeCode);")
                        evalJs("if (window.ntSetCaptionFontSize) window.ntSetCaptionFontSize(${preferences.captionFontSize});")
                        _state.update {
                            it.copy(
                                captionTracks = tracks,
                                captionsAvailable = true,
                                captionsEnabled = true,
                                activeCaptionTrack = match,
                                translationLanguages = translations
                            )
                        }
                        return@post
                    }
                }

                val active = tracks.firstOrNull { it.languageCode.equals(activeCode, ignoreCase = true) }
                _state.update {
                    it.copy(
                        captionTracks = tracks,
                        captionsAvailable = tracks.isNotEmpty(),
                        captionsEnabled = active != null,
                        activeCaptionTrack = active,
                        translationLanguages = if (translations.isNotEmpty()) translations else it.translationLanguages
                    )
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
        _state.update { it.copy(errorMessage = null, isBuffering = false, isUsingWebFallback = true) }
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
            #player { width:100%; height:100%; pointer-events:none; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ntPlayer = null;
            var progressTimer = null;
            var captionPollTimer = null;
            var ntActiveCaptionCode = '';
            function ntReportCaptions() {
              if (!ntPlayer || !ntPlayer.getOption) return;
              try {
                ntPlayer.loadModule('captions');
                var tracks = ntPlayer.getOption('captions', 'tracklist') || [];
                var langs = ntPlayer.getOption('captions', 'translationLanguages') || [];
                var curTrack = ntPlayer.getOption('captions', 'track') || {};
                var curCode = curTrack.languageCode || ntActiveCaptionCode || '';
                NerdPlayerBridge.onCaptionsMetadata(JSON.stringify(tracks), JSON.stringify(langs), curCode);
              } catch (_) {}
            }
            function ntStartCaptionPoll() {
              if (captionPollTimer) clearInterval(captionPollTimer);
              var ticks = 0;
              ntReportCaptions();
              captionPollTimer = setInterval(function() {
                ticks++;
                ntReportCaptions();
                if (ticks >= 6) {
                  clearInterval(captionPollTimer);
                  captionPollTimer = null;
                }
              }, 1000);
            }
            function onYouTubeIframeAPIReady() {
              ntPlayer = new YT.Player('player', {
                width: '100%',
                height: '100%',
                playerVars: {
                  playsinline: 1,
                  controls: 0,
                  fs: 0,
                  rel: 0,
                  modestbranding: 1,
                  iv_load_policy: 3,
                  disablekb: 1,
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
                          var buf = ntPlayer.getVideoLoadedFraction ? (ntPlayer.getVideoLoadedFraction() || 0) : 0;
                          var qual = ntPlayer.getPlaybackQuality ? (ntPlayer.getPlaybackQuality() || '') : '';
                          var quals = ntPlayer.getAvailableQualityLevels ? (ntPlayer.getAvailableQualityLevels() || []).join(',') : '';
                          var rate = ntPlayer.getPlaybackRate ? (ntPlayer.getPlaybackRate() || 1.0) : 1.0;
                          var rates = ntPlayer.getAvailablePlaybackRates ? (ntPlayer.getAvailablePlaybackRates() || []).join(',') : '';
                          NerdPlayerBridge.onProgress(cur, dur, buf, qual, quals, rate, rates);
                        }
                      }, 500);
                    }
                  },
                  onStateChange: function(e) {
                    NerdPlayerBridge.onStateChange(e.data);
                    if (e.data === 1) {
                      ntStartCaptionPoll();
                    }
                  },
                  onError: function(e) {
                    NerdPlayerBridge.onError(e.data);
                  }
                }
              });
            }
            window.ntLoadVideo = function(vid, startSec, speed, quality) {
              if (!ntPlayer) return;
              ntActiveCaptionCode = '';
              var opts = { videoId: vid, startSeconds: startSec || 0 };
              if (quality && quality !== 'auto') opts.suggestedQuality = quality;
              ntPlayer.loadVideoById(opts);
              if (speed && ntPlayer.setPlaybackRate) {
                setTimeout(function() { ntPlayer.setPlaybackRate(speed); }, 400);
              }
            };
            window.ntReloadWithQuality = function(vid, startSec, quality, speed) {
              if (!ntPlayer) return;
              ntPlayer.loadVideoById({ videoId: vid, startSeconds: startSec || 0, suggestedQuality: quality });
              if (speed && ntPlayer.setPlaybackRate) {
                setTimeout(function() { ntPlayer.setPlaybackRate(speed); }, 400);
              }
            };
            window.ntSelectCaptionTrack = function(langCode) {
              if (!ntPlayer || !ntPlayer.loadModule) return;
              try {
                ntPlayer.loadModule('captions');
                if (!langCode) {
                  ntActiveCaptionCode = '';
                  ntPlayer.setOption('captions', 'track', {});
                } else {
                  var tracks = ntPlayer.getOption('captions', 'tracklist') || [];
                  var match = tracks.find(function(t) { return t.languageCode === langCode; }) || { languageCode: langCode };
                  ntActiveCaptionCode = match.languageCode;
                  ntPlayer.setOption('captions', 'track', match);
                }
                ntReportCaptions();
              } catch (_) {}
            };
            window.ntSetTranslationLanguage = function(langCode) {
              if (!ntPlayer || !ntPlayer.setOption) return;
              try {
                ntPlayer.loadModule('captions');
                ntPlayer.setOption('captions', 'translationLanguage', langCode ? { languageCode: langCode } : {});
              } catch (_) {}
            };
            window.ntSetCaptionFontSize = function(size) {
              if (!ntPlayer || !ntPlayer.setOption) return;
              try {
                ntPlayer.setOption('captions', 'fontSize', size);
              } catch (_) {}
            };
          </script>
        </body>
        </html>
    """.trimIndent()

    private companion object {
        val HIDE_YOUTUBE_CHROME_SCRIPT = """
            (function() {
              if (window.__ntHideChromeInstalled) return;
              window.__ntHideChromeInstalled = true;
              var css = [
                '[class*="ytp-pause-overlay"]',
                '[class*="ytp-paused-overlay"]',
                '[class*="ytp-videowall-still"]',
                '[class*="ytp-chrome-top"]',
                '[class*="ytp-gradient-top"]',
                '[class*="ytp-title"]',
                '[class*="ytp-show-cards-title"]',
                '[class*="ytp-share-button"]',
                '[class*="ytp-ce-element"]',
                '[class*="ytp-ce-"]',
                '[class*="ytp-cards-teaser"]',
                '[class*="ytp-cards-button"]',
                '[class*="ytp-info-panel"]',
                '[class*="ytp-iv-video-content"]'
              ].join(',') + ' { display:none !important; opacity:0 !important; visibility:hidden !important; pointer-events:none !important; }';
              function inject() {
                var root = document.head || document.documentElement;
                if (!root || document.getElementById('nt-hide-yt-chrome')) return;
                var style = document.createElement('style');
                style.id = 'nt-hide-yt-chrome';
                style.textContent = css;
                root.appendChild(style);
              }
              inject();
              var obs = new MutationObserver(inject);
              obs.observe(document.documentElement || document, { childList: true, subtree: true });
            })();
        """.trimIndent()
    }
}
