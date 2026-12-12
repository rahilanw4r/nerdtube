package com.bootscreen.nerdtube

import com.bootscreen.nerdtube.data.DatasetRecordParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatasetRecordParserTest {
    private val json = Json

    @Test fun parsesVideoFieldsAndNestedHnMetrics() {
        val record = json.parseToJsonElement(
            """{"vid":"fNk_zzaMoSs","url":"https://www.youtube.com/watch?v=fNk_zzaMoSs","title":"Vectors","channel":"3Blue1Brown","summary":"An introduction","why_hn":"Builds intuition","content_type":"course","level":"intro","shelf_life":"evergreen","primary_topic":"linear algebra","tags":["vectors","math"],"categories":[{"id":"pure-mathematics","name":"Pure mathematics","area":"math-theory","area_name":"Mathematics & Theoretical CS"}],"quote":{"text":"A useful introduction","hn_comment_id":18679785,"year":"2018"},"hn":{"mentions":20,"recommenders":17,"rec_months":18,"strong_recs":14,"stances":{"rec":5,"strong_rec":14,"reference":1},"first_year":2018,"last_year":2026},"score":25.0}"""
        ).jsonObject
        val video = DatasetRecordParser.video(record)
        assertEquals("fNk_zzaMoSs", video.vid)
        assertEquals("evergreen", video.shelfLife)
        assertEquals(17, video.hnRecommenders)
        assertEquals(25.0, video.score, 0.0)
        assertEquals("18679785", video.quoteHnCommentId.toString())
        assertTrue(video.categoriesJson.contains("pure-mathematics"))
    }

    @Test fun keepsNonRecommendationStancesDistinct() {
        val mention = DatasetRecordParser.mention(json.parseToJsonElement(
            """{"hn_comment_id":18679785,"hn_url":"https://news.ycombinator.com/item?id=18679785","vid":"fNk_zzaMoSs","author":"nicebill8","month":"2018-12","story_title":"Linear algebra","stance":"strong_rec","why":"Clear introduction","quote":"welcoming and informative","text":"A useful video: [VIDEO]"}"""
        ).jsonObject)
        assertEquals("strong_rec", mention.stance)
        assertEquals("nicebill8", mention.author)
        assertEquals(18679785L, mention.hnCommentId)
    }

    @Test fun mapsCoRecommendationEdges() {
        val edges = DatasetRecordParser.related(json.parseToJsonElement(
            """{"vid":"video000001","related":[{"vid":"video000002","shared_recommenders":4},{"vid":"video000003","shared_recommenders":2}]}"""
        ).jsonObject)
        assertEquals(2, edges.size)
        assertEquals("video000002", edges.first().relatedVid)
        assertEquals(4, edges.first().sharedRecommenders)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsVideoWithoutRequiredId() {
        DatasetRecordParser.video(json.parseToJsonElement("""{"title":"Missing ID"}""").jsonObject)
    }
}
