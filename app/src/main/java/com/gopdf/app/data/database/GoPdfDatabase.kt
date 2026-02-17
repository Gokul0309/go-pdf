package com.gopdf.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RecentFileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GoPdfDatabase : RoomDatabase() {

    abstract fun recentFileDao(): RecentFileDao

    companion object {
        @Volatile
        private var INSTANCE: GoPdfDatabase? = null

        fun getInstance(context: Context): GoPdfDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GoPdfDatabase::class.java,
                    "gopdf_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
