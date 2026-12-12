package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.SearchSql
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSqlTest {
    @Test fun everyPlaceholderHasAnArgument() {
        val statement = SearchSql.build("\"kotlin\"*", limit = 60, offset = 0)
        assertEquals(statement.sql.count { it == '?' }, statement.args.size)
    }

    @Test fun userTextIsOnlyEverBoundNeverInlined() {
        val hostile = "\"x\"*'; DROP TABLE videos; --"
        val statement = SearchSql.build(hostile, limit = 10, offset = 20)
        assertFalse(statement.sql.contains("DROP TABLE"))
        assertEquals(hostile, statement.args[0])
        assertEquals(hostile, statement.args[1])
        assertEquals(10, statement.args[2])
        assertEquals(20, statement.args[3])
    }

    @Test fun excludesNewsAndOrdersDeterministically() {
        val sql = SearchSql.build("\"a\"*", 5, 0).sql
        assertTrue(sql.contains("shelfLife != 'news'"))
        assertTrue(sql.contains("videos.vid"))
        assertTrue(sql.contains("LIMIT ? OFFSET ?"))
    }
}
