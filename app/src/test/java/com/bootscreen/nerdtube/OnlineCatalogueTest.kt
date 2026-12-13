package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.LibraryEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineCatalogueTest {
    @Test
    fun libraryEntryMapsToVideoItem() {
        val entry = LibraryEntryEntity(
            vid = "dQw4w9WgXcQ",
            title = "Systems Talk",
            channel = "TechConf",
            primaryTopic = "Systems",
            contentType = "talk",
            hnRecommenders = 12,
            hnMentions = 25,
            likedAt = 1000L
        )
        val item = entry.toVideoItem()
        assertEquals("dQw4w9WgXcQ", item.vid)
        assertEquals("Systems Talk", item.title)
        assertEquals("TechConf", item.channel)
        assertEquals("Systems", item.primaryTopic)
        assertEquals("talk", item.contentType)
        assertEquals(12, item.hnRecommenders)
        assertEquals(25, item.hnMentions)
    }
}
