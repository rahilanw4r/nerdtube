package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.LibraryEntryEntity
import com.bootscreen.nerdtube.data.formatDuration
import com.bootscreen.nerdtube.data.formatPublishedYear
import com.bootscreen.nerdtube.data.formatViews
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineCatalogueTest {
    @Test
    fun libraryEntryMapsToVideoItemAndProgress() {
        val entry = LibraryEntryEntity(
            vid = "dQw4w9WgXcQ",
            title = "Systems Talk",
            channel = "TechConf",
            primaryTopic = "Systems",
            contentType = "talk",
            durationSeconds = 1000,
            views = 125_000L,
            published = "2023-04-12T00:00:00Z",
            hnRecommenders = 12,
            hnMentions = 25,
            likedAt = 1000L,
            positionSeconds = 250
        )
        val item = entry.toVideoItem()
        assertEquals("dQw4w9WgXcQ", item.vid)
        assertEquals("Systems Talk", item.title)
        assertEquals("TechConf", item.channel)
        assertEquals("Systems", item.primaryTopic)
        assertEquals(1000, item.durationSeconds)
        assertEquals(0.25f, entry.progressFraction, 0.001f)
    }

    @Test
    fun formattingHelpersProduceCleanLabels() {
        assertEquals("9:52", formatDuration(592))
        assertEquals("1:02:03", formatDuration(3723))
        assertEquals("", formatDuration(0))
        assertEquals("1.5M views", formatViews(1_500_000L))
        assertEquals("42K views", formatViews(42_100L))
        assertEquals("2023", formatPublishedYear("2023-04-12T00:00:00Z"))
        assertEquals("", formatPublishedYear(""))
    }
}
