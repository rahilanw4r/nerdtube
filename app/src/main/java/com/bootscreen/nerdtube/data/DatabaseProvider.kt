package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

object DatabaseProvider {
    @Volatile private var instance: NerdTubeDatabase? = null

    fun get(context: Context): NerdTubeDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                NerdTubeDatabase::class.java,
                "nerdtube_library.db"
            )
                .setDriver(BundledSQLiteDriver())
                .addMigrations(NerdTubeDatabase.MIGRATION_3_4, NerdTubeDatabase.MIGRATION_4_5)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { instance = it }
        }
}
