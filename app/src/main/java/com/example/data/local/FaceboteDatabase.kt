package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        PostEntity::class,
        CommentEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class FaceboteDatabase : RoomDatabase() {
    abstract fun faceboteDao(): FaceboteDao

    companion object {
        @Volatile
        private var INSTANCE: FaceboteDatabase? = null

        fun getInstance(context: Context): FaceboteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FaceboteDatabase::class.java,
                    "facebote_db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
