package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.cloud.ClassroomDoc
import com.example.data.cloud.StudyInvitationDoc
import com.example.ui.CloudUiState
import com.example.ui.theme.SavoirExtras
import com.example.util.ShareHelper

@Composable
fun StudyInvitesPane(
    invitationsState: CloudUiState<List<StudyInvitationDoc>>,
    activeClassroom: ClassroomDoc?,
    currentUserId: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onCreateInvite: (title: String, subject: String, topic: String, schedule: String, classCode: String?, note: String) -> Unit,
    onJoinInvite: (code: String) -> Unit,
    onJoinClassroomByCode: (code: String) -> Unit,
    onLeaveInvite: (StudyInvitationDoc) -> Unit,
    onToggleInviteStatus: (StudyInvitationDoc) -> Unit,
    onDeleteInvite: (StudyInvitationDoc) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreateStudyInviteDialog(
            defaultClassroom = activeClassroom,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, subject, topic, schedule, classCode, note ->
                onCreateInvite(title, subject, topic, schedule, classCode, note)
                showCreateDialog = false
            },
        )
    }

    if (showJoinDialog) {
        JoinStudyInviteDialog(
            onDismiss = { showJoinDialog = false },
            onJoin = { code ->
                onJoinInvite(code)
                showJoinDialog = false
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Étudier entre camarades",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Créez une invitation avec code et salle visio Jitsi pour réviser avec vos amis, ou rejoignez la séance d’un camarade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_study_invite_btn"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inviter", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showJoinDialog = true },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("join_study_invite_btn"),
                        ) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rejoindre", maxLines = 1)
                        }
                    }
                }
            }
        }

        when (invitationsState) {
            is CloudUiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is CloudUiState.Error -> {
                item {
                    Text(
                        text = invitationsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            is CloudUiState.Success -> {
                val invites = invitationsState.data
                if (invites.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text("Aucune invitation active", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Créez un groupe de révision pour générer un code à partager sur WhatsApp, SMS ou autre.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(invites, key = { it.id.ifBlank { it.inviteCode } }) { invite ->
                        StudyInvitationCard(
                            invite = invite,
                            isHost = invite.hostUid == currentUserId,
                            canDelete = invite.hostUid == currentUserId || isAdmin,
                            onCopyCode = {
                                clipboard.setText(AnnotatedString(invite.inviteCode))
                                onNotify("Code ${invite.inviteCode} copié !")
                            },
                            onShare = {
                                ShareHelper.shareStudyInvitation(context, invite)
                                    .onFailure { onNotify("Impossible d’ouvrir le menu de partage.") }
                            },
                            onOpenMeeting = { url ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                }.onFailure {
                                    onNotify("Impossible d’ouvrir la salle visio.")
                                }
                            },
                            onJoinLinkedClass = { classCode -> onJoinClassroomByCode(classCode) },
                            onToggleStatus = { onToggleInviteStatus(invite) },
                            onLeave = { onLeaveInvite(invite) },
                            onDelete = { onDeleteInvite(invite) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyInvitationCard(
    invite: StudyInvitationDoc,
    isHost: Boolean,
    canDelete: Boolean,
    onCopyCode: () -> Unit,
    onShare: () -> Unit,
    onOpenMeeting: (String) -> Unit,
    onJoinLinkedClass: (String) -> Unit,
    onToggleStatus: () -> Unit,
    onLeave: () -> Unit,
    onDelete: () -> Unit,
) {
    val isOpen = invite.status == StudyInvitationDoc.STATUS_OPEN
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_invite_card_${invite.inviteCode}"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        color = if (isOpen) SavoirExtras.semantic.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = if (isOpen) "Ouverte" else "Clôturée",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOpen) SavoirExtras.semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = invite.subject,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer l’invitation", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Text(
                text = invite.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            if (!invite.studyTopic.isNullOrBlank()) {
                Text(
                    text = "Thème : ${invite.studyTopic}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${invite.scheduleLabel} · Par ${invite.hostName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!invite.invitedByNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "« ${invite.invitedByNote} »",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Code : ${invite.inviteCode}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${invite.participantUids.size} participant(s)" +
                                if (invite.participantNames.isNotEmpty()) " : ${invite.participantNames.take(5).joinToString(", ")}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onCopyCode) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier le code", modifier = Modifier.size(18.dp))
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("share_invite_btn_${invite.inviteCode}"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Partager")
                }
                if (!invite.meetingUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onOpenMeeting(invite.meetingUrl) },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Visio (Jitsi)")
                    }
                }
                if (!invite.classroomCode.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onJoinLinkedClass(invite.classroomCode) },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Classe ${invite.classroomCode}")
                    }
                }
                if (isHost) {
                    OutlinedButton(
                        onClick = onToggleStatus,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = if (isOpen) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isOpen) "Clôturer" else "Rouvrir")
                    }
                } else {
                    OutlinedButton(
                        onClick = onLeave,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Quitter")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateStudyInviteDialog(
    defaultClassroom: ClassroomDoc?,
    onDismiss: () -> Unit,
    onCreate: (title: String, subject: String, topic: String, schedule: String, classCode: String?, note: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(defaultClassroom?.subject?.takeIf { it in StudyInvitationDoc.SUBJECTS } ?: "Informatique") }
    var topic by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("Ce soir à 19h00") }
    var note by remember { mutableStateOf("") }
    var linkActiveClass by remember { mutableStateOf(defaultClassroom != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Inviter des camarades") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de la séance *") },
                    placeholder = { Text("Ex. Révision Pentesting & Réseaux") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("invite_title_input"),
                )
                Text("Matière", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StudyInvitationDoc.SUBJECTS.forEach { subj ->
                        FilterChip(
                            selected = subject == subj,
                            onClick = { subject = subj },
                            label = { Text(subj) },
                        )
                    }
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Chapitre / exercices (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Date / horaire") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Message aux amis (optionnel)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (defaultClassroom != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = linkActiveClass, onCheckedChange = { linkActiveClass = it })
                        Text(
                            "Lier la classe « ${defaultClassroom.title} » (${defaultClassroom.id})",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(
                    "Une salle visio Jitsi Meet gratuite et un code unique seront générés automatiquement.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title,
                        subject,
                        topic,
                        schedule,
                        if (linkActiveClass) defaultClassroom?.id else null,
                        note,
                    )
                },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("confirm_create_invite_btn"),
            ) {
                Text("Créer et partager")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun JoinStudyInviteDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rejoindre une séance d’étude") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Saisissez le code partagé par votre camarade (ex. ETUD-A7K2P).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Code d’invitation") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_invite_code_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code) },
                enabled = code.trim().length >= 4,
                modifier = Modifier.testTag("confirm_join_invite_btn"),
            ) {
                Text("Rejoindre")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}
