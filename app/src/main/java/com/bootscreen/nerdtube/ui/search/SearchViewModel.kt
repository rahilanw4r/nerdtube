package com.bootscreen.nerdtube.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.SearchQueryBuilder
import com.bootscreen.nerdtube.data.VideoEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class SearchViewModel(private val repository: CatalogueRepository) : ViewModel() {
    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<VideoEntity>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var searched by mutableStateOf(false)
        private set

    private var job: Job? = null

    fun onQueryChange(value: String) {
        query = value
        job?.cancel()
        if (SearchQueryBuilder.build(value).isBlank()) {
            results = emptyList()
            loading = false
            searched = false
            return
        }
        loading = true
        job = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            val found = runCatching { repository.search(value) }.getOrDefault(emptyList())
            ensureActive()
            results = found
            loading = false
            searched = true
        }
    }

    companion object {
        private const val DEBOUNCE_MILLIS = 220L

        fun factory(repository: CatalogueRepository) = viewModelFactory {
            initializer { SearchViewModel(repository) }
        }
    }
}
