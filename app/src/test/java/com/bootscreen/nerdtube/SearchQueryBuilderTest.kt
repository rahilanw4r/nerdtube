package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.SearchQueryBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchQueryBuilderTest {
    @Test fun createsAndPrefixTerms() {
        assertEquals("\"machine\"* AND \"learning\"*", SearchQueryBuilder.build("machine learning"))
    }
    @Test fun removesFtsOperatorsAndPunctuation() {
        assertEquals("\"sqlite\"* AND \"fts5\"*", SearchQueryBuilder.build("sqlite OR *fts5*"))
    }
    @Test fun removesDuplicatesAndHandlesEmptyInput() {
        assertEquals("\"android\"*", SearchQueryBuilder.build("Android android"))
        assertEquals("", SearchQueryBuilder.build("... +++"))
    }
}
