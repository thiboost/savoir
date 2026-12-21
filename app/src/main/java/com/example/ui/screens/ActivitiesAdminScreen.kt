package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.ScheduledActivityDoc
import com.example.data.cloud.UserProfile
import com.example.ui.ClassroomViewModel
import com.example.ui.CloudUiState
import com.example.ui.theme.SavoirExtras
import java.text.SimpleDateFormat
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

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateActivityDialog by remember { mutableStateOf(false) }
    var activityToDelete by remember { mutableStateOf<ScheduledActivityDoc?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { onNotify(it) }
    }

    if (showCreateActivityDialog) {
        CreateActivityDialog(
            onDismiss = { showCreateActivityDialog = false },
            onCreate = { title, type, subject, subSection, targetLevel, format, dateLabel, duration, description, url ->
                viewModel.createActivity(
                    title = title,
                    activityType = type,
                    subject = subject,
                    subSection = subSection,
                    targetLevel = targetLevel,
                    format = format,
                    dateLabel = dateLabel,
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
            }
        }

        if (isAdmin && selectedTab == 1) {
            AdminParticipantsPane(state = allUsersState)
        } else {
            ActivitiesListPane(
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
                val filtered = if (selectedTypeFilter == "all") {
                    state.data
                } else {
                    state.data.filter { it.activityType == selectedTypeFilter }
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
private fun AdminParticipantsPane(
    state: CloudUiState<List<UserProfile>>,
) {
    var searchQuery by remember { mutableStateOf("") }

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

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryChip(label = "Inscrits", value = "${users.size}", modifier = Modifier.weight(1f))
                        SummaryChip(label = "Élèves", value = "$studentCount", modifier = Modifier.weight(1f))
                        SummaryChip(label = "Profs", value = "$teacherCount", modifier = Modifier.weight(1f))
                        SummaryChip(label = "Actifs", value = "$employedCount", modifier = Modifier.weight(1f))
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
                                AdminUserDetailCard(
                                    profile = user,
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

@Composable
private fun AdminUserDetailCard(
    profile: UserProfile,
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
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
                    color = if (profile.role == UserProfile.ROLE_TEACHER) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = if (profile.role == UserProfile.ROLE_TEACHER) "Enseignant" else "Élève",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (profile.role == UserProfile.ROLE_TEACHER) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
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
