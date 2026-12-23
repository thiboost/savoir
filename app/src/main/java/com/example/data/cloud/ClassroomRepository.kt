package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class ClassroomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Vous devez être connecté avec Google pour effectuer cette action.")
        }
        return uid
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            return error
        }
        val toLog = firestoreError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
        return error
    }

    // --- Profile (Registration) ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { e -> throw handleStreamError(e, OperationType.GET, path, userId) }
        )
    }

    suspend fun saveUserProfile(
        fullName: String,
        age: Int,
        city: String,
        neighborhood: String,
        employmentStatus: String,
        profession: String?,
        maritalStatus: String,
        role: String,
        itTrack: String,
        mathLevel: String,
        physicsLevel: String,
        privacyConsentAccepted: Boolean = true,
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanFullName = fullName.trim().take(100)
            val cleanCity = city.trim().take(80)
            val cleanNeighborhood = neighborhood.trim().take(80)
            val validEmployment = if (employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED) {
                UserProfile.EMPLOYMENT_EMPLOYED
            } else {
                UserProfile.EMPLOYMENT_NOT_WORKING
            }
            val cleanProfession = profession?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            val validRole = if (role == UserProfile.ROLE_TEACHER) UserProfile.ROLE_TEACHER else UserProfile.ROLE_STUDENT
            val validItTrack = if (itTrack in UserProfile.IT_TRACK_OPTIONS) itTrack else UserProfile.IT_TRACK_PROGRAMMATION
            val validMathLevel = if (mathLevel in UserProfile.LEVEL_OPTIONS) mathLevel else UserProfile.LEVEL_BEGINNER
            val validPhysicsLevel = if (physicsLevel in UserProfile.LEVEL_OPTIONS) physicsLevel else UserProfile.LEVEL_BEGINNER

            require(cleanFullName.length in 2..100) { "Le nom complet doit contenir entre 2 et 100 caractères." }
            require(age in 10..110) { "L’âge doit être compris entre 10 et 110 ans." }
            require(cleanCity.length in 2..80) { "Le lieu (ville / commune) est requis (min. 2 caractères)." }
            require(cleanNeighborhood.length in 2..80) { "Le quartier est requis (min. 2 caractères)." }
            require(maritalStatus in UserProfile.MARITAL_STATUS_OPTIONS) { "Sélectionnez une situation matrimoniale valide." }
            if (validEmployment == UserProfile.EMPLOYMENT_EMPLOYED) {
                require(cleanProfession != null && cleanProfession.length in 2..80) {
                    "Indiquez votre profession si vous travaillez."
                }
            }

            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanFullName,
                    "fullName" to cleanFullName,
                    "age" to age,
                    "city" to cleanCity,
                    "neighborhood" to cleanNeighborhood,
                    "employmentStatus" to validEmployment,
                    "maritalStatus" to maritalStatus,
                    "role" to validRole,
                    "itTrack" to validItTrack,
                    "mathLevel" to validMathLevel,
                    "physicsLevel" to validPhysicsLevel,
                    "privacyConsentAccepted" to privacyConsentAccepted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (validEmployment == UserProfile.EMPLOYMENT_EMPLOYED && cleanProfession != null) {
                    updates["profession"] = cleanProfession
                } else {
                    updates["profession"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanFullName,
                    "fullName" to cleanFullName,
                    "age" to age,
                    "city" to cleanCity,
                    "neighborhood" to cleanNeighborhood,
                    "employmentStatus" to validEmployment,
                    "profession" to if (validEmployment == UserProfile.EMPLOYMENT_EMPLOYED) cleanProfession else null,
                    "maritalStatus" to maritalStatus,
                    "role" to validRole,
                    "itTrack" to validItTrack,
                    "mathLevel" to validMathLevel,
                    "physicsLevel" to validPhysicsLevel,
                    "privacyConsentAccepted" to privacyConsentAccepted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnProfile(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadQuizResult(
        resultDocId: String,
        courseId: String,
        courseTitle: String,
        score: Int,
        totalQuestions: Int,
        xpEarned: Int,
        isExamMode: Boolean,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val percentage = ((score * 100f) / safeTotal).toInt().coerceIn(0, 100)
            val payload = mapOf(
                "userId" to uid,
                "courseId" to courseId.take(120),
                "courseTitle" to courseTitle.take(160),
                "score" to score.coerceIn(0, 500),
                "totalQuestions" to safeTotal.coerceAtMost(500),
                "percentage" to percentage,
                "xpEarned" to xpEarned.coerceIn(0, 5000),
                "isExamMode" to isExamMode,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid)
                .collection("quiz_results").document(resultDocId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/quiz_results")
            Result.failure(e)
        }
    }

    // --- Admin & Scheduled Activities ---
    suspend fun checkIsAdmin(userId: String, email: String?, emailVerified: Boolean): Boolean {
        if (UserProfile.isVerifiedAdminEmail(email, emailVerified)) return true
        return runCatching {
            db.collection("admins").document(userId).get().await().exists()
        }.getOrDefault(false)
    }

    fun observeAllUserProfiles(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, adminUid) }
        )
    }

    fun observeAuditLogs(adminUid: String): Flow<List<AuditLogDoc>> = flow {
        val path = "audit_logs"
        emitAll(
            db.collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(60)
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, adminUid) }
        )
    }

    private suspend fun writeAuditLog(actorName: String, action: String, targetLabel: String, details: String) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            val payload = mapOf(
                "actorUid" to uid,
                "actorName" to actorName.trim().take(100).ifEmpty { "Admin" },
                "action" to action.trim().take(80),
                "targetLabel" to targetLabel.trim().take(180),
                "details" to details.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("audit_logs").document().set(payload).await()
        }
    }

    suspend fun setUserSuspended(
        targetUserId: String,
        targetName: String,
        suspended: Boolean,
        actorName: String,
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "isSuspended" to suspended,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            writeAuditLog(
                actorName = actorName,
                action = if (suspended) "Suspension de compte" else "Réactivation de compte",
                targetLabel = targetName,
                details = if (suspended) "Accès temporairement suspendu par l’administrateur." else "Accès rétabli.",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setUserVerified(
        targetUserId: String,
        targetName: String,
        verified: Boolean,
        actorName: String,
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "isVerifiedMember" to verified,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            writeAuditLog(
                actorName = actorName,
                action = if (verified) "Validation de profil" else "Retrait de validation",
                targetLabel = targetName,
                details = if (verified) "Membre vérifié par l’administrateur." else "Badge vérifié retiré.",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfileAdmin(
        targetUserId: String,
        targetName: String,
        actorName: String,
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).delete().await()
            writeAuditLog(
                actorName = actorName,
                action = "Suppression de profil",
                targetLabel = targetName,
                details = "Fiche d’inscription supprimée par l’administrateur.",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeActivities(userId: String): Flow<List<ScheduledActivityDoc>> = flow {
        val path = "activities"
        emitAll(
            db.collection("activities")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScheduledActivityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<ScheduledActivityDoc> {
                                when (it.status) {
                                    ScheduledActivityDoc.STATUS_ONGOING -> 0
                                    ScheduledActivityDoc.STATUS_SCHEDULED -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun createActivity(
        title: String,
        activityType: String,
        subject: String,
        subSection: String?,
        targetLevel: String,
        format: String,
        dateLabel: String,
        scheduledAtMillis: Long?,
        durationMinutes: Int,
        description: String,
        resourceUrl: String?,
        createdByName: String,
    ): Result<Unit> {
        val path = "activities"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val validType = if (ScheduledActivityDoc.ACTIVITY_TYPES.any { it.first == activityType }) {
                activityType
            } else {
                ScheduledActivityDoc.TYPE_EXAM
            }
            val validSubject = if (subject in ScheduledActivityDoc.SUBJECTS) subject else "Général"
            val cleanSubSection = subSection?.trim()?.take(60)?.takeIf { it.isNotEmpty() && validSubject == "Informatique" }
            val validTargetLevel = if (targetLevel in ScheduledActivityDoc.TARGET_LEVELS) {
                targetLevel
            } else {
                ScheduledActivityDoc.TARGET_ALL_LEVELS
            }
            val validFormat = if (ScheduledActivityDoc.FORMATS.any { it.first == format }) {
                format
            } else {
                ScheduledActivityDoc.FORMAT_VIDEO
            }
            val cleanDate = dateLabel.trim().take(80)
            val cleanDuration = durationMinutes.coerceIn(5, 600)
            val cleanDesc = description.trim().take(4000)
            val cleanUrl = resourceUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val cleanAuthor = createdByName.trim().take(100).ifEmpty { "Administrateur" }

            require(cleanTitle.length in 2..140) { "Le titre doit contenir entre 2 et 140 caractères." }
            require(cleanDate.length in 2..80) { "Indiquez la date et l’horaire de l’activité." }
            require(cleanDesc.length in 2..4000) { "Ajoutez une description (min. 2 caractères)." }

            val payload = mapOf(
                "title" to cleanTitle,
                "activityType" to validType,
                "subject" to validSubject,
                "subSection" to cleanSubSection,
                "targetLevel" to validTargetLevel,
                "format" to validFormat,
                "dateLabel" to cleanDate,
                "scheduledAtMillis" to scheduledAtMillis?.takeIf { it >= 0L },
                "durationMinutes" to cleanDuration,
                "description" to cleanDesc,
                "resourceUrl" to cleanUrl,
                "status" to ScheduledActivityDoc.STATUS_SCHEDULED,
                "createdByUid" to uid,
                "createdByName" to cleanAuthor,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection("activities").document().set(payload).await()
            writeAuditLog(
                actorName = cleanAuthor,
                action = "Activité programmée",
                targetLabel = cleanTitle,
                details = "${ScheduledActivityDoc.typeLabel(validType)} · $validSubject · $cleanDate",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActivityStatus(
        activityId: String,
        newStatus: String,
    ): Result<Unit> {
        val docPath = "activities/$activityId"
        return try {
            requireUserId()
            require(
                newStatus in setOf(
                    ScheduledActivityDoc.STATUS_SCHEDULED,
                    ScheduledActivityDoc.STATUS_ONGOING,
                    ScheduledActivityDoc.STATUS_COMPLETED,
                )
            )
            db.collection("activities").document(activityId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteActivity(activityId: String): Result<Unit> {
        val docPath = "activities/$activityId"
        return try {
            requireUserId()
            db.collection("activities").document(activityId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Classrooms ---
    fun observeClassrooms(userId: String): Flow<List<ClassroomDoc>> = flow {
        val path = "classrooms"
        emitAll(
            db.collection("classrooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassroomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun createClassroom(
        title: String,
        subject: String,
        teacherName: String,
        requestedCode: String? = null,
    ): Result<String> {
        var docPath = "classrooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSubject = subject.trim()
            val cleanTeacherName = teacherName.trim().take(80).ifEmpty { "Enseignant" }
            require(cleanTitle.length in 2..100) { "Le nom de la classe doit contenir entre 2 et 100 caractères." }
            require(cleanSubject.length in 2..60) { "La matière doit contenir entre 2 et 60 caractères." }

            val code = requestedCode
                ?.uppercase()
                ?.replace(Regex("[^A-Z0-9_-]"), "")
                ?.take(24)
                ?.takeIf { it.length >= 4 }
                ?: generateClassroomCode(cleanSubject)

            val docRef = db.collection("classrooms").document(code)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Ce code de classe est déjà utilisé. Essayez un autre code."))
            }

            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "teacherUid" to uid,
                    "teacherName" to cleanTeacherName,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val msgRef = docRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "classroomId" to code,
                    "senderUid" to uid,
                    "senderName" to cleanTeacherName,
                    "senderRole" to UserProfile.ROLE_TEACHER,
                    "text" to "Bienvenue dans la classe « $cleanTitle » ($cleanSubject) ! Partagez le code $code pour inviter vos élèves.",
                    "attachmentType" to ChatMessageDoc.ATTACHMENT_NONE,
                    "teacherUid" to uid,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinClassroomByCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (code.length < 4 || code.length > 24) {
            return Result.failure(IllegalArgumentException("Le code de classe doit comporter entre 4 et 24 caractères."))
        }
        val docPath = "classrooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("classrooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Aucune classe trouvée pour le code « $code »."))
            }
            val classroom = snap.toObject(ClassroomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Impossible de lire les informations de la classe."))

            if (uid !in classroom.memberUids) {
                if (classroom.memberUids.size >= 50) {
                    return Result.failure(IllegalStateException("Cette classe a atteint sa limite de 50 membres."))
                }
                val updatedMembers = (classroom.memberUids + uid).distinct()
                docRef.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMemberAccessForTeacher(classroom: ClassroomDoc): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.success(0)
        if (classroom.teacherUid != uid || classroom.id.isBlank()) return Result.success(0)
        val targetMembers = classroom.memberUids.distinct().take(50)
        if (targetMembers.size <= 1) return Result.success(0)

        return try {
            var updatedCount = 0
            val classRef = db.collection("classrooms").document(classroom.id)
            val batch = db.batch()

            val messages = classRef.collection("messages")
                .whereArrayContains("memberUids", uid)
                .get().await()
            for (doc in messages.documents) {
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (!current.containsAll(targetMembers)) {
                    batch.update(doc.reference, "memberUids", targetMembers)
                    updatedCount++
                }
            }

            val courses = classRef.collection("shared_courses")
                .whereArrayContains("memberUids", uid)
                .get().await()
            for (doc in courses.documents) {
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (!current.containsAll(targetMembers)) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "memberUids" to targetMembers,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    updatedCount++
                }
            }

            val sessions = classRef.collection("live_sessions")
                .whereArrayContains("memberUids", uid)
                .get().await()
            for (doc in sessions.documents) {
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (!current.containsAll(targetMembers)) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "memberUids" to targetMembers,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    updatedCount++
                }
            }

            val assignments = classRef.collection("assignments")
                .whereArrayContains("memberUids", uid)
                .get().await()
            for (doc in assignments.documents) {
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (!current.containsAll(targetMembers)) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "memberUids" to targetMembers,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    updatedCount++
                }
            }

            if (updatedCount > 0) {
                batch.commit().await()
            }
            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "classrooms/${classroom.id}")
            Result.failure(e)
        }
    }

    // --- Live Chat ---
    fun observeMessages(classroomId: String, userId: String): Flow<List<ChatMessageDoc>> = flow {
        val path = "classrooms/$classroomId/messages"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun sendMessage(
        classroom: ClassroomDoc,
        senderName: String,
        senderRole: String,
        text: String,
        attachmentType: String = ChatMessageDoc.ATTACHMENT_NONE,
        attachmentTitle: String? = null,
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 2000) {
                "Le message doit contenir entre 1 et 2000 caractères."
            }
            val members = (classroom.memberUids + uid + classroom.teacherUid).distinct().take(50)
            val payload = mapOf(
                "classroomId" to classroom.id,
                "senderUid" to uid,
                "senderName" to senderName.trim().take(80).ifEmpty { "Membre" },
                "senderRole" to if (senderRole == UserProfile.ROLE_TEACHER) UserProfile.ROLE_TEACHER else UserProfile.ROLE_STUDENT,
                "text" to cleanText,
                "attachmentType" to attachmentType,
                "attachmentTitle" to attachmentTitle?.trim()?.take(140)?.takeIf { it.isNotEmpty() },
                "teacherUid" to classroom.teacherUid,
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection("classrooms").document(classroom.id)
                .collection("messages").document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(classroomId: String, messageId: String): Result<Unit> {
        val docPath = "classrooms/$classroomId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("classrooms").document(classroomId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Shared Courses (Vidéo / Audio groupé) ---
    fun observeSharedCourses(classroomId: String, userId: String): Flow<List<SharedCourseDoc>> = flow {
        val path = "classrooms/$classroomId/shared_courses"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("shared_courses")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SharedCourseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun publishSharedCourse(
        classroom: ClassroomDoc,
        authorName: String,
        authorRole: String,
        title: String,
        category: String,
        courseFormat: String,
        summary: String,
        content: String,
        keyTakeaway: String,
        resourceUrl: String?,
        attachmentName: String? = null,
        attachmentMime: String? = null,
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/shared_courses"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCategory = category.trim().ifEmpty { classroom.subject }
            val validFormat = if (courseFormat == SharedCourseDoc.FORMAT_AUDIO_GROUP) {
                SharedCourseDoc.FORMAT_AUDIO_GROUP
            } else {
                SharedCourseDoc.FORMAT_VIDEO
            }
            val cleanSummary = summary.trim()
            val cleanContent = content.trim()
            val cleanTakeaway = keyTakeaway.trim().ifEmpty { "À réviser pour le prochain quiz." }
            val cleanUrl = resourceUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val cleanAttachmentName = attachmentName?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanAttachmentMime = attachmentMime?.trim()?.take(100)?.takeIf { it.isNotEmpty() }

            require(cleanTitle.length in 2..120) { "Le titre du cours doit contenir entre 2 et 120 caractères." }
            require(cleanCategory.length in 2..60) { "La catégorie doit contenir entre 2 et 60 caractères." }
            require(cleanSummary.length in 2..300) { "Le résumé doit contenir entre 2 et 300 caractères." }
            require(cleanContent.length in 5..12000) { "Le contenu du cours est trop court (minimum 5 caractères)." }

            val members = (classroom.memberUids + uid + classroom.teacherUid).distinct().take(50)
            val payload = mapOf(
                "classroomId" to classroom.id,
                "authorUid" to uid,
                "authorName" to authorName.trim().take(80).ifEmpty { "Membre" },
                "authorRole" to if (authorRole == UserProfile.ROLE_TEACHER) UserProfile.ROLE_TEACHER else UserProfile.ROLE_STUDENT,
                "title" to cleanTitle,
                "category" to cleanCategory,
                "courseFormat" to validFormat,
                "summary" to cleanSummary,
                "content" to cleanContent,
                "keyTakeaway" to cleanTakeaway.take(600),
                "resourceUrl" to cleanUrl,
                "attachmentName" to cleanAttachmentName,
                "attachmentMime" to cleanAttachmentMime,
                "teacherUid" to classroom.teacherUid,
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection("classrooms").document(classroom.id)
                .collection("shared_courses").document()
                .set(payload)
                .await()

            val fmtLabel = if (validFormat == SharedCourseDoc.FORMAT_AUDIO_GROUP) "Audio groupé" else "Vidéo"
            sendMessage(
                classroom = classroom,
                senderName = authorName,
                senderRole = authorRole,
                text = "Nouveau cours ($fmtLabel) : « $cleanTitle » — $cleanSummary",
                attachmentType = ChatMessageDoc.ATTACHMENT_COURSE,
                attachmentTitle = cleanTitle,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Live Video & Group Audio Sessions ---
    fun observeLiveSessions(classroomId: String, userId: String): Flow<List<LiveSessionDoc>> = flow {
        val path = "classrooms/$classroomId/live_sessions"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("live_sessions")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<LiveSessionDoc> {
                                when (it.status) {
                                    LiveSessionDoc.STATUS_LIVE -> 0
                                    LiveSessionDoc.STATUS_SCHEDULED -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun createLiveSession(
        classroom: ClassroomDoc,
        hostName: String,
        hostRole: String,
        title: String,
        subject: String,
        sessionFormat: String,
        scheduleLabel: String,
        startImmediately: Boolean,
        mediaUrl: String?,
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/live_sessions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSubject = subject.trim().ifEmpty { classroom.subject }
            val validFormat = if (sessionFormat == LiveSessionDoc.FORMAT_AUDIO_GROUP) {
                LiveSessionDoc.FORMAT_AUDIO_GROUP
            } else {
                LiveSessionDoc.FORMAT_VIDEO
            }
            val cleanSchedule = scheduleLabel.trim().ifEmpty {
                if (startImmediately) "En direct maintenant" else "À planifier"
            }
            val cleanUrl = mediaUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val status = if (startImmediately) LiveSessionDoc.STATUS_LIVE else LiveSessionDoc.STATUS_SCHEDULED

            require(cleanTitle.length in 2..120) { "Le titre de la session doit contenir entre 2 et 120 caractères." }
            require(cleanSubject.length in 2..60) { "La matière doit contenir entre 2 et 60 caractères." }

            val sessionRef = db.collection("classrooms").document(classroom.id)
                .collection("live_sessions").document()
            val autoJitsiRoom = "https://meet.jit.si/Savoir-${classroom.id}-${sessionRef.id.take(8)}"
            val finalUrl = cleanUrl ?: autoJitsiRoom

            val members = (classroom.memberUids + uid + classroom.teacherUid).distinct().take(50)
            val payload = mapOf(
                "classroomId" to classroom.id,
                "hostUid" to uid,
                "hostName" to hostName.trim().take(80).ifEmpty { "Animateur" },
                "teacherUid" to classroom.teacherUid,
                "title" to cleanTitle,
                "subject" to cleanSubject,
                "sessionFormat" to validFormat,
                "status" to status,
                "scheduleLabel" to cleanSchedule.take(60),
                "mediaUrl" to finalUrl,
                "participantUids" to if (startImmediately) listOf(uid) else emptyList(),
                "handRaisedUids" to emptyList<String>(),
                "mutedUids" to emptyList<String>(),
                "cameraOnUids" to if (startImmediately && validFormat == LiveSessionDoc.FORMAT_VIDEO) listOf(uid) else emptyList(),
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            sessionRef.set(payload).await()

            val fmtLabel = if (validFormat == LiveSessionDoc.FORMAT_AUDIO_GROUP) "Audio groupé" else "Vidéo"
            val stateLabel = if (startImmediately) "démarrée" else "programmée ($cleanSchedule)"
            sendMessage(
                classroom = classroom,
                senderName = hostName,
                senderRole = hostRole,
                text = "Session $fmtLabel $stateLabel : « $cleanTitle » ($cleanSubject).",
                attachmentType = ChatMessageDoc.ATTACHMENT_SESSION,
                attachmentTitle = cleanTitle,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinLiveSession(
        classroomId: String,
        session: LiveSessionDoc,
        participantName: String = "Participant",
    ): Result<Boolean> {
        val docPath = "classrooms/$classroomId/live_sessions/${session.id}"
        return try {
            val uid = requireUserId()
            val joining = uid !in session.participantUids
            val docRef = db.collection("classrooms").document(classroomId)
                .collection("live_sessions").document(session.id)
            val updates = if (joining) {
                mapOf(
                    "participantUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                mapOf(
                    "participantUids" to FieldValue.arrayRemove(uid),
                    "handRaisedUids" to FieldValue.arrayRemove(uid),
                    "cameraOnUids" to FieldValue.arrayRemove(uid),
                    "mutedUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            docRef.update(updates).await()

            // Automatic attendance logging
            runCatching {
                val attRef = docRef.collection("attendance").document(uid)
                val existing = attRef.get().await()
                if (existing.exists()) {
                    attRef.update(
                        mapOf(
                            "status" to if (joining) AttendanceRecordDoc.STATUS_PRESENT else AttendanceRecordDoc.STATUS_LEFT,
                            "studentName" to participantName.trim().take(100).ifEmpty { "Participant" },
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else if (joining) {
                    attRef.set(
                        mapOf(
                            "classroomId" to classroomId,
                            "sessionId" to session.id,
                            "studentUid" to uid,
                            "studentName" to participantName.trim().take(100).ifEmpty { "Participant" },
                            "teacherUid" to session.teacherUid,
                            "status" to AttendanceRecordDoc.STATUS_PRESENT,
                            "joinedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            Result.success(joining)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchSessionAttendance(classroomId: String, sessionId: String): Result<List<AttendanceRecordDoc>> {
        val path = "classrooms/$classroomId/live_sessions/$sessionId/attendance"
        return try {
            requireUserId()
            val snap = db.collection("classrooms").document(classroomId)
                .collection("live_sessions").document(sessionId)
                .collection("attendance")
                .get()
                .await()
            val list = snap.toObjects(AttendanceRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.joinedAt ?: Timestamp(0, 0) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSessionControl(
        classroomId: String,
        sessionId: String,
        field: String,
        currentlyEnabled: Boolean,
    ): Result<Unit> {
        val docPath = "classrooms/$classroomId/live_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(field in setOf("handRaisedUids", "mutedUids", "cameraOnUids"))
            val op = if (currentlyEnabled) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.collection("classrooms").document(classroomId)
                .collection("live_sessions").document(sessionId)
                .update(
                    mapOf(
                        field to op,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSessionStatus(
        classroomId: String,
        sessionId: String,
        newStatus: String,
    ): Result<Unit> {
        val docPath = "classrooms/$classroomId/live_sessions/$sessionId"
        return try {
            requireUserId()
            require(newStatus in setOf(LiveSessionDoc.STATUS_LIVE, LiveSessionDoc.STATUS_ENDED))
            db.collection("classrooms").document(classroomId)
                .collection("live_sessions").document(sessionId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Assignments ---
    fun observeAssignments(classroomId: String, userId: String): Flow<List<AssignmentDoc>> = flow {
        val path = "classrooms/$classroomId/assignments"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("assignments")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AssignmentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun publishAssignment(
        classroom: ClassroomDoc,
        authorName: String,
        authorRole: String,
        title: String,
        subject: String,
        instructions: String,
        dueDateLabel: String,
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/assignments"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSubject = subject.trim().ifEmpty { classroom.subject }
            val cleanInstructions = instructions.trim()
            val cleanDue = dueDateLabel.trim().ifEmpty { "À définir" }

            require(cleanTitle.length in 2..120) { "Le titre du devoir doit contenir entre 2 et 120 caractères." }
            require(cleanSubject.length in 2..60) { "La matière doit contenir entre 2 et 60 caractères." }
            require(cleanInstructions.length in 5..4000) { "Les consignes doivent contenir au moins 5 caractères." }

            val members = (classroom.memberUids + uid + classroom.teacherUid).distinct().take(50)
            val payload = mapOf(
                "classroomId" to classroom.id,
                "authorUid" to uid,
                "authorName" to authorName.trim().take(80).ifEmpty { "Membre" },
                "teacherUid" to classroom.teacherUid,
                "title" to cleanTitle,
                "subject" to cleanSubject,
                "instructions" to cleanInstructions,
                "dueDateLabel" to cleanDue.take(60),
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            db.collection("classrooms").document(classroom.id)
                .collection("assignments").document()
                .set(payload)
                .await()

            sendMessage(
                classroom = classroom,
                senderName = authorName,
                senderRole = authorRole,
                text = "Nouveau devoir publié : « $cleanTitle » (échéance : $cleanDue).",
                attachmentType = ChatMessageDoc.ATTACHMENT_ASSIGNMENT,
                attachmentTitle = cleanTitle,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Submissions ---
    fun observeSubmissions(classroomId: String, userId: String): Flow<List<SubmissionDoc>> = flow {
        val path = "classrooms/$classroomId/submissions"
        emitAll(
            db.collection("classrooms").document(classroomId).collection("submissions")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubmissionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun submitAssignment(
        classroom: ClassroomDoc,
        assignment: AssignmentDoc,
        studentName: String,
        answerText: String,
        linkUrl: String?,
        attachmentName: String? = null,
        attachmentMime: String? = null,
        existingSubmissionId: String? = null,
    ): Result<Unit> {
        val basePath = "classrooms/${classroom.id}/submissions"
        return try {
            val uid = requireUserId()
            val cleanAnswer = answerText.trim()
            val cleanLink = linkUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val cleanAttName = attachmentName?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanAttMime = attachmentMime?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
            require(cleanAnswer.length in 2..8000) { "Votre réponse doit contenir entre 2 et 8000 caractères." }

            val colRef = db.collection("classrooms").document(classroom.id).collection("submissions")
            if (!existingSubmissionId.isNullOrBlank()) {
                val updates = mapOf(
                    "answerText" to cleanAnswer,
                    "linkUrl" to cleanLink,
                    "attachmentName" to cleanAttName,
                    "attachmentMime" to cleanAttMime,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                colRef.document(existingSubmissionId).update(updates).await()
            } else {
                val members = listOf(uid, classroom.teacherUid).distinct()
                val payload = mapOf(
                    "classroomId" to classroom.id,
                    "assignmentId" to assignment.id,
                    "assignmentTitle" to assignment.title.take(120),
                    "studentUid" to uid,
                    "studentName" to studentName.trim().take(80).ifEmpty { "Élève" },
                    "teacherUid" to classroom.teacherUid,
                    "answerText" to cleanAnswer,
                    "linkUrl" to cleanLink,
                    "attachmentName" to cleanAttName,
                    "attachmentMime" to cleanAttMime,
                    "status" to SubmissionDoc.STATUS_SUBMITTED,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                colRef.document().set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun gradeSubmission(
        classroomId: String,
        submissionId: String,
        grade: String,
        feedback: String,
    ): Result<Unit> {
        val docPath = "classrooms/$classroomId/submissions/$submissionId"
        return try {
            requireUserId()
            val cleanGrade = grade.trim().take(30)
            val cleanFeedback = feedback.trim().take(1000)
            require(cleanGrade.isNotEmpty()) { "Indiquez une note (ex. 16/20)." }

            val updates = mapOf(
                "status" to SubmissionDoc.STATUS_GRADED,
                "grade" to cleanGrade,
                "teacherFeedback" to cleanFeedback.ifEmpty { null },
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection("classrooms").document(classroomId)
                .collection("submissions").document(submissionId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Voluntary User Location Sharing ---
    suspend fun updateUserLocation(
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        updatedAtMillis: Long = System.currentTimeMillis(),
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Vous devez être connecté avec Google."))
        val docPath = "users/$uid"
        return try {
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                "Coordonnées GPS invalides."
            }
            val cleanLabel = locationLabel.trim().take(120)
            val updates = mutableMapOf<String, Any>(
                "latitude" to latitude,
                "longitude" to longitude,
                "locationShared" to true,
                "locationUpdatedAtMillis" to updatedAtMillis.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanLabel.isNotEmpty()) {
                updates["locationLabel"] = cleanLabel
            } else {
                updates["locationLabel"] = FieldValue.delete()
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearUserLocation(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Vous devez être connecté avec Google."))
        val docPath = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "locationShared" to false,
                    "latitude" to FieldValue.delete(),
                    "longitude" to FieldValue.delete(),
                    "locationLabel" to FieldValue.delete(),
                    "locationUpdatedAtMillis" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Study Invitations (Inviter des camarades / amis à étudier ensemble) ---
    fun observeStudyInvitations(userId: String): Flow<List<StudyInvitationDoc>> = flow {
        val path = "study_invitations"
        emitAll(
            db.collection("study_invitations")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyInvitationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StudyInvitationDoc> {
                                if (it.status == StudyInvitationDoc.STATUS_OPEN) 0 else 1
                            }.thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { e -> throw handleStreamError(e, OperationType.LIST, path, userId) }
        )
    }

    suspend fun createStudyInvitation(
        hostName: String,
        title: String,
        subject: String,
        studyTopic: String?,
        scheduleLabel: String,
        classroomCode: String?,
        invitedByNote: String?,
    ): Result<StudyInvitationDoc> {
        var docPath = "study_invitations"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanHostName = hostName.trim().take(100).ifEmpty { "Camarade" }
            val validSubject = if (subject in StudyInvitationDoc.SUBJECTS) subject else "Général"
            val cleanTopic = studyTopic?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanSchedule = scheduleLabel.trim().take(80).ifEmpty { "À convenir ensemble" }
            val cleanClassCode = classroomCode
                ?.trim()
                ?.uppercase()
                ?.replace(Regex("[^A-Z0-9_-]"), "")
                ?.take(24)
                ?.takeIf { it.length >= 4 }
            val cleanNote = invitedByNote?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            require(cleanTitle.length in 2..120) { "Le titre doit contenir entre 2 et 120 caractères." }

            val code = generateInviteCode()
            val meetingUrl = "https://meet.jit.si/Savoir-Etude-$code"
            val docRef = db.collection("study_invitations").document(code)
            docPath = docRef.path

            val payload = mapOf(
                "inviteCode" to code,
                "hostUid" to uid,
                "hostName" to cleanHostName,
                "title" to cleanTitle,
                "subject" to validSubject,
                "studyTopic" to cleanTopic,
                "scheduleLabel" to cleanSchedule,
                "meetingUrl" to meetingUrl,
                "classroomCode" to cleanClassCode,
                "invitedByNote" to cleanNote,
                "participantUids" to listOf(uid),
                "participantNames" to listOf(cleanHostName),
                "status" to StudyInvitationDoc.STATUS_OPEN,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            val created = StudyInvitationDoc(
                id = code,
                inviteCode = code,
                hostUid = uid,
                hostName = cleanHostName,
                title = cleanTitle,
                subject = validSubject,
                studyTopic = cleanTopic,
                scheduleLabel = cleanSchedule,
                meetingUrl = meetingUrl,
                classroomCode = cleanClassCode,
                invitedByNote = cleanNote,
                participantUids = listOf(uid),
                participantNames = listOf(cleanHostName),
                status = StudyInvitationDoc.STATUS_OPEN,
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinStudyInvitationByCode(rawCode: String, participantName: String): Result<StudyInvitationDoc> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (code.length < 4 || code.length > 24) {
            return Result.failure(IllegalArgumentException("Le code d’invitation doit contenir entre 4 et 24 caractères."))
        }
        val docPath = "study_invitations/$code"
        return try {
            val uid = requireUserId()
            val cleanName = participantName.trim().take(100).ifEmpty { "Camarade" }
            val docRef = db.collection("study_invitations").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Aucune invitation trouvée pour le code « $code »."))
            }
            val invite = snap.toObject(StudyInvitationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Impossible de lire cette invitation."))

            if (uid !in invite.participantUids) {
                if (invite.status != StudyInvitationDoc.STATUS_OPEN) {
                    return Result.failure(IllegalStateException("Cette séance d’étude est clôturée."))
                }
                if (invite.participantUids.size >= 50) {
                    return Result.failure(IllegalStateException("Cette séance a atteint sa limite de 50 participants."))
                }
                val updatedUids = (invite.participantUids + uid).distinct()
                val updatedNames = (invite.participantNames + cleanName).take(50)
                docRef.update(
                    mapOf(
                        "participantUids" to updatedUids,
                        "participantNames" to updatedNames,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                return Result.success(invite.copy(participantUids = updatedUids, participantNames = updatedNames))
            }
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveStudyInvitation(invite: StudyInvitationDoc, participantName: String): Result<Unit> {
        val docPath = "study_invitations/${invite.id}"
        return try {
            val uid = requireUserId()
            if (invite.hostUid == uid) {
                return Result.failure(IllegalStateException("L’organisateur ne peut pas quitter : clôturez ou supprimez l’invitation."))
            }
            val updatedUids = invite.participantUids.filter { it != uid }
            val updatedNames = invite.participantNames.toMutableList().apply {
                val idx = indexOfFirst { it.equals(participantName.trim(), ignoreCase = true) }
                if (idx >= 0) removeAt(idx)
            }
            db.collection("study_invitations").document(invite.id).update(
                mapOf(
                    "participantUids" to updatedUids,
                    "participantNames" to updatedNames.take(50),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setStudyInvitationStatus(inviteId: String, status: String): Result<Unit> {
        val docPath = "study_invitations/$inviteId"
        return try {
            requireUserId()
            val validStatus = if (status == StudyInvitationDoc.STATUS_CLOSED) {
                StudyInvitationDoc.STATUS_CLOSED
            } else {
                StudyInvitationDoc.STATUS_OPEN
            }
            db.collection("study_invitations").document(inviteId).update(
                mapOf(
                    "status" to validStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyInvitation(inviteId: String): Result<Unit> {
        val docPath = "study_invitations/$inviteId"
        return try {
            requireUserId()
            db.collection("study_invitations").document(inviteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..5).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "ETUD-$suffix"
    }

    private fun generateClassroomCode(subject: String): String {
        val prefix = subject.uppercase()
            .replace(Regex("[^A-Z]"), "")
            .take(4)
            .ifEmpty { "SAV" }
        val suffix = Random.nextInt(1000, 9999)
        return "$prefix$suffix"
    }
}
