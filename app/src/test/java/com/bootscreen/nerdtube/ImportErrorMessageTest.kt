package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.describeImportError
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException

class ImportErrorMessageTest {
    @Test fun missingAssetExplainsHowToFixIt() {
        val message = describeImportError(FileNotFoundException("hackertube-data.zip"))
        assertTrue(message.contains("missing"))
        assertTrue(message.contains("hackertube-data.zip"))
    }

    @Test fun otherErrorsIncludeTheirMessage() {
        val message = describeImportError(IllegalStateException("bad row"))
        assertTrue(message.contains("bad row"))
    }

    @Test fun errorsWithoutMessageStillProduceText() {
        val message = describeImportError(IllegalStateException())
        assertTrue(message.contains("IllegalStateException"))
    }
}
