package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CourseRepository(private val dao: CourseDao) {

    val allCourses: Flow<List<CourseEntity>> = dao.observeAllCourses()
    val allLessons: Flow<List<LessonEntity>> = dao.observeAllLessons()
    val allQuestions: Flow<List<QuizQuestionEntity>> = dao.observeAllQuestions()
    val quizAttempts: Flow<List<QuizAttemptEntity>> = dao.observeQuizAttempts()
    val allNotes: Flow<List<LessonNoteEntity>> = dao.observeAllNotes()
    val pendingSyncItems: Flow<List<PendingSyncEntity>> = dao.observePendingSync()

    val forceOfflineMode: Flow<Boolean> = dao.observeSetting(KEY_FORCE_OFFLINE)
        .map { it == "true" }

    val readerFontScale: Flow<Float> = dao.observeSetting(KEY_READER_FONT_SCALE)
        .map { it?.toFloatOrNull()?.coerceIn(0.85f, 1.35f) ?: 1.0f }

    val themeMode: Flow<String> = dao.observeSetting(KEY_THEME_MODE)
        .map { value ->
            when (value) {
                THEME_LIGHT, THEME_DARK, THEME_SYSTEM -> value
                else -> THEME_SYSTEM
            }
        }

    fun observeCourse(courseId: String): Flow<CourseEntity?> = dao.observeCourse(courseId)

    fun observeLessons(courseId: String): Flow<List<LessonEntity>> =
        dao.observeLessonsForCourse(courseId)

    fun observeQuestions(courseId: String): Flow<List<QuizQuestionEntity>> =
        dao.observeQuestionsForCourse(courseId)

    suspend fun ensureSeeded() {
        if (dao.countCourses() == 0) {
            dao.insertCourses(CourseSeedData.courses)
            dao.insertLessons(CourseSeedData.lessons)
            dao.insertQuestions(CourseSeedData.questions)
            dao.insertAttempt(
                QuizAttemptEntity(
                    courseId = "math_analyse",
                    courseTitle = "Analyse : Limites, Dérivées & Intégrales",
                    score = 4,
                    totalQuestions = 5,
                    durationSeconds = 92,
                    timestamp = System.currentTimeMillis() - 86_400_000L,
                    xpEarned = 80,
                )
            )
            dao.setSetting(AppSettingEntity(KEY_FORCE_OFFLINE, "false"))
            dao.setSetting(AppSettingEntity(KEY_READER_FONT_SCALE, "1.0"))
        }
    }

    suspend fun setCourseDownloaded(courseId: String, downloaded: Boolean) {
        val timestamp = if (downloaded) System.currentTimeMillis() else null
        dao.updateDownloadStatus(courseId, downloaded, timestamp)
    }

    suspend fun clearAllDownloads() {
        dao.clearAllDownloads()
    }

    suspend fun setCourseBookmarked(courseId: String, bookmarked: Boolean) {
        dao.updateBookmarkStatus(courseId, bookmarked)
    }

    suspend fun markCourseOpened(courseId: String) {
        dao.updateLastOpened(courseId, System.currentTimeMillis())
    }

    suspend fun setLessonCompleted(lessonId: String, completed: Boolean) {
        dao.updateLessonCompletion(lessonId, completed)
    }

    suspend fun recordQuizAttempt(
        courseId: String,
        courseTitle: String,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int,
        isExamMode: Boolean = false,
    ): Int {
        val xp = (score * 20) +
            (if (score == totalQuestions && totalQuestions > 0) 30 else 0) +
            (if (isExamMode && totalQuestions > 0 && score * 100 / totalQuestions >= 60) 50 else 0)
        dao.insertAttempt(
            QuizAttemptEntity(
                courseId = courseId,
                courseTitle = courseTitle,
                score = score,
                totalQuestions = totalQuestions,
                durationSeconds = durationSeconds,
                timestamp = System.currentTimeMillis(),
                xpEarned = xp,
                isExamMode = isExamMode,
            )
        )
        return xp
    }

    suspend fun setCourseMediaUrl(courseId: String, mediaUrl: String) {
        dao.updateCourseMediaUrl(courseId, mediaUrl.trim())
    }

    suspend fun saveLessonNote(lessonId: String, courseId: String, content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            dao.deleteNote(lessonId)
        } else {
            dao.upsertNote(
                LessonNoteEntity(
                    lessonId = lessonId,
                    courseId = courseId,
                    content = trimmed,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun enqueueChatMessage(classroomId: String, classroomTitle: String, text: String, senderName: String, senderRole: String) {
        dao.insertPendingSync(
            PendingSyncEntity(
                type = PendingSyncEntity.TYPE_CHAT_MESSAGE,
                targetId = classroomId,
                title = classroomTitle,
                payloadText = text.trim(),
                extraA = senderName,
                extraB = senderRole,
            )
        )
    }

    suspend fun enqueueQuizResult(
        courseId: String,
        courseTitle: String,
        score: Int,
        totalQuestions: Int,
        xpEarned: Int,
        isExamMode: Boolean,
    ) {
        dao.insertPendingSync(
            PendingSyncEntity(
                type = PendingSyncEntity.TYPE_QUIZ_RESULT,
                targetId = courseId,
                title = courseTitle,
                payloadText = "Quiz $courseTitle",
                intA = score,
                intB = totalQuestions,
                intC = xpEarned,
                flag = isExamMode,
            )
        )
    }

    suspend fun getPendingSyncSnapshot(): List<PendingSyncEntity> = dao.getPendingSyncSnapshot()

    suspend fun removePendingSync(id: Long) {
        dao.deletePendingSync(id)
    }

    suspend fun markPendingSyncError(id: Long, error: String?) {
        dao.updatePendingSyncError(id, error)
    }

    suspend fun setForceOfflineMode(enabled: Boolean) {
        dao.setSetting(AppSettingEntity(KEY_FORCE_OFFLINE, enabled.toString()))
    }

    suspend fun setReaderFontScale(scale: Float) {
        dao.setSetting(AppSettingEntity(KEY_READER_FONT_SCALE, scale.coerceIn(0.85f, 1.35f).toString()))
    }

    suspend fun setThemeMode(mode: String) {
        val valid = if (mode in setOf(THEME_SYSTEM, THEME_LIGHT, THEME_DARK)) mode else THEME_SYSTEM
        dao.setSetting(AppSettingEntity(KEY_THEME_MODE, valid))
    }

    suspend fun wipeAllUserLocalData() {
        dao.clearAllNotes()
        dao.clearAllPendingSync()
        dao.clearAllQuizAttempts()
        dao.clearAllDownloads()
        dao.resetAllLessonCompletions()
        dao.resetUserCourseFlags()
        dao.setSetting(AppSettingEntity(KEY_FORCE_OFFLINE, "false"))
    }

    suspend fun importSharedCourseOffline(
        sharedId: String,
        title: String,
        subtitle: String,
        category: String,
        authorName: String,
        content: String,
        keyTakeaway: String,
        courseFormat: String = CourseEntity.FORMAT_VIDEO,
        resourceUrl: String = "",
    ) {
        val localCourseId = "shared_$sharedId"
        val coverKey = when {
            category.contains("physique", ignoreCase = true) ||
                category.contains("mécani", ignoreCase = true) ||
                category.contains("optique", ignoreCase = true) -> "science"
            category.contains("math", ignoreCase = true) ||
                category.contains("algèbre", ignoreCase = true) ||
                category.contains("analyse", ignoreCase = true) -> "design"
            else -> "tech"
        }
        val normalizedFormat = if (courseFormat == CourseEntity.FORMAT_AUDIO_GROUP) {
            CourseEntity.FORMAT_AUDIO_GROUP
        } else {
            CourseEntity.FORMAT_VIDEO
        }
        val estimatedMinutes = ((content.length / 220).coerceIn(5, 45))
        val estimatedSizeMb = ((content.length / 1024f) * 0.4f + 1.2f).coerceIn(1.2f, 12.0f)

        dao.insertCourses(
            listOf(
                CourseEntity(
                    id = localCourseId,
                    title = title,
                    subtitle = subtitle,
                    description = subtitle,
                    category = category,
                    level = "Classe live",
                    instructor = authorName,
                    durationMinutes = estimatedMinutes,
                    coverKey = coverKey,
                    sizeMb = estimatedSizeMb,
                    rating = 5.0f,
                    isDownloaded = true,
                    isBookmarked = false,
                    downloadedAt = System.currentTimeMillis(),
                    lastOpenedAt = System.currentTimeMillis(),
                    format = normalizedFormat,
                    mediaUrl = resourceUrl.trim(),
                    subSection = if (category.equals("Informatique", ignoreCase = true)) CourseEntity.IT_OTHER else "",
                )
            )
        )
        dao.insertLessons(
            listOf(
                LessonEntity(
                    id = "${localCourseId}_lesson_1",
                    courseId = localCourseId,
                    orderIndex = 1,
                    title = title,
                    summary = subtitle,
                    durationMinutes = estimatedMinutes,
                    content = content,
                    keyTakeaway = keyTakeaway,
                    exampleTitle = "Partagé par",
                    exampleBlock = "$authorName · Disponible hors-ligne dans Savoir",
                    isCompleted = false,
                )
            )
        )
    }

    companion object {
        private const val KEY_FORCE_OFFLINE = "force_offline_mode"
        private const val KEY_READER_FONT_SCALE = "reader_font_scale"
        private const val KEY_THEME_MODE = "theme_mode"

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
