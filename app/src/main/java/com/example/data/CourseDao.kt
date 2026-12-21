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
}
