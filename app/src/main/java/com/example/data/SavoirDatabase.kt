package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CourseEntity::class,
        LessonEntity::class,
        QuizQuestionEntity::class,
        QuizAttemptEntity::class,
        LessonNoteEntity::class,
        PendingSyncEntity::class,
        AppSettingEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class SavoirDatabase : RoomDatabase() {

    abstract fun courseDao(): CourseDao

    companion object {
        @Volatile
        private var INSTANCE: SavoirDatabase? = null

        fun getInstance(context: Context): SavoirDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SavoirDatabase::class.java,
                    "savoir_offline.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
