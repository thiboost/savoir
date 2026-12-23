package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.AssignmentDoc
import com.example.data.cloud.AttendanceRecordDoc
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.ChatMessageDoc
import com.example.data.cloud.ClassroomDoc
import com.example.data.cloud.ClassroomRepository
import com.example.data.cloud.LiveSessionDoc
import com.example.data.cloud.ScheduledActivityDoc
import com.example.data.cloud.SharedCourseDoc
import com.example.data.cloud.StudyInvitationDoc
import com.example.data.cloud.SubmissionDoc
import com.example.data.cloud.UserProfile
import com.example.data.cloud.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ClassroomSection {
    CHAT,
    SESSIONS,
    COURSES,
    ASSIGNMENTS,
    INVITES,
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class ActiveClassroomFeed(
    val messages: List<ChatMessageDoc> = emptyList(),
    val sessions: List<LiveSessionDoc> = emptyList(),
    val courses: List<SharedCourseDoc> = emptyList(),
    val assignments: List<AssignmentDoc> = emptyList(),
    val submissions: List<SubmissionDoc> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ClassroomViewModel(
    private val repository: ClassroomRepository,
    val currentUserId: String,
    val defaultDisplayName: String,
    val userEmail: String? = null,
    val isEmailVerified: Boolean = false,
) : ViewModel() {

    private val _selectedClassroomId = MutableStateFlow<String?>(null)
    val selectedClassroomId: StateFlow<String?> = _selectedClassroomId.asStateFlow()

    private val _selectedSection = MutableStateFlow(ClassroomSection.CHAT)
    val selectedSection: StateFlow<ClassroomSection> = _selectedSection.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _profileError = MutableStateFlow<String?>(null)
    val profileError: StateFlow<String?> = _profileError.asStateFlow()

    private val _isAdmin = MutableStateFlow(UserProfile.isVerifiedAdminEmail(userEmail, isEmailVerified))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val syncedMemberCounts = mutableMapOf<String, Int>()

    init {
        viewModelScope.launch {
            if (!_isAdmin.value) {
                val extraAdmin = repository.checkIsAdmin(currentUserId, userEmail, isEmailVerified)
                if (extraAdmin) {
                    _isAdmin.value = true
                }
            }
        }
    }

    private fun Throwable.unwrapFirestoreOrRethrow(): Throwable {
        val firestoreError = generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && this is CancellationException) {
            throw this
        }
        return firestoreError ?: this
    }

    val profileState: StateFlow<CloudUiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, CloudUiState<UserProfile?>> { CloudUiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreOrRethrow()
            emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CloudUiState.Loading,
        )

    val allUsersState: StateFlow<CloudUiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<CloudUiState<List<UserProfile>>>(CloudUiState.Success(emptyList()))
            } else {
                repository.observeAllUserProfiles(currentUserId)
                    .map<List<UserProfile>, CloudUiState<List<UserProfile>>> { CloudUiState.Success(it) }
                    .catch { error ->
                        val root = error.unwrapFirestoreOrRethrow()
                        emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = if (_isAdmin.value) CloudUiState.Loading else CloudUiState.Success(emptyList()),
        )

    val auditLogsState: StateFlow<CloudUiState<List<AuditLogDoc>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<CloudUiState<List<AuditLogDoc>>>(CloudUiState.Success(emptyList()))
            } else {
                repository.observeAuditLogs(currentUserId)
                    .map<List<AuditLogDoc>, CloudUiState<List<AuditLogDoc>>> { CloudUiState.Success(it) }
                    .catch { error ->
                        val root = error.unwrapFirestoreOrRethrow()
                        emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = if (_isAdmin.value) CloudUiState.Loading else CloudUiState.Success(emptyList()),
        )

    val activitiesState: StateFlow<CloudUiState<List<ScheduledActivityDoc>>> = repository.observeActivities(currentUserId)
        .map<List<ScheduledActivityDoc>, CloudUiState<List<ScheduledActivityDoc>>> { CloudUiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreOrRethrow()
            emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CloudUiState.Loading,
        )

    val studyInvitationsState: StateFlow<CloudUiState<List<StudyInvitationDoc>>> = repository.observeStudyInvitations(currentUserId)
        .map<List<StudyInvitationDoc>, CloudUiState<List<StudyInvitationDoc>>> { CloudUiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreOrRethrow()
            emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CloudUiState.Loading,
        )

    val classroomsState: StateFlow<CloudUiState<List<ClassroomDoc>>> = repository.observeClassrooms(currentUserId)
        .map<List<ClassroomDoc>, CloudUiState<List<ClassroomDoc>>> { list ->
            if (_selectedClassroomId.value == null && list.isNotEmpty()) {
                _selectedClassroomId.value = list.first().id
            } else if (_selectedClassroomId.value != null && list.none { it.id == _selectedClassroomId.value }) {
                _selectedClassroomId.value = list.firstOrNull()?.id
            }
            list.forEach { classroom ->
                if (classroom.teacherUid == currentUserId) {
                    val prev = syncedMemberCounts[classroom.id]
                    if (prev != classroom.memberUids.size && classroom.memberUids.size > 1) {
                        syncedMemberCounts[classroom.id] = classroom.memberUids.size
                        viewModelScope.launch {
                            repository.syncMemberAccessForTeacher(classroom)
                        }
                    }
                }
            }
            CloudUiState.Success(list)
        }
        .catch { error ->
            val root = error.unwrapFirestoreOrRethrow()
            emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CloudUiState.Loading,
        )

    val activeFeedState: StateFlow<CloudUiState<ActiveClassroomFeed>> = _selectedClassroomId
        .flatMapLatest { classId ->
            if (classId.isNullOrBlank()) {
                flowOf<CloudUiState<ActiveClassroomFeed>>(CloudUiState.Success(ActiveClassroomFeed()))
            } else {
                combine(
                    repository.observeMessages(classId, currentUserId),
                    repository.observeLiveSessions(classId, currentUserId),
                    repository.observeSharedCourses(classId, currentUserId),
                    repository.observeAssignments(classId, currentUserId),
                    repository.observeSubmissions(classId, currentUserId),
                ) { messages, sessions, courses, assignments, submissions ->
                    CloudUiState.Success(
                        ActiveClassroomFeed(
                            messages = messages,
                            sessions = sessions,
                            courses = courses,
                            assignments = assignments,
                            submissions = submissions,
                        )
                    ) as CloudUiState<ActiveClassroomFeed>
                }.catch { error ->
                    val root = error.unwrapFirestoreOrRethrow()
                    emit(CloudUiState.Error(friendlyFirestoreMessage(root)))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CloudUiState.Loading,
        )

    fun selectClassroom(classroomId: String) {
        _selectedClassroomId.value = classroomId
    }

    fun selectSection(section: ClassroomSection) {
        _selectedSection.value = section
    }

    fun saveFullProfile(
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
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _profileError.value = null
            repository.saveUserProfile(
                fullName = fullName,
                age = age,
                city = city,
                neighborhood = neighborhood,
                employmentStatus = employmentStatus,
                profession = profession,
                maritalStatus = maritalStatus,
                role = role,
                itTrack = itTrack,
                mathLevel = mathLevel,
                physicsLevel = physicsLevel,
                privacyConsentAccepted = privacyConsentAccepted,
            ).onSuccess {
                val label = if (role == UserProfile.ROLE_TEACHER) "Enseignant" else "Élève"
                _events.tryEmit("Inscription enregistrée ($label)")
                onSuccess()
            }.onFailure { error ->
                val msg = error.message ?: friendlyFirestoreMessage(error)
                _profileError.value = msg
                _events.tryEmit(msg)
            }
            _isBusy.value = false
        }
    }

    fun setUserSuspended(target: UserProfile, suspended: Boolean, actorName: String) {
        val uid = target.userId.ifBlank { target.id }
        viewModelScope.launch {
            repository.setUserSuspended(uid, target.effectiveName.ifBlank { uid }, suspended, actorName)
                .onSuccess {
                    _events.tryEmit(if (suspended) "Compte suspendu" else "Compte réactivé")
                }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun setUserVerified(target: UserProfile, verified: Boolean, actorName: String) {
        val uid = target.userId.ifBlank { target.id }
        viewModelScope.launch {
            repository.setUserVerified(uid, target.effectiveName.ifBlank { uid }, verified, actorName)
                .onSuccess {
                    _events.tryEmit(if (verified) "Profil vérifié" else "Badge vérifié retiré")
                }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteUserProfileAdmin(target: UserProfile, actorName: String) {
        val uid = target.userId.ifBlank { target.id }
        viewModelScope.launch {
            repository.deleteUserProfileAdmin(uid, target.effectiveName.ifBlank { uid }, actorName)
                .onSuccess { _events.tryEmit("Fiche participant supprimée") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    suspend fun deleteOwnProfileSuspend(): Result<Unit> = repository.deleteOwnProfile(currentUserId)

    fun createActivity(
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
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createActivity(
                title = title,
                activityType = activityType,
                subject = subject,
                subSection = subSection,
                targetLevel = targetLevel,
                format = format,
                dateLabel = dateLabel,
                scheduledAtMillis = scheduledAtMillis,
                durationMinutes = durationMinutes,
                description = description,
                resourceUrl = resourceUrl,
                createdByName = createdByName.ifBlank { defaultDisplayName },
            ).onSuccess {
                _events.tryEmit("Activité programmée !")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun updateActivityStatus(activityId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateActivityStatus(activityId, newStatus)
                .onSuccess {
                    _events.tryEmit("Statut mis à jour : ${ScheduledActivityDoc.statusLabel(newStatus)}")
                }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteActivity(activityId: String) {
        viewModelScope.launch {
            repository.deleteActivity(activityId)
                .onSuccess { _events.tryEmit("Activité supprimée") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun createClassroom(title: String, subject: String, customCode: String, displayName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createClassroom(
                title = title,
                subject = subject,
                teacherName = displayName.ifBlank { defaultDisplayName },
                requestedCode = customCode.ifBlank { null },
            ).onSuccess { code ->
                _selectedClassroomId.value = code
                _selectedSection.value = ClassroomSection.CHAT
                _events.tryEmit("Classe créée ! Code à partager : $code")
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun joinClassroom(code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinClassroomByCode(code)
                .onSuccess { joinedCode ->
                    _selectedClassroomId.value = joinedCode
                    _selectedSection.value = ClassroomSection.CHAT
                    _events.tryEmit("Vous avez rejoint la classe $joinedCode")
                }.onFailure { error ->
                    _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
                }
            _isBusy.value = false
        }
    }

    fun sendMessage(classroom: ClassroomDoc, senderName: String, senderRole: String, text: String) {
        viewModelScope.launch {
            repository.sendMessage(
                classroom = classroom,
                senderName = senderName.ifBlank { defaultDisplayName },
                senderRole = senderRole,
                text = text,
            ).onFailure { error ->
                _events.tryEmit(friendlyFirestoreMessage(error))
            }
        }
    }

    suspend fun sendQueuedChatMessage(classroomId: String, senderName: String, senderRole: String, text: String): Result<Unit> {
        val room = (classroomsState.value as? CloudUiState.Success)?.data?.firstOrNull { it.id == classroomId }
            ?: return Result.failure(IllegalStateException("Classe introuvable pour synchroniser le message."))
        return repository.sendMessage(room, senderName, senderRole, text)
    }

    suspend fun uploadSyncedQuizResult(
        resultId: String,
        courseId: String,
        courseTitle: String,
        score: Int,
        totalQuestions: Int,
        xpEarned: Int,
        isExamMode: Boolean,
    ): Result<Unit> = repository.uploadQuizResult(
        resultDocId = resultId,
        courseId = courseId,
        courseTitle = courseTitle,
        score = score,
        totalQuestions = totalQuestions,
        xpEarned = xpEarned,
        isExamMode = isExamMode,
    )

    fun deleteMessage(classroomId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(classroomId, messageId)
                .onSuccess { _events.tryEmit("Message supprimé") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun publishSharedCourse(
        classroom: ClassroomDoc,
        authorName: String,
        authorRole: String,
        title: String,
        category: String,
        courseFormat: String,
        summary: String,
        content: String,
        keyTakeaway: String,
        resourceUrl: String,
        attachmentName: String? = null,
        attachmentMime: String? = null,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishSharedCourse(
                classroom = classroom,
                authorName = authorName.ifBlank { defaultDisplayName },
                authorRole = authorRole,
                title = title,
                category = category,
                courseFormat = courseFormat,
                summary = summary,
                content = content,
                keyTakeaway = keyTakeaway,
                resourceUrl = resourceUrl.ifBlank { null },
                attachmentName = attachmentName,
                attachmentMime = attachmentMime,
            ).onSuccess {
                _events.tryEmit("Cours envoyé à la classe !")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun createLiveSession(
        classroom: ClassroomDoc,
        hostName: String,
        hostRole: String,
        title: String,
        subject: String,
        sessionFormat: String,
        scheduleLabel: String,
        startImmediately: Boolean,
        mediaUrl: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createLiveSession(
                classroom = classroom,
                hostName = hostName.ifBlank { defaultDisplayName },
                hostRole = hostRole,
                title = title,
                subject = subject,
                sessionFormat = sessionFormat,
                scheduleLabel = scheduleLabel,
                startImmediately = startImmediately,
                mediaUrl = mediaUrl.ifBlank { null },
            ).onSuccess {
                _events.tryEmit(
                    if (startImmediately) "Session en direct lancée !" else "Session programmée !"
                )
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun toggleJoinSession(classroomId: String, session: LiveSessionDoc, participantName: String = defaultDisplayName) {
        viewModelScope.launch {
            repository.toggleJoinLiveSession(classroomId, session, participantName)
                .onSuccess { joined ->
                    _events.tryEmit(if (joined) "Présence enregistrée · Session rejointe" else "Vous avez quitté la session")
                }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun loadSessionAttendance(
        classroomId: String,
        sessionId: String,
        onLoaded: (List<AttendanceRecordDoc>) -> Unit,
    ) {
        viewModelScope.launch {
            repository.fetchSessionAttendance(classroomId, sessionId)
                .onSuccess(onLoaded)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun toggleHandRaise(classroomId: String, session: LiveSessionDoc) {
        val raised = currentUserId in session.handRaisedUids
        viewModelScope.launch {
            repository.toggleSessionControl(classroomId, session.id, "handRaisedUids", raised)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun toggleMute(classroomId: String, session: LiveSessionDoc) {
        val muted = currentUserId in session.mutedUids
        viewModelScope.launch {
            repository.toggleSessionControl(classroomId, session.id, "mutedUids", muted)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun toggleCamera(classroomId: String, session: LiveSessionDoc) {
        val camOn = currentUserId in session.cameraOnUids
        viewModelScope.launch {
            repository.toggleSessionControl(classroomId, session.id, "cameraOnUids", camOn)
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun startScheduledSession(classroomId: String, sessionId: String) {
        viewModelScope.launch {
            repository.updateSessionStatus(classroomId, sessionId, LiveSessionDoc.STATUS_LIVE)
                .onSuccess { _events.tryEmit("Session passée en direct !") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun endLiveSession(classroomId: String, sessionId: String) {
        viewModelScope.launch {
            repository.updateSessionStatus(classroomId, sessionId, LiveSessionDoc.STATUS_ENDED)
                .onSuccess { _events.tryEmit("Session terminée") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun publishAssignment(
        classroom: ClassroomDoc,
        authorName: String,
        authorRole: String,
        title: String,
        subject: String,
        instructions: String,
        dueDateLabel: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishAssignment(
                classroom = classroom,
                authorName = authorName.ifBlank { defaultDisplayName },
                authorRole = authorRole,
                title = title,
                subject = subject,
                instructions = instructions,
                dueDateLabel = dueDateLabel,
            ).onSuccess {
                _events.tryEmit("Devoir publié en direct !")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun submitAssignment(
        classroom: ClassroomDoc,
        assignment: AssignmentDoc,
        studentName: String,
        answerText: String,
        linkUrl: String,
        attachmentName: String? = null,
        attachmentMime: String? = null,
        existingSubmissionId: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitAssignment(
                classroom = classroom,
                assignment = assignment,
                studentName = studentName.ifBlank { defaultDisplayName },
                answerText = answerText,
                linkUrl = linkUrl.ifBlank { null },
                attachmentName = attachmentName,
                attachmentMime = attachmentMime,
                existingSubmissionId = existingSubmissionId,
            ).onSuccess {
                _events.tryEmit(
                    if (existingSubmissionId != null) "Rendu mis à jour !" else "Devoir envoyé à l’enseignant !"
                )
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun gradeSubmission(
        classroomId: String,
        submissionId: String,
        grade: String,
        feedback: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.gradeSubmission(
                classroomId = classroomId,
                submissionId = submissionId,
                grade = grade,
                feedback = feedback,
            ).onSuccess {
                _events.tryEmit("Note envoyée en temps réel à l’élève !")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun syncMembersNow(classroom: ClassroomDoc) {
        viewModelScope.launch {
            repository.syncMemberAccessForTeacher(classroom)
                .onSuccess { count ->
                    _events.tryEmit(
                        if (count > 0) "Accès synchronisé pour $count éléments"
                        else "Tous les élèves ont déjà accès à l’historique"
                    )
                }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun updateUserLocation(latitude: Double, longitude: Double, label: String, updatedAtMillis: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserLocation(latitude, longitude, label, updatedAtMillis)
                .onSuccess { _events.tryEmit("Position approximative enregistrée") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
            _isBusy.value = false
        }
    }

    fun clearUserLocation() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.clearUserLocation()
                .onSuccess { _events.tryEmit("Position supprimée de votre fiche") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
            _isBusy.value = false
        }
    }

    fun createStudyInvitation(
        hostName: String,
        title: String,
        subject: String,
        studyTopic: String,
        scheduleLabel: String,
        classroomCode: String?,
        invitedByNote: String,
        onCreated: (StudyInvitationDoc) -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createStudyInvitation(
                hostName = hostName.ifBlank { defaultDisplayName },
                title = title,
                subject = subject,
                studyTopic = studyTopic.ifBlank { null },
                scheduleLabel = scheduleLabel,
                classroomCode = classroomCode,
                invitedByNote = invitedByNote.ifBlank { null },
            ).onSuccess { created ->
                _events.tryEmit("Invitation créée ! Code : ${created.inviteCode}")
                onCreated(created)
            }.onFailure { error ->
                _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
            }
            _isBusy.value = false
        }
    }

    fun joinStudyInvitation(code: String, participantName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinStudyInvitationByCode(code, participantName.ifBlank { defaultDisplayName })
                .onSuccess { invite ->
                    _events.tryEmit("Vous avez rejoint « ${invite.title} »")
                    onSuccess()
                }.onFailure { error ->
                    _events.tryEmit(error.message ?: friendlyFirestoreMessage(error))
                }
            _isBusy.value = false
        }
    }

    fun leaveStudyInvitation(invite: StudyInvitationDoc, participantName: String) {
        viewModelScope.launch {
            repository.leaveStudyInvitation(invite, participantName.ifBlank { defaultDisplayName })
                .onSuccess { _events.tryEmit("Vous avez quitté la séance") }
                .onFailure { _events.tryEmit(errorMessageOrFriendly(it)) }
        }
    }

    fun setStudyInvitationStatus(inviteId: String, status: String) {
        viewModelScope.launch {
            repository.setStudyInvitationStatus(inviteId, status)
                .onSuccess {
                    _events.tryEmit(
                        if (status == StudyInvitationDoc.STATUS_CLOSED) "Invitation clôturée" else "Invitation rouverte"
                    )
                }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    fun deleteStudyInvitation(inviteId: String) {
        viewModelScope.launch {
            repository.deleteStudyInvitation(inviteId)
                .onSuccess { _events.tryEmit("Invitation supprimée") }
                .onFailure { _events.tryEmit(friendlyFirestoreMessage(it)) }
        }
    }

    private fun errorMessageOrFriendly(error: Throwable): String =
        error.message?.takeIf { it.isNotBlank() } ?: friendlyFirestoreMessage(error)

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
