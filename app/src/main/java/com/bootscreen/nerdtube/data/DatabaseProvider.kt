package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.room.Room

object DatabaseProvider {
    @Volatile private var instance: NerdTubeDatabase? = null

    fun get(context: Context): NerdTubeDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                NerdTubeDatabase::class.java,
                "nerdtube.db"
            ).build().also { instance = it }
        }
}
