package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.core.content.edit

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

/** Small on-device settings. Nothing here leaves the phone. */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("nerdtube_prefs", Context.MODE_PRIVATE)

    var middleFrameThumbnails: Boolean
        get() = prefs.getBoolean(KEY_MIDDLE_FRAME, false)
        set(value) { prefs.edit { putBoolean(KEY_MIDDLE_FRAME, value) } }

    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.storageKey))
        set(value) { prefs.edit { putString(KEY_THEME_MODE, value.storageKey) } }

    var apiBaseUrl: String
        get() = prefs.getString(KEY_API_BASE_URL, DEFAULT_API_BASE_URL).orEmpty().ifBlank { DEFAULT_API_BASE_URL }
        set(value) {
            val cleaned = value.trim().trimEnd('/')
            prefs.edit {
                if (cleaned.isEmpty()) remove(KEY_API_BASE_URL)
                else putString(KEY_API_BASE_URL, cleaned)
            }
        }

    companion object {
        // Default points to host loopback for Android emulator / local Docker testing;
        // users can configure any HTTPS NerdTube API URL in Settings.
        const val DEFAULT_API_BASE_URL = "http://10.0.2.2:8000"
        private const val KEY_MIDDLE_FRAME = "middle_frame_thumbnails"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_API_BASE_URL = "api_base_url"
    }
}
