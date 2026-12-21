package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: String,
    val level: String,
    val instructor: String,
    val durationMinutes: Int,
    val coverKey: String,
    val sizeMb: Float,
    val rating: Float,
    val isDownloaded: Boolean = false,
    val isBookmarked: Boolean = false,
    val downloadedAt: Long? = null,
    val lastOpenedAt: Long? = null,
    val format: String = FORMAT_VIDEO,
    val mediaUrl: String = "",
    val subSection: String = "",
) {
    companion object {
        const val FORMAT_VIDEO = "video"
        const val FORMAT_AUDIO_GROUP = "audio_group"

        const val IT_PENTESTING = "Pentesting"
        const val IT_PROGRAMMATION = "Programmation"
        const val IT_ETHICAL_HACKING = "Hacking éthique"
        const val IT_OTHER = "Autres"

        val IT_SECTIONS = listOf(
            IT_PENTESTING,
            IT_PROGRAMMATION,
            IT_ETHICAL_HACKING,
            IT_OTHER,
        )

        val LEVELS = listOf(
            "Débutant",
            "Intermédiaire",
            "Avancé",
        )
    }
}

@Entity(
    tableName = "lessons",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("courseId")],
)
data class LessonEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val orderIndex: Int,
    val title: String,
    val summary: String,
    val durationMinutes: Int,
    val content: String,
    val keyTakeaway: String,
    val exampleTitle: String,
    val exampleBlock: String,
    val isCompleted: Boolean = false,
)

@Entity(
    tableName = "quiz_questions",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("courseId")],
)
data class QuizQuestionEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val orderIndex: Int,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String,
) {
    fun options(): List<String> = listOf(optionA, optionB, optionC, optionD)
}

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: String,
    val courseTitle: String,
    val score: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val xpEarned: Int,
    val isExamMode: Boolean = false,
) {
    val percentage: Int
        get() = if (totalQuestions == 0) 0 else ((score * 100f) / totalQuestions).toInt()
}

@Entity(tableName = "lesson_notes")
data class LessonNoteEntity(
    @PrimaryKey val lessonId: String,
    val courseId: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val targetId: String,
    val title: String,
    val payloadText: String,
    val extraA: String = "",
    val extraB: String = "",
    val intA: Int = 0,
    val intB: Int = 0,
    val intC: Int = 0,
    val flag: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastError: String? = null,
) {
    companion object {
        const val TYPE_CHAT_MESSAGE = "chat_message"
        const val TYPE_QUIZ_RESULT = "quiz_result"
    }
}

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)
