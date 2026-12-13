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

    var compactFeed: Boolean
        get() = prefs.getBoolean(KEY_COMPACT_FEED, false)
        set(value) { prefs.edit { putBoolean(KEY_COMPACT_FEED, value) } }

    var autoplay: Boolean
        get() = prefs.getBoolean(KEY_AUTOPLAY, true)
        set(value) { prefs.edit { putBoolean(KEY_AUTOPLAY, value) } }

    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.storageKey))
        set(value) { prefs.edit { putString(KEY_THEME_MODE, value.storageKey) } }

    private companion object {
        const val KEY_MIDDLE_FRAME = "middle_frame_thumbnails"
        const val KEY_COMPACT_FEED = "compact_feed"
        const val KEY_AUTOPLAY = "autoplay"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
