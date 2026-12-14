package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.core.content.edit

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

/** On-device user preferences. Nothing leaves the device. */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("nerdtube_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.storageKey))
        set(value) { prefs.edit { putString(KEY_THEME_MODE, value.storageKey) } }

    var dynamicColors: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLORS, false)
        set(value) { prefs.edit { putBoolean(KEY_DYNAMIC_COLORS, value) } }

    var compactFeed: Boolean
        get() = prefs.getBoolean(KEY_COMPACT_FEED, false)
        set(value) { prefs.edit { putBoolean(KEY_COMPACT_FEED, value) } }

    var middleFrameThumbnails: Boolean
        get() = prefs.getBoolean(KEY_MIDDLE_FRAME, false)
        set(value) { prefs.edit { putBoolean(KEY_MIDDLE_FRAME, value) } }

    var autoplayNext: Boolean
        get() = prefs.getBoolean(KEY_AUTOPLAY_NEXT, true)
        set(value) { prefs.edit { putBoolean(KEY_AUTOPLAY_NEXT, value) } }

    var rememberPosition: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_POSITION, true)
        set(value) { prefs.edit { putBoolean(KEY_REMEMBER_POSITION, value) } }

    var preferredSpeed: Float
        get() = prefs.getFloat(KEY_PREFERRED_SPEED, 1.0f)
        set(value) { prefs.edit { putFloat(KEY_PREFERRED_SPEED, value) } }

    var preferredQuality: String
        get() = prefs.getString(KEY_PREFERRED_QUALITY, "auto") ?: "auto"
        set(value) { prefs.edit { putString(KEY_PREFERRED_QUALITY, value) } }

    var preferredCaptionLanguage: String
        get() = prefs.getString(KEY_PREFERRED_CAPTION_LANG, "") ?: ""
        set(value) { prefs.edit { putString(KEY_PREFERRED_CAPTION_LANG, value) } }

    var captionFontSize: Int
        get() = prefs.getInt(KEY_CAPTION_FONT_SIZE, 0)
        set(value) { prefs.edit { putInt(KEY_CAPTION_FONT_SIZE, value.coerceIn(-1, 3)) } }

    var seekIntervalSeconds: Int
        get() = prefs.getInt(KEY_SEEK_INTERVAL, 10)
        set(value) { prefs.edit { putInt(KEY_SEEK_INTERVAL, value) } }

    var keepScreenOn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) { prefs.edit { putBoolean(KEY_KEEP_SCREEN_ON, value) } }

    var pipEnabled: Boolean
        get() = prefs.getBoolean(KEY_PIP_ENABLED, true)
        set(value) { prefs.edit { putBoolean(KEY_PIP_ENABLED, value) } }

    var pauseWatchHistory: Boolean
        get() = prefs.getBoolean(KEY_PAUSE_WATCH_HISTORY, false)
        set(value) { prefs.edit { putBoolean(KEY_PAUSE_WATCH_HISTORY, value) } }

    var pauseSearchHistory: Boolean
        get() = prefs.getBoolean(KEY_PAUSE_SEARCH_HISTORY, false)
        set(value) { prefs.edit { putBoolean(KEY_PAUSE_SEARCH_HISTORY, value) } }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_DYNAMIC_COLORS = "dynamic_colors"
        const val KEY_COMPACT_FEED = "compact_feed"
        const val KEY_MIDDLE_FRAME = "middle_frame_thumbnails"
        const val KEY_AUTOPLAY_NEXT = "autoplay_next"
        const val KEY_REMEMBER_POSITION = "remember_position"
        const val KEY_PREFERRED_SPEED = "preferred_speed"
        const val KEY_PREFERRED_QUALITY = "preferred_quality"
        const val KEY_PREFERRED_CAPTION_LANG = "preferred_caption_language"
        const val KEY_CAPTION_FONT_SIZE = "caption_font_size"
        const val KEY_SEEK_INTERVAL = "seek_interval_seconds"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_PIP_ENABLED = "pip_enabled"
        const val KEY_PAUSE_WATCH_HISTORY = "pause_watch_history"
        const val KEY_PAUSE_SEARCH_HISTORY = "pause_search_history"
    }
}
