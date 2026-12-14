package com.bootscreen.nerdtube.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class SearchViewModel(private val repository: CatalogueRepository) : ViewModel() {
    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var searched by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var job: Job? = null

    fun onQueryChange(value: String) {
        query = value
        job?.cancel()
        error = null
        hasMore = false
        loadingMore = false
        if (value.trim().isEmpty()) {
            results = emptyList()
            loading = false
            searched = false
            return
        }
        loading = true
        job = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            try {
                val page = repository.search(value, limit = PAGE_SIZE, offset = 0)
                ensureActive()
                results = page.items
                hasMore = page.hasMore
                searched = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                ensureActive()
                results = emptyList()
                hasMore = false
                searched = true
                error = err.message ?: "Search request failed."
            } finally {
                loading = false
            }
        }
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore || query.trim().isEmpty()) return
        loadingMore = true
        val offset = results.size
        job = viewModelScope.launch {
            try {
                val page = repository.search(query, limit = PAGE_SIZE, offset = offset)
                ensureActive()
                results = (results + page.items).distinctBy { it.vid }
                hasMore = page.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            } finally {
                loadingMore = false
            }
        }
    }

    companion object {
        private const val DEBOUNCE_MILLIS = 260L
        private const val PAGE_SIZE = 30

        fun factory(repository: CatalogueRepository) = viewModelFactory {
            initializer { SearchViewModel(repository) }
        }
    }
}
