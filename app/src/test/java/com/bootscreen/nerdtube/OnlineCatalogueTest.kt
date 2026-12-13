package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.LibraryEntryEntity
import com.bootscreen.nerdtube.data.NerdTubeApiClient
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineCatalogueTest {
    @Test
    fun normalizeBaseUrlTrimsSlashesAndDefaultsToHttps() {
        assertEquals("https://api.nerdtube.app", NerdTubeApiClient.normalizeBaseUrl("api.nerdtube.app/"))
        assertEquals("http://10.0.2.2:8000", NerdTubeApiClient.normalizeBaseUrl("  http://10.0.2.2:8000///  "))
        assertEquals("https://example.com", NerdTubeApiClient.normalizeBaseUrl("https://example.com/"))
    }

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
