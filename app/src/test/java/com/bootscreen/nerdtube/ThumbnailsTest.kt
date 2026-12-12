package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.thumbnailUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailsTest {
    @Test fun defaultsToTheUploaderThumbnail() {
        assertEquals("https://i.ytimg.com/vi/abc123/hqdefault.jpg", thumbnailUrl("abc123", middleFrame = false))
    }

    @Test fun canUseAFrameFromTheMiddleOfTheVideo() {
        assertEquals("https://i.ytimg.com/vi/abc123/hq2.jpg", thumbnailUrl("abc123", middleFrame = true))
    }
}
