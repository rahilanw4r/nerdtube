package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

object DatabaseProvider {
    @Volatile private var instance: NerdTubeDatabase? = null

    fun get(context: Context): NerdTubeDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                NerdTubeDatabase::class.java,
                "nerdtube.db"
            )
                .setDriver(BundledSQLiteDriver())
                .addMigrations(NerdTubeDatabase.MIGRATION_1_2, NerdTubeDatabase.MIGRATION_2_3)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(connection: SQLiteConnection) {
                        FtsSchema.install(connection)
                    }
                })
                .build()
                .also { instance = it }
        }
}
