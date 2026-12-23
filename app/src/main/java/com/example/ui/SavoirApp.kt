package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.cloud.UserProfile
import com.example.ui.screens.ActivitiesAdminScreen
import com.example.ui.screens.ClassroomScreen
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonReaderScreen
import com.example.ui.screens.OfflineScreen
import com.example.ui.screens.ProfileSetupDialog
import com.example.ui.screens.QuizScreen

@Composable
fun SavoirApp(
    viewModel: SavoirViewModel,
    classroomViewModel: ClassroomViewModel,
    userProfile: UserProfile,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isAdmin by classroomViewModel.isAdmin.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditRegistrationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    // Automatically flush offline queue when connectivity returns
    LaunchedEffect(uiState.isOffline, uiState.pendingSyncItems.size) {
        if (!uiState.isOffline && uiState.pendingSyncItems.isNotEmpty()) {
            viewModel.flushSyncQueue(classroomViewModel)
        }
    }

    if (showEditRegistrationDialog) {
        ProfileSetupDialog(
            initialProfile = userProfile,
            defaultName = userDisplayName,
            onDismiss = { showEditRegistrationDialog = false },
            onSave = { fullName, age, city, neighborhood, employmentStatus, profession, maritalStatus, role, itTrack, mathLevel, physicsLevel, privacyAccepted ->
                classroomViewModel.saveFullProfile(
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
                    privacyConsentAccepted = privacyAccepted,
                    onSuccess = {
                        showEditRegistrationDialog = false
                        viewModel.showMessage("Fiche d’inscription mise à jour")
                    },
                )
            },
        )
    }

    val activeTab = (uiState.currentDestination as? AppDestination.Tab)?.tab

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (activeTab != null && !useNavigationRail) {
                    SavoirBottomBar(
                        activeTab = activeTab,
                        downloadedCount = uiState.downloadedCourses.size,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (activeTab != null && useNavigationRail) {
                    SavoirNavigationRail(
                        activeTab = activeTab,
                        downloadedCount = uiState.downloadedCourses.size,
                        onSelectTab = viewModel::selectTab,
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Crossfade(
                    targetState = uiState.currentDestination,
                    label = "screenCrossfade",
                    modifier = Modifier.weight(1f),
                ) { destination ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentMaxWidth = when (destination) {
                            is AppDestination.LessonReader, is AppDestination.Quiz -> 780.dp
                            is AppDestination.CourseDetail -> 920.dp
                            is AppDestination.Tab -> if (destination.tab == MainTab.LIVE) 1040.dp else 1200.dp
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = contentMaxWidth),
                        ) {
                    when (destination) {
                        is AppDestination.Tab -> when (destination.tab) {
                            MainTab.HOME -> HomeScreen(
                                uiState = uiState,
                                userProfile = userProfile,
                                onToggleOffline = { viewModel.setForceOfflineMode(!uiState.forceOfflineMode) },
                                onOpenCourse = viewModel::openCourse,
                                onOpenQuiz = viewModel::openQuiz,
                                onSeeAllCourses = { viewModel.selectTab(MainTab.COURSES) },
                                onOpenAgenda = { viewModel.selectTab(MainTab.AGENDA) },
                                onOpenOfflineManager = { viewModel.selectTab(MainTab.OFFLINE) },
                                onToggleBookmark = viewModel::toggleBookmark,
                                onToggleDownload = viewModel::toggleOfflineDownload,
                            )

                            MainTab.COURSES -> CoursesScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectSubSection = viewModel::selectSubSection,
                                onSelectFormat = viewModel::selectFormat,
                                onSelectLevel = viewModel::selectLevel,
                                onToggleBookmarkedFilter = viewModel::toggleBookmarkedFilter,
                                onResetFilters = viewModel::resetFilters,
                                onToggleOffline = { viewModel.setForceOfflineMode(!uiState.forceOfflineMode) },
                                onOpenCourse = viewModel::openCourse,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onToggleDownload = viewModel::toggleOfflineDownload,
                            )

                            MainTab.LIVE -> ClassroomScreen(
                                viewModel = classroomViewModel,
                                isOffline = uiState.isOffline,
                                pendingChatCount = uiState.pendingSyncItems.count {
                                    it.type == com.example.data.PendingSyncEntity.TYPE_CHAT_MESSAGE
                                },
                                onEditProfile = { showEditRegistrationDialog = true },
                                onSaveCourseOffline = { shared ->
                                    viewModel.saveSharedCourseOffline(
                                        sharedId = shared.id.ifBlank { shared.title.hashCode().toString() },
                                        title = shared.title,
                                        summary = shared.summary,
                                        category = shared.category,
                                        authorName = shared.authorName,
                                        content = shared.content,
                                        keyTakeaway = shared.keyTakeaway,
                                        courseFormat = shared.courseFormat,
                                        resourceUrl = shared.resourceUrl.orEmpty(),
                                    )
                                },
                                onSaveAllCoursesOffline = viewModel::saveAllSharedCoursesOffline,
                                onQueueOfflineMessage = { classId, classTitle, senderName, senderRole, text ->
                                    viewModel.enqueueOfflineChatMessage(
                                        classroomId = classId,
                                        classroomTitle = classTitle,
                                        text = text,
                                        senderName = senderName,
                                        senderRole = senderRole,
                                    )
                                },
                                onNotify = viewModel::showMessage,
                            )

                            MainTab.AGENDA -> ActivitiesAdminScreen(
                                viewModel = classroomViewModel,
                                currentUserProfile = userProfile,
                                onNotify = viewModel::showMessage,
                            )

                            MainTab.OFFLINE -> OfflineScreen(
                                uiState = uiState,
                                userProfile = userProfile,
                                isAdmin = isAdmin,
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                onEditRegistration = { showEditRegistrationDialog = true },
                                onSignOut = onSignOut,
                                onSetForceOffline = viewModel::setForceOfflineMode,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSyncNow = { viewModel.flushSyncQueue(classroomViewModel) },
                                onShareLocation = { lat, lon, label, ts ->
                                    classroomViewModel.updateUserLocation(lat, lon, label, ts)
                                },
                                onClearLocation = { classroomViewModel.clearUserLocation() },
                                onDeleteAccount = onDeleteAccount,
                                onNotify = viewModel::showMessage,
                                onDownloadAll = viewModel::downloadAllCourses,
                                onClearAll = viewModel::clearAllDownloads,
                                onOpenCourse = viewModel::openCourse,
                                onOpenQuiz = viewModel::openQuiz,
                                onRemoveDownload = viewModel::toggleOfflineDownload,
                                onBrowseCatalog = { viewModel.selectTab(MainTab.COURSES) },
                            )
                        }

                        is AppDestination.CourseDetail -> {
                            val item = uiState.courses.firstOrNull { it.course.id == destination.courseId }
                            if (item != null) {
                                CourseDetailScreen(
                                    item = item,
                                    isOffline = uiState.isOffline,
                                    studentName = userDisplayName,
                                    onBack = viewModel::navigateBack,
                                    onToggleBookmark = { viewModel.toggleBookmark(item.course.id) },
                                    onToggleDownload = { viewModel.toggleOfflineDownload(item.course.id) },
                                    onOpenLesson = { lessonId -> viewModel.openLesson(item.course.id, lessonId) },
                                    onStartQuiz = { isExamMode -> viewModel.openQuiz(item.course.id, isExamMode) },
                                    onAttachLocalMedia = { uri -> viewModel.setCourseMediaUrl(item.course.id, uri) },
                                    onOpenOfflineManager = { viewModel.selectTab(MainTab.OFFLINE) },
                                    onNotify = viewModel::showMessage,
                                )
                            }
                        }

                        is AppDestination.LessonReader -> {
                            val item = uiState.courses.firstOrNull { it.course.id == destination.courseId }
                            val lesson = item?.lessons?.firstOrNull { it.id == destination.lessonId }
                            if (item != null && lesson != null) {
                                val note = uiState.notesByLesson[lesson.id]
                                LessonReaderScreen(
                                    courseItem = item,
                                    lesson = lesson,
                                    fontScale = uiState.readerFontScale,
                                    noteText = note?.content.orEmpty(),
                                    noteUpdatedAt = note?.updatedAt,
                                    onSaveNote = { content -> viewModel.saveLessonNote(lesson.id, item.course.id, content) },
                                    onNotify = viewModel::showMessage,
                                    onBack = viewModel::navigateBack,
                                    onAdjustFontScale = viewModel::adjustReaderFontScale,
                                    onToggleComplete = { viewModel.toggleLessonCompleted(lesson.id, lesson.isCompleted) },
                                    onOpenNextLesson = { nextId ->
                                        viewModel.markLessonCompleted(lesson.id)
                                        viewModel.openLesson(item.course.id, nextId)
                                    },
                                    onStartQuiz = {
                                        viewModel.markLessonCompleted(lesson.id)
                                        viewModel.openQuiz(item.course.id)
                                    },
                                )
                            }
                        }

                        is AppDestination.Quiz -> {
                            val item = uiState.courses.firstOrNull { it.course.id == destination.courseId }
                            val questions = uiState.questionsByCourse[destination.courseId].orEmpty()
                            if (item != null) {
                                val alreadyPassedExam = uiState.quizAttempts.any {
                                    it.courseId == item.course.id && it.isExamMode && it.percentage >= 60
                                }
                                QuizScreen(
                                    course = item.course,
                                    questions = questions,
                                    isExamMode = destination.isExamMode,
                                    alreadyPassedExam = alreadyPassedExam,
                                    onBack = viewModel::navigateBack,
                                    onQuizCompleted = { score, total, seconds, onXp ->
                                        viewModel.recordQuizResult(
                                            courseId = item.course.id,
                                            courseTitle = item.course.title,
                                            score = score,
                                            totalQuestions = total,
                                            durationSeconds = seconds,
                                            isExamMode = destination.isExamMode,
                                            onXpAwarded = onXp,
                                        )
                                    },
                                )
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

@Composable
private fun SavoirBottomBar(
    activeTab: MainTab,
    downloadedCount: Int,
    onSelectTab: (MainTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        windowInsets = WindowInsets.navigationBars,
    ) {
        val itemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        NavigationBarItem(
            selected = activeTab == MainTab.HOME,
            onClick = { onSelectTab(MainTab.HOME) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.nav_home),
                )
            },
            label = { Text(stringResource(R.string.nav_home), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors,
            modifier = Modifier.testTag("nav_home"),
        )

        NavigationBarItem(
            selected = activeTab == MainTab.COURSES,
            onClick = { onSelectTab(MainTab.COURSES) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.COURSES) Icons.AutoMirrored.Rounded.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = stringResource(R.string.nav_courses),
                )
            },
            label = { Text(stringResource(R.string.nav_courses), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors,
            modifier = Modifier.testTag("nav_courses"),
        )

        NavigationBarItem(
            selected = activeTab == MainTab.LIVE,
            onClick = { onSelectTab(MainTab.LIVE) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.LIVE) Icons.Rounded.Forum else Icons.Outlined.Forum,
                    contentDescription = stringResource(R.string.nav_live),
                )
            },
            label = { Text(stringResource(R.string.nav_live), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors,
            modifier = Modifier.testTag("nav_live"),
        )

        NavigationBarItem(
            selected = activeTab == MainTab.AGENDA,
            onClick = { onSelectTab(MainTab.AGENDA) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.AGENDA) Icons.Rounded.EventNote else Icons.Outlined.EventNote,
                    contentDescription = stringResource(R.string.nav_agenda),
                )
            },
            label = { Text(stringResource(R.string.nav_agenda), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors,
            modifier = Modifier.testTag("nav_agenda"),
        )

        NavigationBarItem(
            selected = activeTab == MainTab.OFFLINE,
            onClick = { onSelectTab(MainTab.OFFLINE) },
            icon = {
                BadgedBox(
                    badge = {
                        if (downloadedCount > 0) {
                            Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                Text(downloadedCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (activeTab == MainTab.OFFLINE) Icons.Rounded.CloudDone else Icons.Outlined.CloudDone,
                        contentDescription = stringResource(R.string.nav_offline),
                    )
                }
            },
            label = { Text(stringResource(R.string.nav_offline), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors,
            modifier = Modifier.testTag("nav_offline"),
        )
    }
}

@Composable
private fun SavoirNavigationRail(
    activeTab: MainTab,
    downloadedCount: Int,
    onSelectTab: (MainTab) -> Unit,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        NavigationRailItem(
            selected = activeTab == MainTab.HOME,
            onClick = { onSelectTab(MainTab.HOME) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.nav_home),
                )
            },
            label = { Text(stringResource(R.string.nav_home)) },
        )
        NavigationRailItem(
            selected = activeTab == MainTab.COURSES,
            onClick = { onSelectTab(MainTab.COURSES) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.COURSES) Icons.AutoMirrored.Rounded.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = stringResource(R.string.nav_courses),
                )
            },
            label = { Text(stringResource(R.string.nav_courses)) },
        )
        NavigationRailItem(
            selected = activeTab == MainTab.LIVE,
            onClick = { onSelectTab(MainTab.LIVE) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.LIVE) Icons.Rounded.Forum else Icons.Outlined.Forum,
                    contentDescription = stringResource(R.string.nav_live),
                )
            },
            label = { Text(stringResource(R.string.nav_live)) },
        )
        NavigationRailItem(
            selected = activeTab == MainTab.AGENDA,
            onClick = { onSelectTab(MainTab.AGENDA) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.AGENDA) Icons.Rounded.EventNote else Icons.Outlined.EventNote,
                    contentDescription = stringResource(R.string.nav_agenda),
                )
            },
            label = { Text(stringResource(R.string.nav_agenda)) },
        )
        NavigationRailItem(
            selected = activeTab == MainTab.OFFLINE,
            onClick = { onSelectTab(MainTab.OFFLINE) },
            icon = {
                BadgedBox(
                    badge = {
                        if (downloadedCount > 0) {
                            Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                Text(downloadedCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (activeTab == MainTab.OFFLINE) Icons.Rounded.CloudDone else Icons.Outlined.CloudDone,
                        contentDescription = stringResource(R.string.nav_offline),
                    )
                }
            },
            label = { Text(stringResource(R.string.nav_offline)) },
        )
    }
}
