package com.bootscreen.nerdtube.data

import androidx.sqlite.db.SupportSQLiteDatabase

object FtsSchema {
    fun install(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE VIRTUAL TABLE IF NOT EXISTS video_search USING fts5(vid UNINDEXED, title, channel, summary, whyHn, contentType, primaryTopic, tagsJson, tokenize='unicode61 remove_diacritics 2')""")
        db.execSQL("""CREATE VIRTUAL TABLE IF NOT EXISTS mention_search USING fts5(vid UNINDEXED, text, quote, why, storyTitle, author, tokenize='unicode61 remove_diacritics 2')""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS videos_search_insert AFTER INSERT ON videos BEGIN INSERT INTO video_search(rowid,vid,title,channel,summary,whyHn,contentType,primaryTopic,tagsJson) VALUES(new.rowid,new.vid,new.title,new.channel,new.summary,new.whyHn,new.contentType,new.primaryTopic,new.tagsJson); END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS videos_search_update AFTER UPDATE ON videos BEGIN DELETE FROM video_search WHERE rowid=old.rowid; INSERT INTO video_search(rowid,vid,title,channel,summary,whyHn,contentType,primaryTopic,tagsJson) VALUES(new.rowid,new.vid,new.title,new.channel,new.summary,new.whyHn,new.contentType,new.primaryTopic,new.tagsJson); END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS videos_search_delete AFTER DELETE ON videos BEGIN DELETE FROM video_search WHERE rowid=old.rowid; END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS mentions_search_insert AFTER INSERT ON mentions BEGIN INSERT INTO mention_search(rowid,vid,text,quote,why,storyTitle,author) VALUES(new.rowid,new.vid,new.text,new.quote,new.why,new.storyTitle,new.author); END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS mentions_search_update AFTER UPDATE ON mentions BEGIN DELETE FROM mention_search WHERE rowid=old.rowid; INSERT INTO mention_search(rowid,vid,text,quote,why,storyTitle,author) VALUES(new.rowid,new.vid,new.text,new.quote,new.why,new.storyTitle,new.author); END""")
        db.execSQL("""CREATE TRIGGER IF NOT EXISTS mentions_search_delete AFTER DELETE ON mentions BEGIN DELETE FROM mention_search WHERE rowid=old.rowid; END""")
        db.execSQL("""INSERT INTO video_search(rowid,vid,title,channel,summary,whyHn,contentType,primaryTopic,tagsJson) SELECT rowid,vid,title,channel,summary,whyHn,contentType,primaryTopic,tagsJson FROM videos WHERE NOT EXISTS(SELECT 1 FROM video_search)""")
        db.execSQL("""INSERT INTO mention_search(rowid,vid,text,quote,why,storyTitle,author) SELECT rowid,vid,text,quote,why,storyTitle,author FROM mentions WHERE NOT EXISTS(SELECT 1 FROM mention_search)""")
    }
}
