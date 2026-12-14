package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.player.CaptionTrack
import com.bootscreen.nerdtube.player.PlayerTrackModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerTrackModelsTest {

    @Test
    fun `mapQualityLabel maps YouTube codes to readable resolutions`() {
        assertEquals("4K", PlayerTrackModels.mapQualityLabel("highres"))
        assertEquals("2160p", PlayerTrackModels.mapQualityLabel("hd2160"))
        assertEquals("1440p", PlayerTrackModels.mapQualityLabel("hd1440"))
        assertEquals("1080p", PlayerTrackModels.mapQualityLabel("hd1080"))
        assertEquals("720p", PlayerTrackModels.mapQualityLabel("hd720"))
        assertEquals("480p", PlayerTrackModels.mapQualityLabel("large"))
        assertEquals("360p", PlayerTrackModels.mapQualityLabel("medium"))
        assertEquals("240p", PlayerTrackModels.mapQualityLabel("small"))
        assertEquals("144p", PlayerTrackModels.mapQualityLabel("tiny"))
        assertEquals("Auto", PlayerTrackModels.mapQualityLabel("auto"))
        assertEquals("Auto", PlayerTrackModels.mapQualityLabel(""))
    }

    @Test
    fun `filterAvailableQualityLevels drops auto, unknown, and duplicates`() {
        val raw = listOf("hd1080", "hd720", "auto", "unknown", "large", "hd720", "")
        assertEquals(
            listOf("hd1080", "hd720", "large"),
            PlayerTrackModels.filterAvailableQualityLevels(raw)
        )
    }

    @Test
    fun `captionTrack label appends auto-generated for asr kind`() {
        val asr = CaptionTrack("en", "English", "asr")
        val manual = CaptionTrack("es", "Spanish", "")
        assertEquals("English (auto-generated)", asr.label)
        assertEquals("Spanish", manual.label)
    }

    @Test
    fun `selectBestCaptionTrack matches exact code then base language then null`() {
        val tracks = listOf(
            CaptionTrack("es", "Spanish"),
            CaptionTrack("en-GB", "English (UK)"),
            CaptionTrack("fr", "French")
        )
        assertEquals("fr", PlayerTrackModels.selectBestCaptionTrack(tracks, "fr")?.languageCode)
        assertEquals("en-GB", PlayerTrackModels.selectBestCaptionTrack(tracks, "en-US")?.languageCode)
        assertEquals("en-GB", PlayerTrackModels.selectBestCaptionTrack(tracks, "en")?.languageCode)
        assertNull(PlayerTrackModels.selectBestCaptionTrack(tracks, "de"))
        assertNull(PlayerTrackModels.selectBestCaptionTrack(tracks, ""))
    }

    @Test
    fun `filterSpeedOptions intersects with available rates`() {
        val available = listOf(0.5f, 1.0f, 1.5f, 2.0f)
        assertEquals(
            listOf(0.5f, 1.0f, 1.5f, 2.0f),
            PlayerTrackModels.filterSpeedOptions(available)
        )
        assertEquals(
            PlayerTrackModels.ALL_SPEED_OPTIONS,
            PlayerTrackModels.filterSpeedOptions(emptyList())
        )
    }
}
