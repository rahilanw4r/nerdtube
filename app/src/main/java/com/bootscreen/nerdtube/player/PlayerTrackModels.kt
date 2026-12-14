package com.bootscreen.nerdtube.player

data class CaptionTrack(
    val languageCode: String,
    val displayName: String,
    val kind: String = ""
) {
    val label: String
        get() = if (kind.equals("asr", ignoreCase = true) &&
            !displayName.contains("auto-generated", ignoreCase = true)
        ) {
            "$displayName (auto-generated)"
        } else {
            displayName
        }
}

data class TranslationLanguage(
    val languageCode: String,
    val languageName: String
)

object PlayerTrackModels {

    val ALL_SPEED_OPTIONS: List<Float> = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    fun mapQualityLabel(raw: String): String = when (raw.trim().lowercase()) {
        "highres" -> "4K"
        "hd2160" -> "2160p"
        "hd1440" -> "1440p"
        "hd1080" -> "1080p"
        "hd720" -> "720p"
        "large" -> "480p"
        "medium" -> "360p"
        "small" -> "240p"
        "tiny" -> "144p"
        "auto", "default", "unknown", "" -> "Auto"
        else -> raw.trim()
    }

    fun filterAvailableQualityLevels(rawLevels: List<String>): List<String> =
        rawLevels
            .map { it.trim() }
            .filter { level ->
                val lower = level.lowercase()
                lower.isNotEmpty() && lower != "auto" && lower != "default" && lower != "unknown"
            }
            .distinct()

    fun selectBestCaptionTrack(
        tracks: List<CaptionTrack>,
        preferredCode: String
    ): CaptionTrack? {
        val code = preferredCode.trim()
        if (code.isEmpty() || tracks.isEmpty()) return null
        tracks.firstOrNull { it.languageCode.equals(code, ignoreCase = true) }?.let { return it }
        val base = code.substringBefore('-').lowercase()
        tracks.firstOrNull {
            it.languageCode.substringBefore('-').equals(base, ignoreCase = true)
        }?.let { return it }
        return null
    }

    fun filterSpeedOptions(availableRates: List<Float>): List<Float> {
        if (availableRates.isEmpty()) return ALL_SPEED_OPTIONS
        val matched = ALL_SPEED_OPTIONS.filter { opt ->
            availableRates.any { kotlin.math.abs(it - opt) < 0.01f }
        }
        return matched.ifEmpty { ALL_SPEED_OPTIONS }
    }
}
