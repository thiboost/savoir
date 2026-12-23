package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val fullName: String = "",
    val age: Long = 0L,
    val city: String = "",
    val neighborhood: String = "",
    val employmentStatus: String = EMPLOYMENT_NOT_WORKING,
    val profession: String? = null,
    val maritalStatus: String = MARITAL_SINGLE,
    val role: String = ROLE_STUDENT,
    val itTrack: String = IT_TRACK_PROGRAMMATION,
    val mathLevel: String = LEVEL_BEGINNER,
    val physicsLevel: String = LEVEL_BEGINNER,
    val privacyConsentAccepted: Boolean = false,
    val isSuspended: Boolean = false,
    val isVerifiedMember: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationLabel: String? = null,
    val locationShared: Boolean = false,
    val locationUpdatedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun hasCompleteRegistration(): Boolean {
        val validName = fullName.trim().length in 2..100
        val validAge = age in 10L..110L
        val validCity = city.trim().length in 2..80
        val validNeighborhood = neighborhood.trim().length in 2..80
        val validMarital = maritalStatus in MARITAL_STATUS_OPTIONS
        val validProfession = if (employmentStatus == EMPLOYMENT_EMPLOYED) {
            !profession.isNullOrBlank() && profession.trim().length in 2..80
        } else {
            true
        }
        return validName && validAge && validCity && validNeighborhood && validMarital && validProfession
    }

    val effectiveName: String
        get() = fullName.trim().ifEmpty { displayName.trim() }

    companion object {
        const val ADMIN_EMAIL = "g13502661@gmail.com"

        const val ROLE_STUDENT = "student"
        const val ROLE_TEACHER = "teacher"

        const val EMPLOYMENT_EMPLOYED = "employed"
        const val EMPLOYMENT_NOT_WORKING = "not_working"

        const val MARITAL_SINGLE = "Célibataire"
        const val MARITAL_MARRIED = "Marié(e)"
        const val MARITAL_PARTNER = "En couple"
        const val MARITAL_DIVORCED = "Divorcé(e)"
        const val MARITAL_WIDOWED = "Veuf / Veuve"

        const val IT_TRACK_PENTESTING = "Pentesting"
        const val IT_TRACK_PROGRAMMATION = "Programmation"
        const val IT_TRACK_ETHICAL_HACKING = "Hacking éthique"
        const val IT_TRACK_OTHER = "Autres"

        const val LEVEL_BEGINNER = "Débutant"
        const val LEVEL_INTERMEDIATE = "Intermédiaire"
        const val LEVEL_ADVANCED = "Avancé"

        val MARITAL_STATUS_OPTIONS = listOf(
            MARITAL_SINGLE,
            MARITAL_MARRIED,
            MARITAL_PARTNER,
            MARITAL_DIVORCED,
            MARITAL_WIDOWED,
        )

        val SUBJECT_OPTIONS = listOf(
            "Informatique",
            "Mathématiques",
            "Physique",
        )

        val IT_TRACK_OPTIONS = listOf(
            IT_TRACK_PENTESTING,
            IT_TRACK_PROGRAMMATION,
            IT_TRACK_ETHICAL_HACKING,
            IT_TRACK_OTHER,
        )

        val LEVEL_OPTIONS = listOf(
            LEVEL_BEGINNER,
            LEVEL_INTERMEDIATE,
            LEVEL_ADVANCED,
        )

        fun isVerifiedAdminEmail(email: String?, isVerified: Boolean): Boolean {
            return isVerified && email?.equals(ADMIN_EMAIL, ignoreCase = true) == true
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ScheduledActivityDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val activityType: String = TYPE_EXAM,
    val subject: String = "Général",
    val subSection: String? = null,
    val targetLevel: String = TARGET_ALL_LEVELS,
    val format: String = FORMAT_VIDEO,
    val dateLabel: String = "",
    val scheduledAtMillis: Long? = null,
    val durationMinutes: Long = 60L,
    val description: String = "",
    val resourceUrl: String? = null,
    val status: String = STATUS_SCHEDULED,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val TYPE_EXAM = "examen"
        const val TYPE_HOMEWORK = "devoir"
        const val TYPE_TP = "tp"
        const val TYPE_WORKSHOP = "atelier"
        const val TYPE_REVISION = "revision"
        const val TYPE_CONFERENCE = "conference"

        const val STATUS_SCHEDULED = "scheduled"
        const val STATUS_ONGOING = "ongoing"
        const val STATUS_COMPLETED = "completed"

        const val FORMAT_VIDEO = "video"
        const val FORMAT_AUDIO_GROUP = "audio_group"
        const val FORMAT_ONLINE = "online"
        const val FORMAT_IN_PERSON = "in_person"

        const val TARGET_ALL_LEVELS = "Tous niveaux"

        val ACTIVITY_TYPES = listOf(
            TYPE_EXAM to "Examen",
            TYPE_HOMEWORK to "Devoir",
            TYPE_TP to "Travaux pratiques",
            TYPE_WORKSHOP to "Atelier",
            TYPE_REVISION to "Révision",
            TYPE_CONFERENCE to "Conférence",
        )

        val SUBJECTS = listOf("Informatique", "Mathématiques", "Physique", "Général")

        val TARGET_LEVELS = listOf("Tous niveaux", "Débutant", "Intermédiaire", "Avancé")

        val FORMATS = listOf(
            FORMAT_VIDEO to "Vidéo",
            FORMAT_AUDIO_GROUP to "Audio groupé",
            FORMAT_ONLINE to "En ligne",
            FORMAT_IN_PERSON to "Présentiel",
        )

        fun typeLabel(type: String): String =
            ACTIVITY_TYPES.firstOrNull { it.first == type }?.second ?: type

        fun formatLabel(fmt: String): String =
            FORMATS.firstOrNull { it.first == fmt }?.second ?: fmt

        fun statusLabel(status: String): String = when (status) {
            STATUS_ONGOING -> "En cours"
            STATUS_COMPLETED -> "Terminé"
            else -> "Programmé"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ClassroomDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = UserProfile.ROLE_STUDENT,
    val text: String = "",
    val attachmentType: String = ATTACHMENT_NONE,
    val attachmentTitle: String? = null,
    val teacherUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    companion object {
        const val ATTACHMENT_NONE = "none"
        const val ATTACHMENT_COURSE = "course"
        const val ATTACHMENT_ASSIGNMENT = "assignment"
        const val ATTACHMENT_SESSION = "session"
    }
}

@Keep
@IgnoreExtraProperties
data class SharedCourseDoc(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = UserProfile.ROLE_TEACHER,
    val title: String = "",
    val category: String = "",
    val courseFormat: String = FORMAT_VIDEO,
    val summary: String = "",
    val content: String = "",
    val keyTakeaway: String = "",
    val resourceUrl: String? = null,
    val attachmentName: String? = null,
    val attachmentMime: String? = null,
    val teacherUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val FORMAT_VIDEO = "video"
        const val FORMAT_AUDIO_GROUP = "audio_group"
    }
}

@Keep
@IgnoreExtraProperties
data class LiveSessionDoc(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val teacherUid: String = "",
    val title: String = "",
    val subject: String = "",
    val sessionFormat: String = FORMAT_VIDEO,
    val status: String = STATUS_LIVE,
    val scheduleLabel: String = "",
    val mediaUrl: String? = null,
    val participantUids: List<String> = emptyList(),
    val handRaisedUids: List<String> = emptyList(),
    val mutedUids: List<String> = emptyList(),
    val cameraOnUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val FORMAT_VIDEO = "video"
        const val FORMAT_AUDIO_GROUP = "audio_group"

        const val STATUS_SCHEDULED = "scheduled"
        const val STATUS_LIVE = "live"
        const val STATUS_ENDED = "ended"
    }
}

@Keep
@IgnoreExtraProperties
data class AssignmentDoc(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val teacherUid: String = "",
    val title: String = "",
    val subject: String = "",
    val instructions: String = "",
    val dueDateLabel: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubmissionDoc(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val assignmentId: String = "",
    val assignmentTitle: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val teacherUid: String = "",
    val answerText: String = "",
    val linkUrl: String? = null,
    val attachmentName: String? = null,
    val attachmentMime: String? = null,
    val status: String = STATUS_SUBMITTED,
    val grade: String? = null,
    val teacherFeedback: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val STATUS_SUBMITTED = "submitted"
        const val STATUS_GRADED = "graded"
    }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecordDoc(
    @DocumentId val id: String = "",
    val classroomId: String = "",
    val sessionId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val teacherUid: String = "",
    val status: String = STATUS_PRESENT,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val STATUS_PRESENT = "present"
        const val STATUS_LEFT = "left"
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLogDoc(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val targetLabel: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuizResultDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val score: Long = 0L,
    val totalQuestions: Long = 1L,
    val percentage: Long = 0L,
    val xpEarned: Long = 0L,
    val isExamMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudyInvitationDoc(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val title: String = "",
    val subject: String = "Général",
    val studyTopic: String? = null,
    val scheduleLabel: String = "",
    val meetingUrl: String? = null,
    val classroomCode: String? = null,
    val invitedByNote: String? = null,
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val status: String = STATUS_OPEN,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val STATUS_OPEN = "open"
        const val STATUS_CLOSED = "closed"

        val SUBJECTS = listOf("Informatique", "Mathématiques", "Physique", "Général")
    }
}

