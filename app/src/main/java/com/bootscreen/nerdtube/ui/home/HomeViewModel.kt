package com.bootscreen.nerdtube.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.HomeShelves
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: CatalogueRepository) : ViewModel() {
    var shelves by mutableStateOf(HomeShelves())
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null

    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            error = null
            try {
                val loaded = repository.homeShelves()
                ensureActive()
                shelves = loaded
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                ensureActive()
                error = err.message ?: "Unable to reach the NerdTube catalogue server."
            } finally {
                loading = false
            }
        }
    }

    companion object {
        fun factory(repository: CatalogueRepository) = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
