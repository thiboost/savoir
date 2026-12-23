package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.ScheduledActivityDoc
import com.example.data.cloud.UserProfile
import com.example.ui.ClassroomViewModel
import com.example.ui.CloudUiState
import com.example.ui.theme.SavoirExtras
import com.example.util.ExportHelper
import com.example.util.LocationHelper
import com.example.util.ReminderHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ActivitiesAdminScreen(
    viewModel: ClassroomViewModel,
    currentUserProfile: UserProfile,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateActivityDialog by remember { mutableStateOf(false) }
    var activityToDelete by remember { mutableStateOf<ScheduledActivityDoc?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { onNotify(it) }
    }

    if (showCreateActivityDialog) {
        CreateActivityDialog(
            onDismiss = { showCreateActivityDialog = false },
            onCreate = { title, type, subject, subSection, targetLevel, format, dateLabel, scheduledAtMillis, duration, description, url ->
                viewModel.createActivity(
                    title = title,
                    activityType = type,
                    subject = subject,
                    subSection = subSection,
                    targetLevel = targetLevel,
                    format = format,
                    dateLabel = dateLabel,
                    scheduledAtMillis = scheduledAtMillis,
                    durationMinutes = duration,
                    description = description,
                    resourceUrl = url,
                    createdByName = currentUserProfile.effectiveName,
                    onSuccess = {
                        showCreateActivityDialog = false
                    },
                )
            },
        )
    }

    activityToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { activityToDelete = null },
            title = { Text("Supprimer cette activité ?") },
            text = { Text("« ${target.title} » sera retirée du calendrier pour tous les participants.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteActivity(target.id)
                        activityToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { activityToDelete = null }) { Text("Annuler") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAdmin) "Agenda & Admin" else "Agenda",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isAdmin) "Programmez les activités et consultez les inscrits"
                    else "Examens, devoirs, TP, ateliers et conférences",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isAdmin) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Administrateur",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Admin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Activités") },
                    modifier = Modifier.testTag("agenda_tab_activities"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Participants") },
                    modifier = Modifier.testTag("agenda_tab_participants"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Journal") },
                    modifier = Modifier.testTag("agenda_tab_audit"),
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Carte") },
                    modifier = Modifier.testTag("agenda_tab_locations"),
                )
            }
        }

        when {
            isAdmin && selectedTab == 1 -> AdminParticipantsPane(
                state = allUsersState,
                currentAdminUid = viewModel.currentUserId,
                onSetVerified = { target, verified ->
                    viewModel.setUserVerified(target, verified, currentUserProfile.effectiveName)
                },
                onSetSuspended = { target, suspended ->
                    viewModel.setUserSuspended(target, suspended, currentUserProfile.effectiveName)
                },
                onDeleteUser = { target ->
                    viewModel.deleteUserProfileAdmin(target, currentUserProfile.effectiveName)
                },
                onNotify = onNotify,
            )
            isAdmin && selectedTab == 2 -> AdminAuditLogsPane(state = auditLogsState)
            isAdmin && selectedTab == 3 -> AdminLocationsPane(state = allUsersState, onNotify = onNotify)
            else -> ActivitiesListPane(
                state = activitiesState,
                isAdmin = isAdmin,
                onScheduleClick = { showCreateActivityDialog = true },
                onUpdateStatus = { id, status -> viewModel.updateActivityStatus(id, status) },
                onDeleteClick = { activityToDelete = it },
                onNotify = onNotify,
            )
        }
    }
}

@Composable
private fun ActivitiesListPane(
    state: CloudUiState<List<ScheduledActivityDoc>>,
    isAdmin: Boolean,
    onScheduleClick: () -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onDeleteClick: (ScheduledActivityDoc) -> Unit,
    onNotify: (String) -> Unit,
) {
    var selectedTypeFilter by remember { mutableStateOf("all") }
    var showCalendarView by remember { mutableStateOf(false) }
    var displayedMonth by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        )
    }
    var selectedDayKey by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoCol = maxWidth >= 720.dp
        val horizontalPad = if (maxWidth >= 600.dp) 24.dp else 18.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        if (isAdmin) {
            item {
                Button(
                    onClick = onScheduleClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_schedule_activity_btn"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Programmer examen, devoir ou activité")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = !showCalendarView,
                    onClick = {
                        showCalendarView = false
                        selectedDayKey = null
                    },
                    label = { Text("Liste") },
                    leadingIcon = { Icon(Icons.Rounded.EventNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("agenda_view_list_chip"),
                )
                FilterChip(
                    selected = showCalendarView,
                    onClick = { showCalendarView = true },
                    label = { Text("Calendrier") },
                    leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("agenda_view_calendar_chip"),
                )
                if (selectedDayKey != null) {
                    TextButton(onClick = { selectedDayKey = null }) {
                        Text("Tous les jours")
                    }
                }
            }
        }

        if (showCalendarView && state is CloudUiState.Success) {
            item {
                MonthlyCalendarCard(
                    displayedMonth = displayedMonth,
                    activities = state.data,
                    selectedDayKey = selectedDayKey,
                    onPreviousMonth = {
                        displayedMonth = (displayedMonth.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                    },
                    onNextMonth = {
                        displayedMonth = (displayedMonth.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                    },
                    onSelectDay = { key ->
                        selectedDayKey = if (selectedDayKey == key) null else key
                    },
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedTypeFilter == "all",
                        onClick = { selectedTypeFilter = "all" },
                        label = { Text("Tout") },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
                items(ScheduledActivityDoc.ACTIVITY_TYPES) { (key, label) ->
                    FilterChip(
                        selected = selectedTypeFilter == key,
                        onClick = { selectedTypeFilter = key },
                        label = { Text(label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        }

        when (state) {
            is CloudUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is CloudUiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            is CloudUiState.Success -> {
                val filteredByType = if (selectedTypeFilter == "all") {
                    state.data
                } else {
                    state.data.filter { it.activityType == selectedTypeFilter }
                }
                val filtered = if (selectedDayKey == null) {
                    filteredByType
                } else {
                    filteredByType.filter { act ->
                        act.scheduledAtMillis?.let { dayKeyFromMillis(it) } == selectedDayKey
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(38.dp),
                                )
                                Text(
                                    text = "Aucune activité programmée",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (isAdmin) "Utilisez le bouton ci-dessus pour planifier un examen, devoir, TP, atelier, révision ou conférence."
                                    else "Les prochains examens, devoirs et ateliers apparaîtront ici dès leur publication.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    val cols = if (isTwoCol) 2 else 1
                    val rows = filtered.chunked(cols)
                    items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            rowItems.forEach { activity ->
                                ScheduledActivityCard(
                                    activity = activity,
                                    isAdmin = isAdmin,
                                    onUpdateStatus = { status -> onUpdateStatus(activity.id, status) },
                                    onDeleteClick = { onDeleteClick(activity) },
                                    onNotify = onNotify,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduledActivityCard(
    activity: ScheduledActivityDoc,
    isAdmin: Boolean,
    onUpdateStatus: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingReminderActivity by remember { mutableStateOf<ScheduledActivityDoc?>(null) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingReminderActivity
        pendingReminderActivity = null
        if (granted && pending != null) {
            val msg = ReminderHelper.scheduleActivityReminder(context, pending)
            onNotify(msg)
        } else if (!granted) {
            onNotify("Autorisation de notification refusée.")
        }
    }
    val statusBg = when (activity.status) {
        ScheduledActivityDoc.STATUS_ONGOING -> SavoirExtras.semantic.successContainer
        ScheduledActivityDoc.STATUS_COMPLETED -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val statusFg = when (activity.status) {
        ScheduledActivityDoc.STATUS_ONGOING -> SavoirExtras.semantic.onSuccessContainer
        ScheduledActivityDoc.STATUS_COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("activity_card_${activity.id}"),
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = ScheduledActivityDoc.typeLabel(activity.activityType),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusBg,
                    ) {
                        Text(
                            text = ScheduledActivityDoc.statusLabel(activity.status),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (isAdmin) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer l’activité",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = activity.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )

            val meta = buildList {
                add(activity.subject)
                if (!activity.subSection.isNullOrBlank()) add(activity.subSection)
                add(activity.targetLevel)
                add(ScheduledActivityDoc.formatLabel(activity.format))
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${activity.dateLabel} · ${activity.durationMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = activity.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (ReminderHelper.hasNotificationPermission(context)) {
                            val msg = ReminderHelper.scheduleActivityReminder(context, activity)
                            onNotify(msg)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pendingReminderActivity = activity
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("activity_remind_btn_${activity.id}"),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rappel")
                }

                OutlinedButton(
                    onClick = {
                        ReminderHelper.addActivityToSystemCalendar(context, activity)
                            .onFailure { onNotify("Aucune application d’agenda trouvée.") }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("activity_calendar_btn_${activity.id}"),
                ) {
                    Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Agenda")
                }

                if (!activity.resourceUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            val url = activity.resourceUrl.trim()
                            if (url.startsWith("https://") || url.startsWith("http://")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                }.onFailure {
                                    onNotify("Impossible d’ouvrir ce lien sur l’appareil.")
                                }
                            } else {
                                onNotify("Lien invalide (doit commencer par https://).")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ouvrir le lien")
                    }
                }
            }

            if (isAdmin) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        ScheduledActivityDoc.STATUS_SCHEDULED to "Programmé",
                        ScheduledActivityDoc.STATUS_ONGOING to "En cours",
                        ScheduledActivityDoc.STATUS_COMPLETED to "Terminé",
                    ).forEach { (statusKey, label) ->
                        FilterChip(
                            selected = activity.status == statusKey,
                            onClick = {
                                if (activity.status != statusKey) onUpdateStatus(statusKey)
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    displayedMonth: Calendar,
    activities: List<ScheduledActivityDoc>,
    selectedDayKey: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (String) -> Unit,
) {
    val monthFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.FRANCE) }
    val monthTitle = remember(displayedMonth.timeInMillis) {
        monthFormatter.format(displayedMonth.time).replaceFirstChar { it.uppercase() }
    }
    val dayKeysWithEvents = remember(activities) {
        activities.mapNotNull { it.scheduledAtMillis?.let(::dayKeyFromMillis) }.toSet()
    }
    val year = displayedMonth.get(Calendar.YEAR)
    val month = displayedMonth.get(Calendar.MONTH)
    val daysInMonth = displayedMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = (displayedMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday = 0

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mois précédent")
                }
                Text(monthTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mois suivant")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7
            for (weekStart in 0 until totalCells step 7) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (col in 0 until 7) {
                        val dayNum = weekStart + col - firstDayOfWeek + 1
                        if (dayNum in 1..daysInMonth) {
                            val key = "%04d-%02d-%02d".format(year, month + 1, dayNum)
                            val hasEvent = key in dayKeysWithEvents
                            val isSelected = key == selectedDayKey
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            hasEvent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                    )
                                    .clickable { onSelectDay(key) }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (hasEvent || isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (hasEvent) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun dayKeyFromMillis(millis: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
}

@Composable
private fun AdminParticipantsPane(
    state: CloudUiState<List<UserProfile>>,
    currentAdminUid: String,
    onSetVerified: (UserProfile, Boolean) -> Unit,
    onSetSuspended: (UserProfile, Boolean) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var userToDelete by remember { mutableStateOf<UserProfile?>(null) }

    userToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Supprimer cette fiche ?") },
            text = { Text("La fiche de « ${target.effectiveName} » sera supprimée définitivement.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(target)
                        userToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) { Text("Annuler") }
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoCol = maxWidth >= 720.dp
        val horizontalPad = if (maxWidth >= 600.dp) 24.dp else 18.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        when (state) {
            is CloudUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is CloudUiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            is CloudUiState.Success -> {
                val users = state.data
                val studentCount = users.count { it.role == UserProfile.ROLE_STUDENT }
                val teacherCount = users.count { it.role == UserProfile.ROLE_TEACHER }
                val employedCount = users.count { it.employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED }
                val suspendedCount = users.count { it.isSuspended }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryChip(label = "Inscrits", value = "${users.size}", modifier = Modifier.weight(1f))
                        SummaryChip(label = "Élèves", value = "$studentCount", modifier = Modifier.weight(1f))
                        SummaryChip(label = "Profs", value = "$teacherCount", modifier = Modifier.weight(1f))
                        SummaryChip(label = "Suspendus", value = "$suspendedCount", modifier = Modifier.weight(1f))
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            ExportHelper.exportUsersCsvAndShare(context, users)
                                .onSuccess { onNotify("Export CSV prêt à partager (${users.size} fiches).") }
                                .onFailure { onNotify("Impossible d’exporter le CSV.") }
                        },
                        enabled = users.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_export_users_csv_btn"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exporter les participants (CSV)")
                    }
                }

                if (users.isNotEmpty()) {
                    item {
                        AdminStatsBreakdownCard(users = users, employedCount = employedCount)
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Chercher nom, ville, quartier, profession, IT…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_users_search_input"),
                    )
                }

                val q = searchQuery.trim()
                val filtered = if (q.isEmpty()) users else users.filter { u ->
                    u.effectiveName.contains(q, ignoreCase = true) ||
                        u.city.contains(q, ignoreCase = true) ||
                        u.neighborhood.contains(q, ignoreCase = true) ||
                        (u.profession?.contains(q, ignoreCase = true) == true) ||
                        u.itTrack.contains(q, ignoreCase = true) ||
                        u.mathLevel.contains(q, ignoreCase = true) ||
                        u.physicsLevel.contains(q, ignoreCase = true)
                }

                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "Aucun participant trouvé.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                } else {
                    val cols = if (isTwoCol) 2 else 1
                    val rows = filtered.chunked(cols)
                    items(rows, key = { row -> row.joinToString("_") { it.id.ifBlank { it.userId } } }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            rowItems.forEach { user ->
                                val isSelf = user.userId == currentAdminUid || user.id == currentAdminUid
                                AdminUserDetailCard(
                                    profile = user,
                                    canModerate = !isSelf,
                                    onToggleVerified = { onSetVerified(user, !user.isVerifiedMember) },
                                    onToggleSuspended = { onSetSuspended(user, !user.isSuspended) },
                                    onDelete = { userToDelete = user },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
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
private fun AdminStatsBreakdownCard(users: List<UserProfile>, employedCount: Int) {
    val total = users.size.coerceAtLeast(1)
    val byIt = remember(users) { users.groupingBy { it.itTrack }.eachCount().entries.sortedByDescending { it.value }.take(4) }
    val byCity = remember(users) { users.groupingBy { it.city.ifBlank { "Inconnu" } }.eachCount().entries.sortedByDescending { it.value }.take(3) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Répartition ($employedCount actif(s) sur ${users.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            byIt.forEach { (track, count) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(track, style = MaterialTheme.typography.labelSmall)
                        Text("$count", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { count.toFloat() / total.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }
            }
            if (byCity.isNotEmpty()) {
                Text(
                    "Principales villes : " + byCity.joinToString(" · ") { "${it.key} (${it.value})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AdminAuditLogsPane(state: CloudUiState<List<AuditLogDoc>>) {
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.FRANCE) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (state) {
            is CloudUiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is CloudUiState.Error -> item {
                Text(state.message, color = MaterialTheme.colorScheme.error)
            }
            is CloudUiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        Text(
                            "Aucune action enregistrée dans le journal d’audit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.data, key = { it.id }) { log ->
                        val dateText = log.createdAt?.toDate()?.let { formatter.format(it) } ?: "À l’instant"
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${log.action} · ${log.targetLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (log.details.isNotBlank()) {
                                        Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "Par ${log.actorName} · $dateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun SummaryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserDetailCard(
    profile: UserProfile,
    canModerate: Boolean,
    onToggleVerified: () -> Unit,
    onToggleSuspended: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = remember { SimpleDateFormat("d MMM yyyy · HH:mm", Locale.FRANCE) }
    val dateLabel = profile.updatedAt?.toDate()?.let { formatter.format(it) }
        ?: profile.createdAt?.toDate()?.let { formatter.format(it) }
        ?: "Date inconnue"
    val workLabel = if (profile.employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED && !profile.profession.isNullOrBlank()) {
        "Travaille · ${profile.profession}"
    } else {
        "Sans emploi / Étudiant"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (profile.isSuspended) 1.5.dp else 1.dp,
            color = if (profile.isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${profile.userId}"),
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (profile.isVerifiedMember) Icons.Rounded.Verified else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (profile.isVerifiedMember) SavoirExtras.semantic.success else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = profile.effectiveName.ifBlank { "Sans nom" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (profile.isSuspended) {
                        MaterialTheme.colorScheme.errorContainer
                    } else if (profile.role == UserProfile.ROLE_TEACHER) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = when {
                            profile.isSuspended -> "Suspendu"
                            profile.role == UserProfile.ROLE_TEACHER -> "Enseignant"
                            else -> "Élève"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            profile.isSuspended -> MaterialTheme.colorScheme.onErrorContainer
                            profile.role == UserProfile.ROLE_TEACHER -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            InfoLine(icon = Icons.Rounded.LocationCity, text = "${profile.age} ans · ${profile.city}, quartier ${profile.neighborhood}")
            InfoLine(icon = Icons.Rounded.WorkOutline, text = workLabel)
            InfoLine(icon = Icons.Rounded.FavoriteBorder, text = "Situation matrimoniale : ${profile.maritalStatus}")
            InfoLine(icon = Icons.Rounded.Security, text = "Spécialité IT : ${profile.itTrack}")
            InfoLine(icon = Icons.Rounded.School, text = "Maths : ${profile.mathLevel} · Physique : ${profile.physicsLevel}")

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Mis à jour le $dateLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val localContext = LocalContext.current
            val hasGps = profile.locationShared && profile.latitude != null && profile.longitude != null
            if (hasGps) {
                InfoLine(
                    icon = Icons.Rounded.LocationOn,
                    text = "GPS partagé : ${String.format(Locale.US, "%.4f, %.4f", profile.latitude ?: 0.0, profile.longitude ?: 0.0)}" +
                        (profile.locationLabel?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val lat = profile.latitude
                        val lon = profile.longitude
                        if (hasGps && lat != null && lon != null) {
                            LocationHelper.openCoordinatesInMaps(localContext, lat, lon, profile.effectiveName)
                        } else {
                            LocationHelper.openCityInMaps(localContext, profile.city, profile.neighborhood)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("admin_locate_user_${profile.userId}"),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = "Localiser", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Localiser")
                }
                if (canModerate) {
                    FilterChip(
                        selected = profile.isVerifiedMember,
                        onClick = onToggleVerified,
                        label = { Text(if (profile.isVerifiedMember) "Vérifié" else "Vérifier") },
                        leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = profile.isSuspended,
                        onClick = onToggleSuspended,
                        label = { Text(if (profile.isSuspended) "Réactiver" else "Suspendre") },
                        leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
