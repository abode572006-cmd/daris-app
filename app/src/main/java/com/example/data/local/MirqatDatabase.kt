package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FolderEntity::class,
        BookEntity::class,
        BookPageEntity::class,
        NoteEntryEntity::class,
        QuizQuestionEntity::class,
        DailyStudyLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MirqatDatabase : RoomDatabase() {
    abstract fun mirqatDao(): MirqatDao

    companion object {
        @Volatile
        private var INSTANCE: MirqatDatabase? = null

        fun getInstance(context: Context): MirqatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MirqatDatabase::class.java,
                    "mirqat_study.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
