package com.bootscreen.nerdtube.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.TopicCount
import com.bootscreen.nerdtube.data.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

enum class HomeFeedFilter(val label: String, val sort: String = "", val area: String = "") {
    ALL("All"),
    POPULAR("Most discussed", sort = "hn"),
    RECENT("Recently discussed", sort = "recent")
}

class HomeViewModel(private val repository: CatalogueRepository) : ViewModel() {
    var videos by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var topics by mutableStateOf<List<TopicCount>>(emptyList())
        private set
    var selectedChip by mutableStateOf("all")
        private set
    var loading by mutableStateOf(true)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var currentSort = ""
    private var currentArea = ""
    private var job: Job? = null

    init {
        loadTopics()
        loadFeed(reset = true)
    }

    private fun loadTopics() {
        viewModelScope.launch {
            runCatching { repository.categories() }.onSuccess {
                topics = it.topics
            }
        }
    }

    fun selectPreset(preset: HomeFeedFilter) {
        val key = "preset:${preset.name}"
        if (selectedChip == key) return
        selectedChip = key
        currentSort = preset.sort
        currentArea = preset.area
        loadFeed(reset = true)
    }

    fun selectTopic(topic: TopicCount) {
        val key = "topic:${topic.id}"
        if (selectedChip == key) {
            selectPreset(HomeFeedFilter.ALL)
            return
        }
        selectedChip = key
        currentSort = ""
        currentArea = topic.id
        loadFeed(reset = true)
    }

    fun refresh() {
        if (topics.isEmpty()) loadTopics()
        loadFeed(reset = true)
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        val offset = videos.size
        job = viewModelScope.launch {
            try {
                val page = if (currentSort.isBlank() && currentArea.isBlank()) {
                    repository.home(limit = PAGE_SIZE, offset = offset)
                } else repository.browse(
                    sort = currentSort,
                    area = currentArea,
                    limit = PAGE_SIZE,
                    offset = offset
                )
                ensureActive()
                videos = (videos + page.items).distinctBy { it.vid }
                hasMore = page.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            } finally {
                loadingMore = false
            }
        }
    }

    private fun loadFeed(reset: Boolean) {
        job?.cancel()
        job = viewModelScope.launch {
            if (reset) {
                loading = true
                loadingMore = false
            }
            error = null
            try {
                val page = if (currentSort.isBlank() && currentArea.isBlank()) {
                    repository.home(limit = PAGE_SIZE, offset = 0)
                } else {
                    repository.browse(
                        sort = currentSort,
                        area = currentArea,
                        limit = PAGE_SIZE,
                        offset = 0
                    )
                }
                ensureActive()
                videos = page.items
                hasMore = page.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                ensureActive()
                if (videos.isEmpty()) {
                    error = err.message ?: "Unable to load videos."
                }
            } finally {
                loading = false
            }
        }
    }

    companion object {
        private const val PAGE_SIZE = 20

        fun factory(repository: CatalogueRepository) = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
