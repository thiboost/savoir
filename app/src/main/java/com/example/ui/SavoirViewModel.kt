package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConnectivityObserver
import com.example.data.CourseEntity
import com.example.data.CourseRepository
import com.example.data.LessonEntity
import com.example.data.LessonNoteEntity
import com.example.data.PendingSyncEntity
import com.example.data.QuizAttemptEntity
import com.example.data.QuizQuestionEntity
import com.example.data.SavoirDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    HOME,
    COURSES,
    LIVE,
    AGENDA,
    OFFLINE,
}

sealed interface AppDestination {
    data class Tab(val tab: MainTab) : AppDestination
    data class CourseDetail(val courseId: String) : AppDestination
    data class LessonReader(val courseId: String, val lessonId: String) : AppDestination
    data class Quiz(val courseId: String, val isExamMode: Boolean = false) : AppDestination
}

data class CourseUiModel(
    val course: CourseEntity,
    val lessons: List<LessonEntity>,
    val questionCount: Int,
    val completedLessons: Int,
    val bestQuizScorePercent: Int?,
    val lastAttempt: QuizAttemptEntity?,
    val downloadProgress: Float?,
) {
    val totalLessons: Int get() = lessons.size
    val progressFraction: Float
        get() = if (totalLessons == 0) 0f else completedLessons.toFloat() / totalLessons.toFloat()
    val isDownloading: Boolean get() = downloadProgress != null
}

data class SavoirUiState(
    val isLoading: Boolean = true,
    val courses: List<CourseUiModel> = emptyList(),
    val questionsByCourse: Map<String, List<QuizQuestionEntity>> = emptyMap(),
    val quizAttempts: List<QuizAttemptEntity> = emptyList(),
    val notesByLesson: Map<String, LessonNoteEntity> = emptyMap(),
    val pendingSyncItems: List<PendingSyncEntity> = emptyList(),
    val deviceIsOnline: Boolean = true,
    val forceOfflineMode: Boolean = false,
    val readerFontScale: Float = 1.0f,
    val themeMode: String = CourseRepository.THEME_SYSTEM,
    val searchQuery: String = "",
    val selectedCategory: String = CATEGORY_ALL,
    val selectedSubSection: String = SUBSECTION_ALL,
    val selectedFormat: String = FORMAT_ALL,
    val selectedLevel: String = LEVEL_ALL,
    val showBookmarkedOnly: Boolean = false,
    val currentDestination: AppDestination = AppDestination.Tab(MainTab.HOME),
    val canNavigateBack: Boolean = false,
) {
    val isOffline: Boolean get() = forceOfflineMode || !deviceIsOnline

    val categories: List<String>
        get() = listOf(CATEGORY_ALL) + courses.map { it.course.category }.distinct().sorted()

    val itSubSections: List<String>
        get() = listOf(SUBSECTION_ALL) + CourseEntity.IT_SECTIONS

    val levels: List<String>
        get() = listOf(LEVEL_ALL, "Débutant", "Intermédiaire", "Avancé")

    val downloadedCourses: List<CourseUiModel>
        get() = courses.filter { it.course.isDownloaded }

    val totalDownloadedMb: Float
        get() = downloadedCourses.sumOf { it.course.sizeMb.toDouble() }.toFloat()

    val totalCatalogMb: Float
        get() = courses.sumOf { it.course.sizeMb.toDouble() }.toFloat()

    val totalXp: Int
        get() = quizAttempts.sumOf { it.xpEarned } +
            courses.sumOf { it.completedLessons * 15 }

    val totalCompletedLessons: Int
        get() = courses.sumOf { it.completedLessons }

    val totalLessonsCount: Int
        get() = courses.sumOf { it.totalLessons }

    val averageQuizScorePercent: Int?
        get() = if (quizAttempts.isEmpty()) null
        else quizAttempts.map { it.percentage }.average().toInt()

    val continueCourse: CourseUiModel?
        get() = courses
            .filter { !isOffline || it.course.isDownloaded }
            .sortedWith(
                compareByDescending<CourseUiModel> { it.completedLessons in 1 until it.totalLessons }
                    .thenByDescending { it.course.lastOpenedAt ?: 0L }
                    .thenByDescending { it.course.isDownloaded }
            )
            .firstOrNull()

    val filteredCourses: List<CourseUiModel>
        get() = courses.filter { item ->
            val matchesCategory = selectedCategory == CATEGORY_ALL || item.course.category == selectedCategory
            val matchesSubSection = selectedSubSection == SUBSECTION_ALL ||
                item.course.subSection.equals(selectedSubSection, ignoreCase = true)
            val matchesFormat = selectedFormat == FORMAT_ALL || item.course.format == selectedFormat
            val matchesLevel = selectedLevel == LEVEL_ALL || item.course.level == selectedLevel
            val matchesBookmark = !showBookmarkedOnly || item.course.isBookmarked
            val query = searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                item.course.title.contains(query, ignoreCase = true) ||
                item.course.subtitle.contains(query, ignoreCase = true) ||
                item.course.category.contains(query, ignoreCase = true) ||
                item.course.subSection.contains(query, ignoreCase = true) ||
                item.course.instructor.contains(query, ignoreCase = true)
            matchesCategory && matchesSubSection && matchesFormat && matchesLevel && matchesBookmark && matchesQuery
        }

    companion object {
        const val CATEGORY_ALL = "Tout"
        const val SUBSECTION_ALL = "Toutes sections"
        const val FORMAT_ALL = "all"
        const val LEVEL_ALL = "Tous niveaux"
    }
}

private data class LocalFilters(
    val searchQuery: String = "",
    val selectedCategory: String = SavoirUiState.CATEGORY_ALL,
    val selectedSubSection: String = SavoirUiState.SUBSECTION_ALL,
    val selectedFormat: String = SavoirUiState.FORMAT_ALL,
    val selectedLevel: String = SavoirUiState.LEVEL_ALL,
    val showBookmarkedOnly: Boolean = false,
)

class SavoirViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SavoirDatabase.getInstance(application)
    private val repository = CourseRepository(database.courseDao())
    private val connectivityObserver = ConnectivityObserver(application)

    private val filters = MutableStateFlow(LocalFilters())
    private val downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    private val backStack = MutableStateFlow<List<AppDestination>>(listOf(AppDestination.Tab(MainTab.HOME)))
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val coreDataFlow = combine(
        repository.allCourses,
        repository.allLessons,
        repository.allQuestions,
        repository.quizAttempts,
        repository.allNotes,
    ) { courses, lessons, questions, attempts, notes ->
        CoreDataBundle(courses, lessons, questions, attempts, notes)
    }

    private val prefsFlow = combine(
        connectivityObserver.observeIsOnline(),
        repository.forceOfflineMode,
        repository.readerFontScale,
        repository.themeMode,
        repository.pendingSyncItems,
    ) { deviceOnline, forceOffline, fontScale, themeMode, pendingSync ->
        PrefsBundle(deviceOnline, forceOffline, fontScale, themeMode, pendingSync)
    }

    val uiState: StateFlow<SavoirUiState> = combine(
        coreDataFlow,
        prefsFlow,
        filters,
        downloadProgress,
        backStack,
    ) { core, prefs, activeFilters, downloads, stack ->
        val lessonsByCourse = core.lessons.groupBy { it.courseId }
        val questionsByCourse = core.questions.groupBy { it.courseId }
        val attemptsByCourse = core.attempts.groupBy { it.courseId }

        val courseModels = core.courses.map { course ->
            val courseLessons = lessonsByCourse[course.id].orEmpty()
            val courseAttempts = attemptsByCourse[course.id].orEmpty()
            CourseUiModel(
                course = course,
                lessons = courseLessons,
                questionCount = questionsByCourse[course.id]?.size ?: 0,
                completedLessons = courseLessons.count { it.isCompleted },
                bestQuizScorePercent = courseAttempts.maxOfOrNull { it.percentage },
                lastAttempt = courseAttempts.firstOrNull(),
                downloadProgress = downloads[course.id],
            )
        }

        SavoirUiState(
            isLoading = core.courses.isEmpty(),
            courses = courseModels,
            questionsByCourse = questionsByCourse,
            quizAttempts = core.attempts,
            notesByLesson = core.notes.associateBy { it.lessonId },
            pendingSyncItems = prefs.pendingSync,
            deviceIsOnline = prefs.deviceOnline,
            forceOfflineMode = prefs.forceOffline,
            readerFontScale = prefs.fontScale,
            themeMode = prefs.themeMode,
            searchQuery = activeFilters.searchQuery,
            selectedCategory = activeFilters.selectedCategory,
            selectedSubSection = activeFilters.selectedSubSection,
            selectedFormat = activeFilters.selectedFormat,
            selectedLevel = activeFilters.selectedLevel,
            showBookmarkedOnly = activeFilters.showBookmarkedOnly,
            currentDestination = stack.lastOrNull() ?: AppDestination.Tab(MainTab.HOME),
            canNavigateBack = stack.size > 1,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavoirUiState(),
    )

    fun selectTab(tab: MainTab) {
        backStack.value = listOf(AppDestination.Tab(tab))
    }

    fun openCourse(courseId: String) {
        viewModelScope.launch {
            repository.markCourseOpened(courseId)
        }
        backStack.update { it + AppDestination.CourseDetail(courseId) }
    }

    fun openLesson(courseId: String, lessonId: String) {
        val state = uiState.value
        val model = state.courses.firstOrNull { it.course.id == courseId } ?: return
        if (state.isOffline && !model.course.isDownloaded) {
            emitMessage("Ce cours n’est pas téléchargé pour la lecture hors-ligne.")
            return
        }
        backStack.update { it + AppDestination.LessonReader(courseId, lessonId) }
    }

    fun openQuiz(courseId: String, isExamMode: Boolean = false) {
        val state = uiState.value
        val model = state.courses.firstOrNull { it.course.id == courseId } ?: return
        if (state.isOffline && !model.course.isDownloaded) {
            emitMessage("Téléchargez ce cours pour lancer le quiz hors-ligne.")
            return
        }
        backStack.update { it + AppDestination.Quiz(courseId, isExamMode) }
    }

    fun navigateBack() {
        backStack.update { stack ->
            if (stack.size > 1) stack.dropLast(1) else stack
        }
    }

    fun updateSearchQuery(query: String) {
        filters.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String) {
        filters.update {
            val resetSub = if (category != SavoirUiState.CATEGORY_ALL && category != "Informatique") {
                SavoirUiState.SUBSECTION_ALL
            } else {
                it.selectedSubSection
            }
            it.copy(selectedCategory = category, selectedSubSection = resetSub)
        }
    }

    fun selectSubSection(subSection: String) {
        filters.update { it.copy(selectedSubSection = subSection) }
    }

    fun selectFormat(format: String) {
        filters.update { it.copy(selectedFormat = format) }
    }

    fun selectLevel(level: String) {
        filters.update { it.copy(selectedLevel = level) }
    }

    fun toggleBookmarkedFilter() {
        filters.update { it.copy(showBookmarkedOnly = !it.showBookmarkedOnly) }
    }

    fun resetFilters() {
        filters.value = LocalFilters()
    }

    fun toggleBookmark(courseId: String) {
        val current = uiState.value.courses.firstOrNull { it.course.id == courseId } ?: return
        val newValue = !current.course.isBookmarked
        viewModelScope.launch {
            repository.setCourseBookmarked(courseId, newValue)
            emitMessage(if (newValue) "Cours ajouté aux favoris" else "Cours retiré des favoris")
        }
    }

    fun toggleOfflineDownload(courseId: String) {
        val state = uiState.value
        val model = state.courses.firstOrNull { it.course.id == courseId } ?: return
        if (model.isDownloading) return

        if (model.course.isDownloaded) {
            viewModelScope.launch {
                repository.setCourseDownloaded(courseId, false)
                emitMessage("Cours retiré du stockage hors-ligne")
            }
            return
        }

        if (state.isOffline) {
            emitMessage("Désactivez le mode hors-ligne pour télécharger ce cours.")
            return
        }

        viewModelScope.launch {
            val steps = listOf(0.18f, 0.42f, 0.68f, 0.90f, 1.0f)
            for (progress in steps) {
                downloadProgress.update { it + (courseId to progress) }
                delay(180L)
            }
            repository.setCourseDownloaded(courseId, true)
            downloadProgress.update { it - courseId }
            emitMessage("« ${model.course.title} » est prêt hors-ligne")
        }
    }

    fun downloadAllCourses() {
        val state = uiState.value
        if (state.isOffline) {
            emitMessage("Connexion requise pour tout télécharger.")
            return
        }
        val toDownload = state.courses.filter { !it.course.isDownloaded && !it.isDownloading }
        if (toDownload.isEmpty()) {
            emitMessage("Tous les cours sont déjà disponibles hors-ligne")
            return
        }
        viewModelScope.launch {
            for (item in toDownload) {
                downloadProgress.update { it + (item.course.id to 0.35f) }
                delay(160L)
                downloadProgress.update { it + (item.course.id to 0.85f) }
                delay(160L)
                repository.setCourseDownloaded(item.course.id, true)
                downloadProgress.update { it - item.course.id }
            }
            emitMessage("${toDownload.size} cours enregistrés pour le mode hors-ligne")
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            repository.clearAllDownloads()
            emitMessage("Stockage hors-ligne vidé")
        }
    }

    fun setForceOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setForceOfflineMode(enabled)
            emitMessage(
                if (enabled) "Mode hors-ligne activé — seuls vos cours enregistrés sont ouverts"
                else "Mode en ligne rétabli"
            )
        }
    }

    fun toggleLessonCompleted(lessonId: String, currentValue: Boolean) {
        viewModelScope.launch {
            repository.setLessonCompleted(lessonId, !currentValue)
            emitMessage(if (!currentValue) "Leçon marquée comme terminée" else "Leçon remise en cours")
        }
    }

    fun markLessonCompleted(lessonId: String) {
        viewModelScope.launch {
            repository.setLessonCompleted(lessonId, true)
        }
    }

    fun adjustReaderFontScale(delta: Float) {
        val next = (uiState.value.readerFontScale + delta).coerceIn(0.85f, 1.35f)
        viewModelScope.launch {
            repository.setReaderFontScale(next)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setCourseMediaUrl(courseId: String, mediaUrl: String) {
        viewModelScope.launch {
            repository.setCourseMediaUrl(courseId, mediaUrl)
            emitMessage("Média local associé au cours")
        }
    }

    fun saveLessonNote(lessonId: String, courseId: String, content: String) {
        viewModelScope.launch {
            repository.saveLessonNote(lessonId, courseId, content)
            emitMessage(if (content.isBlank()) "Note supprimée" else "Note personnelle enregistrée")
        }
    }

    fun enqueueOfflineChatMessage(
        classroomId: String,
        classroomTitle: String,
        text: String,
        senderName: String,
        senderRole: String,
    ) {
        viewModelScope.launch {
            repository.enqueueChatMessage(classroomId, classroomTitle, text, senderName, senderRole)
            emitMessage("Message mis en file d’attente hors-ligne")
        }
    }

    fun recordQuizResult(
        courseId: String,
        courseTitle: String,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int,
        isExamMode: Boolean = false,
        onXpAwarded: (Int) -> Unit = {},
    ) {
        viewModelScope.launch {
            val xp = repository.recordQuizAttempt(
                courseId = courseId,
                courseTitle = courseTitle,
                score = score,
                totalQuestions = totalQuestions,
                durationSeconds = durationSeconds,
                isExamMode = isExamMode,
            )
            repository.enqueueQuizResult(
                courseId = courseId,
                courseTitle = courseTitle,
                score = score,
                totalQuestions = totalQuestions,
                xpEarned = xp,
                isExamMode = isExamMode,
            )
            onXpAwarded(xp)
        }
    }

    fun flushSyncQueue(classroomViewModel: ClassroomViewModel) {
        if (uiState.value.isOffline) {
            emitMessage("Connexion requise pour synchroniser la file d’attente.")
            return
        }
        viewModelScope.launch {
            val items = repository.getPendingSyncSnapshot()
            if (items.isEmpty()) {
                emitMessage("Tout est déjà synchronisé")
                return@launch
            }
            var synced = 0
            for (item in items) {
                val res = when (item.type) {
                    PendingSyncEntity.TYPE_CHAT_MESSAGE -> classroomViewModel.sendQueuedChatMessage(
                        classroomId = item.targetId,
                        senderName = item.extraA,
                        senderRole = item.extraB,
                        text = item.payloadText,
                    )
                    PendingSyncEntity.TYPE_QUIZ_RESULT -> classroomViewModel.uploadSyncedQuizResult(
                        resultId = "local_${item.id}_${item.createdAt}",
                        courseId = item.targetId,
                        courseTitle = item.title,
                        score = item.intA,
                        totalQuestions = item.intB,
                        xpEarned = item.intC,
                        isExamMode = item.flag,
                    )
                    else -> Result.success(Unit)
                }
                if (res.isSuccess) {
                    repository.removePendingSync(item.id)
                    synced++
                } else {
                    repository.markPendingSyncError(item.id, res.exceptionOrNull()?.message ?: "Erreur réseau")
                }
            }
            if (synced > 0) {
                emitMessage("$synced élément(s) synchronisé(s) avec le cloud")
            } else {
                emitMessage("Synchronisation reportée — réessayez en ligne")
            }
        }
    }

    fun saveSharedCourseOffline(
        sharedId: String,
        title: String,
        summary: String,
        category: String,
        authorName: String,
        content: String,
        keyTakeaway: String,
        courseFormat: String,
        resourceUrl: String,
    ) {
        viewModelScope.launch {
            repository.importSharedCourseOffline(
                sharedId = sharedId,
                title = title,
                subtitle = summary,
                category = category,
                authorName = authorName,
                content = content,
                keyTakeaway = keyTakeaway,
                courseFormat = courseFormat,
                resourceUrl = resourceUrl,
            )
            emitMessage("« $title » enregistré pour la lecture hors-ligne")
        }
    }

    fun saveAllSharedCoursesOffline(items: List<com.example.data.cloud.SharedCourseDoc>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            items.forEach { shared ->
                repository.importSharedCourseOffline(
                    sharedId = shared.id.ifBlank { shared.title.hashCode().toString() },
                    title = shared.title,
                    subtitle = shared.summary,
                    category = shared.category,
                    authorName = shared.authorName,
                    content = shared.content,
                    keyTakeaway = shared.keyTakeaway,
                    courseFormat = shared.courseFormat,
                    resourceUrl = shared.resourceUrl.orEmpty(),
                )
            }
            emitMessage("${items.size} cours partagés enregistrés hors-ligne")
        }
    }

    suspend fun wipeAllUserLocalData() {
        repository.wipeAllUserLocalData()
    }

    fun showMessage(message: String) {
        emitMessage(message)
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    private data class CoreDataBundle(
        val courses: List<CourseEntity>,
        val lessons: List<LessonEntity>,
        val questions: List<QuizQuestionEntity>,
        val attempts: List<QuizAttemptEntity>,
        val notes: List<LessonNoteEntity>,
    )

    private data class PrefsBundle(
        val deviceOnline: Boolean,
        val forceOffline: Boolean,
        val fontScale: Float,
        val themeMode: String,
        val pendingSync: List<PendingSyncEntity>,
    )
}
