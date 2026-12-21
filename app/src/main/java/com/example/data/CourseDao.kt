package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {

    @Query("SELECT * FROM courses ORDER BY COALESCE(lastOpenedAt, 0) DESC, title ASC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    fun observeCourse(courseId: String): Flow<CourseEntity?>

    @Query("SELECT * FROM lessons ORDER BY courseId ASC, orderIndex ASC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeLessonsForCourse(courseId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM quiz_questions ORDER BY courseId ASC, orderIndex ASC")
    fun observeAllQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeQuestionsForCourse(courseId: String): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_attempts ORDER BY timestamp DESC")
    fun observeQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT value FROM app_settings WHERE `key` = :key LIMIT 1")
    fun observeSetting(key: String): Flow<String?>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun countCourses(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCourses(courses: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: QuizAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setSetting(setting: AppSettingEntity)

    @Query("UPDATE courses SET isDownloaded = :downloaded, downloadedAt = :downloadedAt WHERE id = :courseId")
    suspend fun updateDownloadStatus(courseId: String, downloaded: Boolean, downloadedAt: Long?)

    @Query("UPDATE courses SET isDownloaded = 0, downloadedAt = NULL")
    suspend fun clearAllDownloads()

    @Query("UPDATE courses SET isBookmarked = :bookmarked WHERE id = :courseId")
    suspend fun updateBookmarkStatus(courseId: String, bookmarked: Boolean)

    @Query("UPDATE courses SET lastOpenedAt = :timestamp WHERE id = :courseId")
    suspend fun updateLastOpened(courseId: String, timestamp: Long)

    @Query("UPDATE lessons SET isCompleted = :completed WHERE id = :lessonId")
    suspend fun updateLessonCompletion(lessonId: String, completed: Boolean)

    @Query("UPDATE courses SET mediaUrl = :mediaUrl WHERE id = :courseId")
    suspend fun updateCourseMediaUrl(courseId: String, mediaUrl: String)

    // Personal lesson notes
    @Query("SELECT * FROM lesson_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<LessonNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: LessonNoteEntity)

    @Query("DELETE FROM lesson_notes WHERE lessonId = :lessonId")
    suspend fun deleteNote(lessonId: String)

    // Offline sync queue
    @Query("SELECT * FROM pending_sync ORDER BY createdAt ASC")
    fun observePendingSync(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync ORDER BY createdAt ASC")
    suspend fun getPendingSyncSnapshot(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingSync(item: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun deletePendingSync(id: Long)

    @Query("UPDATE pending_sync SET lastError = :error WHERE id = :id")
    suspend fun updatePendingSyncError(id: Long, error: String?)

    // Clear user data on account deletion
    @Query("DELETE FROM lesson_notes")
    suspend fun clearAllNotes()

    @Query("DELETE FROM pending_sync")
    suspend fun clearAllPendingSync()

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearAllQuizAttempts()

    @Query("UPDATE lessons SET isCompleted = 0")
    suspend fun resetAllLessonCompletions()

    @Query("UPDATE courses SET isBookmarked = 0, lastOpenedAt = NULL")
    suspend fun resetUserCourseFlags()
}
