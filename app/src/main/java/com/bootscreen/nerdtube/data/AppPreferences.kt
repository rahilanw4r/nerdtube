package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.core.content.edit

/** Small on-device settings. Nothing here leaves the phone. */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("nerdtube_prefs", Context.MODE_PRIVATE)

    var middleFrameThumbnails: Boolean
        get() = prefs.getBoolean(KEY_MIDDLE_FRAME, false)
        set(value) { prefs.edit { putBoolean(KEY_MIDDLE_FRAME, value) } }

    private companion object {
        const val KEY_MIDDLE_FRAME = "middle_frame_thumbnails"
    }
}
