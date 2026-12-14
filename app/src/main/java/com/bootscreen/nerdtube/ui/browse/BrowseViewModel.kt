package com.bootscreen.nerdtube.ui.browse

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

class BrowseViewModel(private val repository: CatalogueRepository) : ViewModel() {
    var types by mutableStateOf<List<String>>(emptyList())
        private set
    var topics by mutableStateOf<List<TopicCount>>(emptyList())
        private set
    var type by mutableStateOf("")
        private set
    var topicName by mutableStateOf("")
        private set
    var sort by mutableStateOf("recommended")
        private set
    var videos by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var job: Job? = null

    init {
        loadCategories()
        reload()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            runCatching { repository.categories() }.onSuccess { categories ->
                types = categories.contentTypes
                topics = categories.topics
            }
        }
    }

    fun selectType(value: String) {
        type = if (type == value) "" else value
        reload()
    }

    fun selectTopic(name: String) {
        topicName = if (topicName == name) "" else name
        reload()
    }

    fun selectSort(value: String) {
        sort = value
        reload()
    }

    fun clearFilters() {
        type = ""
        topicName = ""
        sort = "recommended"
        reload()
    }

    fun retry() {
        if (types.isEmpty() && topics.isEmpty()) loadCategories()
        reload()
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        val offset = videos.size
        job = viewModelScope.launch {
            try {
                val page = repository.browse(type, topicName, sort, PAGE_SIZE, offset)
                ensureActive()
                videos = (videos + page.items).distinctBy { it.vid }
                hasMore = page.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                ensureActive()
                error = err.message ?: "Failed to load more videos."
            } finally {
                loadingMore = false
            }
        }
    }

    private fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            loadingMore = false
            error = null
            try {
                val page = repository.browse(type, topicName, sort, PAGE_SIZE, 0)
                ensureActive()
                videos = page.items
                hasMore = page.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                ensureActive()
                videos = emptyList()
                hasMore = false
                error = err.message ?: "Unable to load videos."
            } finally {
                loading = false
            }
        }
    }

    companion object {
        private const val PAGE_SIZE = 30

        fun factory(repository: CatalogueRepository) = viewModelFactory {
            initializer { BrowseViewModel(repository) }
        }
    }
}
