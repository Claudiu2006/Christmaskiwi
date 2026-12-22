package com.christmaskiwi.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** The app's local SQLite database. Image bytes are stored in assets/files, not here. */
@Database(
    entities = [
        PhotoEntity::class,
        AlbumEntity::class,
        AlbumPhotoCrossRef::class,
        TriviaQuestionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ChristmasDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun albumDao(): AlbumDao
    abstract fun albumPhotoDao(): AlbumPhotoDao
    abstract fun triviaDao(): TriviaDao

    companion object {
        @Volatile
        private var instance: ChristmasDatabase? = null

        /** Return the one database instance shared by the whole app. */
        fun getInstance(context: Context): ChristmasDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChristmasDatabase::class.java,
                    "christmaskiwi.db"
                ).build().also { instance = it }
            }
        }
    }
}
