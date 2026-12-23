package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AssignmentDoc
import com.example.data.cloud.AttendanceRecordDoc
import com.example.data.cloud.ChatMessageDoc
import com.example.data.cloud.ClassroomDoc
import com.example.data.cloud.LiveSessionDoc
import com.example.data.cloud.SharedCourseDoc
import com.example.data.cloud.StudyInvitationDoc
import com.example.data.cloud.SubmissionDoc
import com.example.data.cloud.UserProfile
import com.example.ui.ActiveClassroomFeed
import com.example.ui.ClassroomSection
import com.example.ui.ClassroomViewModel
import com.example.ui.CloudUiState
import com.example.ui.theme.SavoirExtras
import com.example.util.ExportHelper
import com.example.util.ShareHelper
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassroomScreen(
    viewModel: ClassroomViewModel,
    isOffline: Boolean = false,
    pendingChatCount: Int = 0,
    onEditProfile: () -> Unit,
    onSaveCourseOffline: (SharedCourseDoc) -> Unit,
    onSaveAllCoursesOffline: (List<SharedCourseDoc>) -> Unit = {},
    onQueueOfflineMessage: (classroomId: String, classroomTitle: String, senderName: String, senderRole: String, text: String) -> Unit = { _, _, _, _, _ -> },
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val classroomsState by viewModel.classroomsState.collectAsStateWithLifecycle()
    val selectedClassroomId by viewModel.selectedClassroomId.collectAsStateWithLifecycle()
    val selectedSection by viewModel.selectedSection.collectAsStateWithLifecycle()
    val activeFeedState by viewModel.activeFeedState.collectAsStateWithLifecycle()
    val invitationsState by viewModel.studyInvitationsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { onNotify(it) }
    }

    val profile = (profileState as? CloudUiState.Success)?.data
    val effectiveName = profile?.effectiveName?.ifBlank { viewModel.defaultDisplayName } ?: viewModel.defaultDisplayName
    val effectiveRole = profile?.role ?: UserProfile.ROLE_STUDENT
    val classrooms = (classroomsState as? CloudUiState.Success)?.data.orEmpty()
    val activeClassroom = classrooms.firstOrNull { it.id == selectedClassroomId } ?: classrooms.firstOrNull()

    var showCreateClassDialog by remember { mutableStateOf(false) }
    var showJoinClassDialog by remember { mutableStateOf(false) }
    var showShareCourseDialog by remember { mutableStateOf(false) }
    var showCreateSessionDialog by remember { mutableStateOf(false) }
    var readingCourse by remember { mutableStateOf<SharedCourseDoc?>(null) }
    var showCreateAssignmentDialog by remember { mutableStateOf(false) }
    var submittingAssignment by remember { mutableStateOf<Pair<AssignmentDoc, SubmissionDoc?>?>(null) }
    var gradingSubmission by remember { mutableStateOf<SubmissionDoc?>(null) }
    var attendanceSession by remember { mutableStateOf<LiveSessionDoc?>(null) }
    var attendanceRecords by remember { mutableStateOf<List<AttendanceRecordDoc>>(emptyList()) }
    var isLoadingAttendance by remember { mutableStateOf(false) }

    if (showCreateClassDialog) {
        CreateClassroomDialog(
            onDismiss = { showCreateClassDialog = false },
            onCreate = { title, subject, code ->
                viewModel.createClassroom(title, subject, code, effectiveName)
                showCreateClassDialog = false
            },
        )
    }

    if (showJoinClassDialog) {
        JoinClassroomDialog(
            onDismiss = { showJoinClassDialog = false },
            onJoin = { code ->
                viewModel.joinClassroom(code)
                showJoinClassDialog = false
            },
        )
    }

    if (showCreateSessionDialog && activeClassroom != null) {
        CreateLiveSessionDialog(
            defaultSubject = activeClassroom.subject,
            onDismiss = { showCreateSessionDialog = false },
            onCreate = { title, subject, format, schedule, startNow, url ->
                viewModel.createLiveSession(
                    classroom = activeClassroom,
                    hostName = effectiveName,
                    hostRole = effectiveRole,
                    title = title,
                    subject = subject,
                    sessionFormat = format,
                    scheduleLabel = schedule,
                    startImmediately = startNow,
                    mediaUrl = url,
                    onSuccess = { showCreateSessionDialog = false },
                )
            },
        )
    }

    if (showShareCourseDialog && activeClassroom != null) {
        ShareCourseDialog(
            defaultCategory = activeClassroom.subject,
            onDismiss = { showShareCourseDialog = false },
            onPublish = { title, category, courseFormat, summary, content, takeaway, url, attName, attMime ->
                viewModel.publishSharedCourse(
                    classroom = activeClassroom,
                    authorName = effectiveName,
                    authorRole = effectiveRole,
                    title = title,
                    category = category,
                    courseFormat = courseFormat,
                    summary = summary,
                    content = content,
                    keyTakeaway = takeaway,
                    resourceUrl = url,
                    attachmentName = attName,
                    attachmentMime = attMime,
                    onSuccess = { showShareCourseDialog = false },
                )
            },
        )
    }

    readingCourse?.let { course ->
        SharedCourseReaderDialog(
            course = course,
            onDismiss = { readingCourse = null },
            onSaveOffline = {
                onSaveCourseOffline(course)
                readingCourse = null
            },
        )
    }

    if (showCreateAssignmentDialog && activeClassroom != null) {
        CreateAssignmentDialog(
            defaultSubject = activeClassroom.subject,
            onDismiss = { showCreateAssignmentDialog = false },
            onPublish = { title, subject, instructions, dueDate ->
                viewModel.publishAssignment(
                    classroom = activeClassroom,
                    authorName = effectiveName,
                    authorRole = effectiveRole,
                    title = title,
                    subject = subject,
                    instructions = instructions,
                    dueDateLabel = dueDate,
                    onSuccess = { showCreateAssignmentDialog = false },
                )
            },
        )
    }

    submittingAssignment?.let { (assignment, existing) ->
        if (activeClassroom != null) {
            SubmitAssignmentDialog(
                assignment = assignment,
                existingSubmission = existing,
                onDismiss = { submittingAssignment = null },
                onSubmit = { answer, url, attName, attMime ->
                    viewModel.submitAssignment(
                        classroom = activeClassroom,
                        assignment = assignment,
                        studentName = effectiveName,
                        answerText = answer,
                        linkUrl = url,
                        attachmentName = attName,
                        attachmentMime = attMime,
                        existingSubmissionId = existing?.id,
                        onSuccess = { submittingAssignment = null },
                    )
                },
            )
        }
    }

    gradingSubmission?.let { submission ->
        if (activeClassroom != null) {
            GradeSubmissionDialog(
                submission = submission,
                onDismiss = { gradingSubmission = null },
                onSaveGrade = { grade, feedback ->
                    viewModel.gradeSubmission(
                        classroomId = activeClassroom.id,
                        submissionId = submission.id,
                        grade = grade,
                        feedback = feedback,
                        onSuccess = { gradingSubmission = null },
                    )
                },
            )
        }
    }

    attendanceSession?.let { session ->
        AttendanceDialog(
            sessionTitle = session.title,
            records = attendanceRecords,
            isLoading = isLoadingAttendance,
            onDismiss = { attendanceSession = null },
            onExportCsv = {
                ExportHelper.exportAttendanceCsvAndShare(context, session.title, attendanceRecords)
                    .onSuccess { onNotify("Feuille de présence exportée (CSV).") }
                    .onFailure { onNotify("Impossible d’exporter la feuille de présence.") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header + Profile role pill
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Classe Live",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Chat, sessions vidéo/audio, cours & devoirs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(50),
                    color = if (effectiveRole == UserProfile.ROLE_TEACHER) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.testTag("classroom_profile_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "Changer de rôle",
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (effectiveRole == UserProfile.ROLE_TEACHER) "Prof" else "Élève",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Classroom selector + create/join buttons
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(classrooms, key = { it.id }) { room ->
                    FilterChip(
                        selected = room.id == activeClassroom?.id,
                        onClick = { viewModel.selectClassroom(room.id) },
                        label = { Text(room.title, maxLines = 1) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
                item {
                    OutlinedButton(
                        onClick = { showJoinClassDialog = true },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("join_class_btn"),
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rejoindre")
                    }
                }
                item {
                    Button(
                        onClick = { showCreateClassDialog = true },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("create_class_btn"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Créer")
                    }
                }
            }
        }

        // Loading / error / empty states
        when (classroomsState) {
            is CloudUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }
            is CloudUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = (classroomsState as CloudUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                return@Column
            }
            is CloudUiState.Success -> {
                if (activeClassroom == null) {
                    var showEmptyInviteDialog by remember { mutableStateOf(false) }
                    var showEmptyJoinInviteDialog by remember { mutableStateOf(false) }
                    if (showEmptyInviteDialog) {
                        CreateStudyInviteDialog(
                            defaultClassroom = null,
                            onDismiss = { showEmptyInviteDialog = false },
                            onCreate = { title, subject, topic, schedule, classCode, note ->
                                showEmptyInviteDialog = false
                                viewModel.createStudyInvitation(
                                    hostName = effectiveName,
                                    title = title,
                                    subject = subject,
                                    studyTopic = topic,
                                    scheduleLabel = schedule,
                                    classroomCode = classCode,
                                    invitedByNote = note,
                                    onCreated = { created ->
                                        ShareHelper.shareStudyInvitation(context, created)
                                    },
                                )
                            },
                        )
                    }
                    if (showEmptyJoinInviteDialog) {
                        JoinStudyInviteDialog(
                            onDismiss = { showEmptyJoinInviteDialog = false },
                            onJoin = { code ->
                                showEmptyJoinInviteDialog = false
                                viewModel.joinStudyInvitation(code, effectiveName)
                            },
                        )
                    }
                    EmptyClassroomOnboarding(
                        displayName = effectiveName,
                        onPickRole = onEditProfile,
                        onCreate = { showCreateClassDialog = true },
                        onJoin = { showJoinClassDialog = true },
                        onInviteFriends = { showEmptyInviteDialog = true },
                        onJoinInvite = { showEmptyJoinInviteDialog = true },
                    )
                    return@Column
                }
            }
        }

        // Active classroom code strip
        val currentRoom = activeClassroom
        if (currentRoom != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeClassroom.subject} · ${activeClassroom.memberUids.size} membre(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Code : ${activeClassroom.id} · Prof. ${activeClassroom.teacherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        if (activeClassroom.teacherUid == viewModel.currentUserId) {
                            IconButton(
                                onClick = { viewModel.syncMembersNow(activeClassroom) },
                                modifier = Modifier.testTag("sync_members_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Synchroniser l’accès des élèves",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                ShareHelper.shareClassroomInvite(context, activeClassroom, effectiveName)
                                    .onFailure { onNotify("Impossible d’ouvrir le menu de partage.") }
                            },
                            modifier = Modifier.testTag("share_class_invite_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Inviter des camarades",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(activeClassroom.id))
                                onNotify("Code ${activeClassroom.id} copié !")
                            },
                            modifier = Modifier.testTag("copy_class_code_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copier le code",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Sub-tabs: Chat live | Sessions | Cours | Devoirs
            PrimaryTabRow(
                selectedTabIndex = selectedSection.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Tab(
                    selected = selectedSection == ClassroomSection.CHAT,
                    onClick = { viewModel.selectSection(ClassroomSection.CHAT) },
                    text = { Text("Chat", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_live_chat"),
                )
                Tab(
                    selected = selectedSection == ClassroomSection.SESSIONS,
                    onClick = { viewModel.selectSection(ClassroomSection.SESSIONS) },
                    text = { Text("Live", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_live_sessions"),
                )
                Tab(
                    selected = selectedSection == ClassroomSection.COURSES,
                    onClick = { viewModel.selectSection(ClassroomSection.COURSES) },
                    text = { Text("Cours", maxLines = 1) },
                    icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_shared_courses"),
                )
                Tab(
                    selected = selectedSection == ClassroomSection.ASSIGNMENTS,
                    onClick = { viewModel.selectSection(ClassroomSection.ASSIGNMENTS) },
                    text = { Text("Devoirs", maxLines = 1) },
                    icon = { Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_assignments"),
                )
                Tab(
                    selected = selectedSection == ClassroomSection.INVITES,
                    onClick = { viewModel.selectSection(ClassroomSection.INVITES) },
                    text = { Text("Amis", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_study_invites"),
                )
            }

            when (val feedState = activeFeedState) {
                is CloudUiState.Loading -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is CloudUiState.Error -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(feedState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is CloudUiState.Success -> {
                    val feed = feedState.data
                    when (selectedSection) {
                        ClassroomSection.CHAT -> LiveChatPane(
                            messages = feed.messages,
                            currentUserId = viewModel.currentUserId,
                            isOffline = isOffline,
                            pendingChatCount = pendingChatCount,
                            canModerateAll = isAdmin || currentRoom.teacherUid == viewModel.currentUserId,
                            onSendMessage = { text ->
                                if (isOffline) {
                                    onQueueOfflineMessage(currentRoom.id, currentRoom.title, effectiveName, effectiveRole, text)
                                } else {
                                    viewModel.sendMessage(currentRoom, effectiveName, effectiveRole, text)
                                }
                            },
                            onDeleteMessage = { msgId ->
                                viewModel.deleteMessage(currentRoom.id, msgId)
                            },
                            modifier = Modifier.weight(1f),
                        )

                        ClassroomSection.SESSIONS -> LiveSessionsPane(
                            sessions = feed.sessions,
                            currentUserId = viewModel.currentUserId,
                            isTeacher = currentRoom.teacherUid == viewModel.currentUserId,
                            isBusy = isBusy,
                            onCreateSession = { showCreateSessionDialog = true },
                            onToggleJoin = { session ->
                                viewModel.toggleJoinSession(currentRoom.id, session, effectiveName)
                            },
                            onToggleHandRaise = { session -> viewModel.toggleHandRaise(currentRoom.id, session) },
                            onToggleMute = { session -> viewModel.toggleMute(currentRoom.id, session) },
                            onToggleCamera = { session -> viewModel.toggleCamera(currentRoom.id, session) },
                            onStartSession = { session -> viewModel.startScheduledSession(currentRoom.id, session.id) },
                            onEndSession = { session -> viewModel.endLiveSession(currentRoom.id, session.id) },
                            onOpenAttendance = { session ->
                                attendanceSession = session
                                isLoadingAttendance = true
                                attendanceRecords = emptyList()
                                viewModel.loadSessionAttendance(currentRoom.id, session.id) { records ->
                                    attendanceRecords = records
                                    isLoadingAttendance = false
                                }
                            },
                            onNotify = onNotify,
                            modifier = Modifier.weight(1f),
                        )

                        ClassroomSection.COURSES -> SharedCoursesPane(
                            courses = feed.courses,
                            isBusy = isBusy,
                            onPublishClick = { showShareCourseDialog = true },
                            onSaveAllOffline = { onSaveAllCoursesOffline(feed.courses) },
                            onReadCourse = { readingCourse = it },
                            onSaveOffline = onSaveCourseOffline,
                            modifier = Modifier.weight(1f),
                        )

                        ClassroomSection.ASSIGNMENTS -> AssignmentsPane(
                            feed = feed,
                            classroom = currentRoom,
                            currentUserId = viewModel.currentUserId,
                            isTeacher = currentRoom.teacherUid == viewModel.currentUserId,
                            onPublishAssignment = { showCreateAssignmentDialog = true },
                            onSubmitAssignment = { assignment, existing ->
                                submittingAssignment = assignment to existing
                            },
                            onGradeSubmission = { submission ->
                                gradingSubmission = submission
                            },
                            modifier = Modifier.weight(1f),
                        )

                        ClassroomSection.INVITES -> StudyInvitesPane(
                            invitationsState = invitationsState,
                            activeClassroom = currentRoom,
                            currentUserId = viewModel.currentUserId,
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onCreateInvite = { title, subject, topic, schedule, classCode, note ->
                                viewModel.createStudyInvitation(
                                    hostName = effectiveName,
                                    title = title,
                                    subject = subject,
                                    studyTopic = topic,
                                    scheduleLabel = schedule,
                                    classroomCode = classCode,
                                    invitedByNote = note,
                                    onCreated = { created ->
                                        ShareHelper.shareStudyInvitation(context, created)
                                    },
                                )
                            },
                            onJoinInvite = { code -> viewModel.joinStudyInvitation(code, effectiveName) },
                            onJoinClassroomByCode = { code -> viewModel.joinClassroom(code) },
                            onLeaveInvite = { invite -> viewModel.leaveStudyInvitation(invite, effectiveName) },
                            onToggleInviteStatus = { invite ->
                                val next = if (invite.status == StudyInvitationDoc.STATUS_OPEN) {
                                    StudyInvitationDoc.STATUS_CLOSED
                                } else {
                                    StudyInvitationDoc.STATUS_OPEN
                                }
                                viewModel.setStudyInvitationStatus(invite.id, next)
                            },
                            onDeleteInvite = { invite -> viewModel.deleteStudyInvitation(invite.id) },
                            onNotify = onNotify,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyClassroomOnboarding(
    displayName: String,
    onPickRole: () -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onInviteFriends: () -> Unit,
    onJoinInvite: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = "Bienvenue, $displayName",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = "Créez une salle de classe, invitez des amis à étudier ensemble ou rejoignez un cours grâce à son code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onCreate,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Créer une classe")
                }
                OutlinedButton(
                    onClick = onJoin,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rejoindre avec un code")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onInviteFriends,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Inviter amis", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onJoinInvite,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Code étude", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onPickRole,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choisir mon rôle (Élève / Enseignant)")
                }
            }
        }
    }
}

@Composable
private fun LiveChatPane(
    messages: List<ChatMessageDoc>,
    currentUserId: String,
    isOffline: Boolean,
    pendingChatCount: Int,
    canModerateAll: Boolean,
    onSendMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.FRANCE) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Aucun message pour l’instant. Posez une question ou saluez la classe !",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            items(messages, key = { it.id.ifBlank { "${it.senderUid}_${it.text.hashCode()}" } }) { msg ->
                val isMine = msg.senderUid == currentUserId
                val isTeacher = msg.senderRole == UserProfile.ROLE_TEACHER
                val timeText = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "Envoi…"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp,
                        ),
                        color = when {
                            isMine -> MaterialTheme.colorScheme.primary
                            isTeacher -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = if (!isMine && !isTeacher) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier
                            .padding(
                                start = if (isMine) 48.dp else 0.dp,
                                end = if (isMine) 0.dp else 48.dp,
                            )
                            .widthIn(max = 560.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isMine) "Vous" else msg.senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMine) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = if (isTeacher) "Prof" else "Élève",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color(0xFFF3C689) else MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    text = "· $timeText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if ((isMine || canModerateAll) && msg.id.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Supprimer le message",
                                        tint = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDeleteMessage(msg.id) }
                                            .testTag("delete_chat_msg_${msg.id}"),
                                    )
                                }
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        if (isOffline || pendingChatCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = when {
                            pendingChatCount > 0 -> "$pendingChatCount message(s) en attente d’envoi dès le retour du réseau."
                            else -> "Mode hors-ligne : vos messages seront mis en file d’attente."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Écrire un message en live…") },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_chat_input"),
                )
                Surface(
                    shape = CircleShape,
                    color = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendMessage(draft)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.testTag("live_chat_send_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Envoyer",
                            tint = if (draft.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedCoursesPane(
    courses: List<SharedCourseDoc>,
    isBusy: Boolean,
    onPublishClick: () -> Unit,
    onSaveAllOffline: () -> Unit,
    onReadCourse: (SharedCourseDoc) -> Unit,
    onSaveOffline: (SharedCourseDoc) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPublishClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_share_course_dialog_btn"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Envoyer un cours à la classe")
                }
                if (courses.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onSaveAllOffline,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_all_shared_courses_btn"),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tout sauver hors-ligne (${courses.size})")
                    }
                }
            }
        }

        if (courses.isEmpty()) {
            item {
                Text(
                    "Aucun cours envoyé dans cette classe. Partagez une leçon ou une fiche de révision !",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        } else {
            items(courses, key = { it.id }) { course ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onReadCourse(course) },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = course.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                val isAudio = course.courseFormat == SharedCourseDoc.FORMAT_AUDIO_GROUP
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isAudio) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isAudio) Icons.Rounded.GraphicEq else Icons.Rounded.Videocam,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = if (isAudio) "Audio groupé" else "Vidéo",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Par ${course.authorName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = course.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!course.attachmentName.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = course.attachmentName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onReadCourse(course) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Lire")
                            }
                            Button(
                                onClick = { onSaveOffline(course) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hors-ligne")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignmentsPane(
    feed: ActiveClassroomFeed,
    classroom: ClassroomDoc,
    currentUserId: String,
    isTeacher: Boolean,
    onPublishAssignment: () -> Unit,
    onSubmitAssignment: (AssignmentDoc, SubmissionDoc?) -> Unit,
    onGradeSubmission: (SubmissionDoc) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(
                onClick = onPublishAssignment,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_create_assignment_btn"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Publier un devoir")
            }
        }

        if (feed.assignments.isEmpty()) {
            item {
                Text(
                    "Aucun devoir publié dans « ${classroom.title} ».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        } else {
            items(feed.assignments, key = { it.id }) { assignment ->
                val submissionsForThis = feed.submissions.filter { it.assignmentId == assignment.id }
                val mySubmission = submissionsForThis.firstOrNull { it.studentUid == currentUserId }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "Échéance : ${assignment.dueDateLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = assignment.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            text = assignment.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = assignment.instructions,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // Student submission status / CTA
                        if (!isTeacher) {
                            if (mySubmission != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (mySubmission.status == SubmissionDoc.STATUS_GRADED) {
                                        SavoirExtras.semantic.successContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = if (mySubmission.status == SubmissionDoc.STATUS_GRADED) {
                                                    "Corrigé · Note : ${mySubmission.grade ?: "—"}"
                                                } else "Rendu envoyé (en attente de correction)",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        if (!mySubmission.attachmentName.isNullOrBlank()) {
                                            Text(
                                                text = "Pièce jointe : ${mySubmission.attachmentName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        if (!mySubmission.teacherFeedback.isNullOrBlank()) {
                                            Text(
                                                text = "Prof : ${mySubmission.teacherFeedback}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                            if (mySubmission?.status != SubmissionDoc.STATUS_GRADED) {
                                Button(
                                    onClick = { onSubmitAssignment(assignment, mySubmission) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("submit_hw_btn_${assignment.id}"),
                                ) {
                                    Text(if (mySubmission != null) "Modifier mon rendu" else "Rendre ce devoir")
                                }
                            }
                        } else {
                            // Teacher sees all submissions for this assignment
                            Text(
                                text = "Rendus reçus (${submissionsForThis.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (submissionsForThis.isEmpty()) {
                                Text(
                                    text = "Aucun élève n’a encore rendu ce devoir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                submissionsForThis.forEach { sub ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sub.studentName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                Text(
                                                    text = if (sub.status == SubmissionDoc.STATUS_GRADED) {
                                                        "Noté : ${sub.grade ?: "—"}"
                                                    } else "À corriger",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (sub.status == SubmissionDoc.STATUS_GRADED) {
                                                        SavoirExtras.semantic.success
                                                    } else MaterialTheme.colorScheme.secondary,
                                                )
                                                if (!sub.attachmentName.isNullOrBlank()) {
                                                    Text(
                                                        text = "Fichier : ${sub.attachmentName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onGradeSubmission(sub) },
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                Text(if (sub.status == SubmissionDoc.STATUS_GRADED) "Modifier" else "Corriger")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
