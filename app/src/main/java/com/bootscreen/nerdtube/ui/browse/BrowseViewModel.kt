package com.bootscreen.nerdtube.ui.browse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.VideoEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class BrowseViewModel(private val repository: CatalogueRepository) : ViewModel() {
    var types by mutableStateOf<List<String>>(emptyList())
        private set
    var topics by mutableStateOf<List<String>>(emptyList())
        private set
    var type by mutableStateOf("")
        private set
    var topic by mutableStateOf("")
        private set
    var sort by mutableStateOf("score")
        private set
    var videos by mutableStateOf<List<VideoEntity>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set

    private var job: Job? = null

    init {
        viewModelScope.launch {
            types = repository.contentTypes()
            topics = repository.popularTopics()
        }
        reload()
    }

    /** Selecting the active value again clears it; an empty value means "All". */
    fun selectType(value: String) {
        type = if (type == value) "" else value
        reload()
    }

    fun selectTopic(value: String) {
        topic = if (topic == value) "" else value
        reload()
    }

    fun selectSort(value: String) {
        sort = value
        reload()
    }

    fun clearFilters() {
        type = ""
        topic = ""
        sort = "score"
        reload()
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        val offset = videos.size
        job = viewModelScope.launch {
            val page = runCatching { repository.browse(type, topic, sort, PAGE_SIZE + 1, offset) }.getOrDefault(emptyList())
            ensureActive()
            videos = (videos + page.take(PAGE_SIZE)).distinctBy { it.vid }
            hasMore = page.size > PAGE_SIZE
            loadingMore = false
        }
    }

    private fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            loadingMore = false
            val page = runCatching { repository.browse(type, topic, sort, PAGE_SIZE + 1, 0) }.getOrDefault(emptyList())
            ensureActive()
            videos = page.take(PAGE_SIZE)
            hasMore = page.size > PAGE_SIZE
            loading = false
        }
    }

    companion object {
        private const val PAGE_SIZE = 30

        fun factory(repository: CatalogueRepository) = viewModelFactory {
            initializer { BrowseViewModel(repository) }
        }
    }
}
