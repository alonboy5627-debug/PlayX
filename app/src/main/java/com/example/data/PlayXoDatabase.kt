package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaItemEntity::class,
        PlaylistEntity::class,
        PlaylistItemCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PlayXoDatabase : RoomDatabase() {
    abstract fun dao(): PlayXoDao

    companion object {
        @Volatile
        private var INSTANCE: PlayXoDatabase? = null

        fun getInstance(context: Context): PlayXoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlayXoDatabase::class.java,
                    "playxo_library.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
