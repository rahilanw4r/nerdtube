package com.bootscreen.nerdtube.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Runs the catalogue import in a process-wide scope so rotating the screen or
 * leaving the app mid-import neither cancels it nor leaves the UI stuck.
 */
object ImportRunner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    @Synchronized
    fun start(context: Context) {
        if (job?.isActive == true) return
        if (ImportStatus.state.value is ImportState.Ready) return
        ImportStatus.set(ImportState.Checking)
        val appContext = context.applicationContext
        job = scope.launch {
            try {
                val importer = DatasetImporter(appContext, DatabaseProvider.get(appContext))
                importer.importIfNeeded { step -> ImportStatus.set(ImportState.Importing(step)) }
                ImportStatus.set(ImportState.Ready)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("NerdTube", "Dataset import failed", error)
                ImportStatus.set(ImportState.Failed(describeImportError(error)))
            }
        }
    }
}
