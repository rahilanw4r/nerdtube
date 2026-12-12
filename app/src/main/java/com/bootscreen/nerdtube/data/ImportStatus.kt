package com.bootscreen.nerdtube.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileNotFoundException

/** Where the first-launch catalogue import currently stands. */
sealed interface ImportState {
    data object Checking : ImportState
    data class Importing(val step: String) : ImportState
    data object Ready : ImportState
    data class Failed(val message: String) : ImportState
}

object ImportStatus {
    private val mutableState = MutableStateFlow<ImportState>(ImportState.Checking)
    val state: StateFlow<ImportState> = mutableState.asStateFlow()

    fun set(state: ImportState) {
        mutableState.value = state
    }
}

/** Turns an import failure into a message a person can act on. */
fun describeImportError(error: Throwable): String = when {
    error is FileNotFoundException ->
        "The catalogue data file is missing from this build. Install the APK produced by GitHub Actions, " +
            "or add hackertube-data.zip to app/src/main/assets and rebuild."
    error.message.isNullOrBlank() -> "The catalogue could not be imported (${error::class.java.simpleName})."
    else -> "The catalogue could not be imported: ${error.message}"
}
