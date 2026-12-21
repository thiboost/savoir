package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AssignmentDoc
import com.example.data.cloud.AttendanceRecordDoc
import com.example.data.cloud.LiveSessionDoc
import com.example.data.cloud.ScheduledActivityDoc
import com.example.data.cloud.SharedCourseDoc
import com.example.data.cloud.SubmissionDoc
import com.example.data.cloud.UserProfile
import com.example.util.ExportHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupDialog(
    initialProfile: UserProfile?,
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (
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
        privacyConsentAccepted: Boolean,
    ) -> Unit,
) {
    var fullName by remember(initialProfile) {
        mutableStateOf(initialProfile?.fullName?.ifBlank { defaultName } ?: defaultName)
    }
    var ageText by remember(initialProfile) {
        mutableStateOf(initialProfile?.age?.takeIf { it > 0L }?.toString() ?: "")
    }
    var city by remember(initialProfile) { mutableStateOf(initialProfile?.city ?: "") }
    var neighborhood by remember(initialProfile) { mutableStateOf(initialProfile?.neighborhood ?: "") }
    var employmentStatus by remember(initialProfile) {
        mutableStateOf(initialProfile?.employmentStatus ?: UserProfile.EMPLOYMENT_NOT_WORKING)
    }
    var profession by remember(initialProfile) { mutableStateOf(initialProfile?.profession ?: "") }
    var maritalStatus by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.maritalStatus?.takeIf { it in UserProfile.MARITAL_STATUS_OPTIONS }
                ?: UserProfile.MARITAL_SINGLE
        )
    }
    var role by remember(initialProfile) {
        mutableStateOf(initialProfile?.role ?: UserProfile.ROLE_STUDENT)
    }
    var itTrack by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.itTrack?.takeIf { it in UserProfile.IT_TRACK_OPTIONS }
                ?: UserProfile.IT_TRACK_PROGRAMMATION
        )
    }
    var mathLevel by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.mathLevel?.takeIf { it in UserProfile.LEVEL_OPTIONS }
                ?: UserProfile.LEVEL_BEGINNER
        )
    }
    var physicsLevel by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.physicsLevel?.takeIf { it in UserProfile.LEVEL_OPTIONS }
                ?: UserProfile.LEVEL_BEGINNER
        )
    }

    var privacyAccepted by remember(initialProfile) {
        mutableStateOf(initialProfile?.privacyConsentAccepted ?: true)
    }

    val parsedAge = ageText.trim().toIntOrNull()
    val isEmployed = employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED
    val isValid = fullName.trim().length in 2..100 &&
        parsedAge != null && parsedAge in 10..110 &&
        city.trim().length in 2..80 &&
        neighborhood.trim().length in 2..80 &&
        (!isEmployed || profession.trim().length in 2..80) &&
        privacyAccepted

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fiche d’inscription") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Rôle :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == UserProfile.ROLE_STUDENT,
                        onClick = { role = UserProfile.ROLE_STUDENT },
                        label = { Text("Élève") },
                    )
                    FilterChip(
                        selected = role == UserProfile.ROLE_TEACHER,
                        onClick = { role = UserProfile.ROLE_TEACHER },
                        label = { Text("Enseignant") },
                    )
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nom complet *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) ageText = it },
                    label = { Text("Âge *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Lieu (ville / commune) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = neighborhood,
                    onValueChange = { neighborhood = it },
                    label = { Text("Quartier *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Situation professionnelle :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isEmployed,
                        onClick = { employmentStatus = UserProfile.EMPLOYMENT_NOT_WORKING },
                        label = { Text("Étudiant") },
                    )
                    FilterChip(
                        selected = isEmployed,
                        onClick = { employmentStatus = UserProfile.EMPLOYMENT_EMPLOYED },
                        label = { Text("Je travaille") },
                    )
                }
                if (isEmployed) {
                    OutlinedTextField(
                        value = profession,
                        onValueChange = { profession = it },
                        label = { Text("Profession *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text("Situation matrimoniale :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    UserProfile.MARITAL_STATUS_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = maritalStatus == option,
                            onClick = { maritalStatus = option },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Spécialité Informatique :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    UserProfile.IT_TRACK_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = itTrack == option,
                            onClick = { itTrack = option },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Niveau en Mathématiques :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    UserProfile.LEVEL_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = mathLevel == option,
                            onClick = { mathLevel = option },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Niveau en Physique :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    UserProfile.LEVEL_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = physicsLevel == option,
                            onClick = { physicsLevel = option },
                            label = { Text(option) },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = privacyAccepted,
                        onCheckedChange = { privacyAccepted = it },
                        modifier = Modifier.testTag("dialog_privacy_checkbox"),
                    )
                    Text(
                        text = "J’accepte le traitement de mes informations d’inscription à des fins pédagogiques.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val age = parsedAge ?: return@Button
                    onSave(
                        fullName.trim(),
                        age,
                        city.trim(),
                        neighborhood.trim(),
                        employmentStatus,
                        if (isEmployed) profession.trim() else null,
                        maritalStatus,
                        role,
                        itTrack,
                        mathLevel,
                        physicsLevel,
                        privacyAccepted,
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_profile_btn"),
            ) { Text("Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun CreateClassroomDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, subject: String, code: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(UserProfile.SUBJECT_OPTIONS.first()) }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Créer une classe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nom de la classe") },
                    placeholder = { Text("Ex. Terminale Maths A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_class_title_input"),
                )
                Text("Discipline principale :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserProfile.SUBJECT_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = subject == option,
                            onClick = { subject = option },
                            label = { Text(option) },
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Code (optionnel)") },
                    placeholder = { Text("Auto-généré si vide (4-24 car.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, subject, code) },
                enabled = title.trim().length >= 2 && subject.trim().length >= 2,
                modifier = Modifier.testTag("create_class_confirm_btn"),
            ) { Text("Créer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun JoinClassroomDialog(
    onDismiss: () -> Unit,
    onJoin: (code: String) -> Unit,
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rejoindre une classe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Entrez le code partagé par votre enseignant.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Code de la classe") },
                    placeholder = { Text("Ex. MATH4821") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_class_code_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code) },
                enabled = code.trim().length >= 4,
                modifier = Modifier.testTag("join_class_confirm_btn"),
            ) { Text("Rejoindre") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun ShareCourseDialog(
    defaultCategory: String,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        category: String,
        courseFormat: String,
        summary: String,
        content: String,
        keyTakeaway: String,
        url: String,
        attachmentName: String?,
        attachmentMime: String?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val initialSubject = UserProfile.SUBJECT_OPTIONS.firstOrNull {
        it.equals(defaultCategory, ignoreCase = true)
    } ?: UserProfile.SUBJECT_OPTIONS.first()

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialSubject) }
    var courseFormat by remember { mutableStateOf(SharedCourseDoc.FORMAT_VIDEO) }
    var summary by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var takeaway by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var attachmentName by remember { mutableStateOf<String?>(null) }
    var attachmentMime by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val meta = ExportHelper.readPickedDocumentMeta(context, uri)
            attachmentName = meta.displayName
            attachmentMime = meta.mimeType
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Envoyer un cours à la classe") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Format du cours :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = courseFormat == SharedCourseDoc.FORMAT_VIDEO,
                        onClick = { courseFormat = SharedCourseDoc.FORMAT_VIDEO },
                        label = { Text("Vidéo") },
                        leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("share_course_format_video"),
                    )
                    FilterChip(
                        selected = courseFormat == SharedCourseDoc.FORMAT_AUDIO_GROUP,
                        onClick = { courseFormat = SharedCourseDoc.FORMAT_AUDIO_GROUP },
                        label = { Text("Audio groupé") },
                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("share_course_format_audio"),
                    )
                }
                Text("Matière :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserProfile.SUBJECT_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre du cours *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("share_course_title_input"),
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Résumé rapide *") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Contenu / notes de cours *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = takeaway,
                    onValueChange = { takeaway = it },
                    label = { Text("Point clé à retenir") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Lien vidéo ou audio (optionnel)") },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_course_pick_file_btn"),
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(attachmentName ?: "Joindre un fichier (PDF, vidéo, audio…)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(title, category, courseFormat, summary, content, takeaway, url, attachmentName, attachmentMime)
                },
                enabled = title.trim().length >= 2 && summary.trim().length >= 2 && content.trim().length >= 5,
                modifier = Modifier.testTag("share_course_publish_btn"),
            ) { Text("Envoyer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun CreateLiveSessionDialog(
    defaultSubject: String,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        subject: String,
        sessionFormat: String,
        scheduleLabel: String,
        startImmediately: Boolean,
        mediaUrl: String,
    ) -> Unit,
) {
    val initialSubject = UserProfile.SUBJECT_OPTIONS.firstOrNull {
        it.equals(defaultSubject, ignoreCase = true)
    } ?: UserProfile.SUBJECT_OPTIONS.first()

    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(initialSubject) }
    var sessionFormat by remember { mutableStateOf(LiveSessionDoc.FORMAT_VIDEO) }
    var startImmediately by remember { mutableStateOf(true) }
    var scheduleLabel by remember { mutableStateOf("Maintenant") }
    var mediaUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle session live") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Type de session :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sessionFormat == LiveSessionDoc.FORMAT_VIDEO,
                        onClick = { sessionFormat = LiveSessionDoc.FORMAT_VIDEO },
                        label = { Text("Vidéo") },
                        leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("session_format_video"),
                    )
                    FilterChip(
                        selected = sessionFormat == LiveSessionDoc.FORMAT_AUDIO_GROUP,
                        onClick = { sessionFormat = LiveSessionDoc.FORMAT_AUDIO_GROUP },
                        label = { Text("Audio groupé") },
                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("session_format_audio"),
                    )
                }
                Text("Matière :", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserProfile.SUBJECT_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = subject == option,
                            onClick = { subject = option },
                            label = { Text(option) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de la séance *") },
                    placeholder = { Text("Ex. TD Lois de Newton en direct") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("session_title_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Démarrer immédiatement", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = startImmediately,
                        onCheckedChange = {
                            startImmediately = it
                            scheduleLabel = if (it) "Maintenant" else "Demain 18h00"
                        },
                    )
                }
                if (!startImmediately) {
                    OutlinedTextField(
                        value = scheduleLabel,
                        onValueChange = { scheduleLabel = it },
                        label = { Text("Horaire prévu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    label = { Text("Lien de salle vidéo / audio (optionnel)") },
                    placeholder = { Text("https://meet.google.com/… ou Jitsi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, subject, sessionFormat, scheduleLabel, startImmediately, mediaUrl) },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("create_session_confirm_btn"),
            ) { Text(if (startImmediately) "Lancer" else "Programmer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun SharedCourseReaderDialog(
    course: SharedCourseDoc,
    onDismiss: () -> Unit,
    onSaveOffline: () -> Unit,
) {
    val fmtLabel = if (course.courseFormat == SharedCourseDoc.FORMAT_AUDIO_GROUP) "Audio groupé" else "Vidéo"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(course.title) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "${course.category} · $fmtLabel · Par ${course.authorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(course.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(course.content, style = MaterialTheme.typography.bodyLarge)
                if (course.keyTakeaway.isNotBlank()) {
                    Text(
                        "À retenir : ${course.keyTakeaway}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                if (!course.resourceUrl.isNullOrBlank()) {
                    Text(
                        "Lien média : ${course.resourceUrl}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!course.attachmentName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = course.attachmentName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSaveOffline) { Text("Sauver hors-ligne") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
    )
}

@Composable
fun CreateAssignmentDialog(
    defaultSubject: String,
    onDismiss: () -> Unit,
    onPublish: (title: String, subject: String, instructions: String, dueDate: String) -> Unit,
) {
    val initialSubject = UserProfile.SUBJECT_OPTIONS.firstOrNull {
        it.equals(defaultSubject, ignoreCase = true)
    } ?: UserProfile.SUBJECT_OPTIONS.first()

    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(initialSubject) }
    var instructions by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publier un devoir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre du devoir *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_assignment_title_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserProfile.SUBJECT_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = subject == option,
                            onClick = { subject = option },
                            label = { Text(option) },
                        )
                    }
                }
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Échéance") },
                    placeholder = { Text("Ex. Vendredi 18h") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Consignes détaillées *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(title, subject, instructions, dueDate) },
                enabled = title.trim().length >= 2 && instructions.trim().length >= 5,
                modifier = Modifier.testTag("create_assignment_publish_btn"),
            ) { Text("Publier") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun SubmitAssignmentDialog(
    assignment: AssignmentDoc,
    existingSubmission: SubmissionDoc?,
    onDismiss: () -> Unit,
    onSubmit: (
        answerText: String,
        linkUrl: String,
        attachmentName: String?,
        attachmentMime: String?,
    ) -> Unit,
) {
    val context = LocalContext.current
    var answerText by remember { mutableStateOf(existingSubmission?.answerText ?: "") }
    var linkUrl by remember { mutableStateOf(existingSubmission?.linkUrl ?: "") }
    var attachmentName by remember { mutableStateOf(existingSubmission?.attachmentName) }
    var attachmentMime by remember { mutableStateOf(existingSubmission?.attachmentMime) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val meta = ExportHelper.readPickedDocumentMeta(context, uri)
            attachmentName = meta.displayName
            attachmentMime = meta.mimeType
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingSubmission != null) "Modifier mon rendu" else "Rendre le devoir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    assignment.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text("Votre réponse / travail *") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("submit_answer_input"),
                )
                OutlinedTextField(
                    value = linkUrl,
                    onValueChange = { linkUrl = it },
                    label = { Text("Lien Drive / document (optionnel)") },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_assignment_pick_file_btn"),
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(attachmentName ?: "Joindre un fichier (PDF, image, doc…)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(answerText, linkUrl, attachmentName, attachmentMime) },
                enabled = answerText.trim().length >= 2,
                modifier = Modifier.testTag("submit_assignment_confirm_btn"),
            ) { Text("Envoyer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun GradeSubmissionDialog(
    submission: SubmissionDoc,
    onDismiss: () -> Unit,
    onSaveGrade: (grade: String, feedback: String) -> Unit,
) {
    var grade by remember { mutableStateOf(submission.grade ?: "") }
    var feedback by remember { mutableStateOf(submission.teacherFeedback ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Corriger : ${submission.studentName}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    submission.assignmentTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(submission.answerText, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("Note * (ex. 17/20)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("grade_input"),
                )
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text("Commentaire de correction") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveGrade(grade, feedback) },
                enabled = grade.trim().isNotEmpty(),
                modifier = Modifier.testTag("grade_save_btn"),
            ) { Text("Envoyer la note") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreateActivityDialog(
    onDismiss: () -> Unit,
    onCreate: (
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
    ) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var activityType by remember { mutableStateOf(ScheduledActivityDoc.TYPE_EXAM) }
    var subject by remember { mutableStateOf("Informatique") }
    var subSection by remember { mutableStateOf(UserProfile.IT_TRACK_PENTESTING) }
    var targetLevel by remember { mutableStateOf(ScheduledActivityDoc.TARGET_ALL_LEVELS) }
    var format by remember { mutableStateOf(ScheduledActivityDoc.FORMAT_VIDEO) }
    var dateLabel by remember { mutableStateOf("") }
    var scheduledAtMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var durationText by remember { mutableStateOf("60") }
    var description by remember { mutableStateOf("") }
    var resourceUrl by remember { mutableStateOf("") }

    val frenchDateFmt = remember { SimpleDateFormat("EEEE d MMM yyyy · HH'h'mm", Locale.FRANCE) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = scheduledAtMillis ?: (System.currentTimeMillis() + 86_400_000L),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = datePickerState.selectedDateMillis
                        if (utcMillis != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                val existing = scheduledAtMillis?.let { Calendar.getInstance().apply { timeInMillis = it } }
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    existing?.get(Calendar.HOUR_OF_DAY) ?: 14,
                                    existing?.get(Calendar.MINUTE) ?: 0,
                                    0,
                                )
                                set(Calendar.MILLISECOND, 0)
                            }
                            scheduledAtMillis = localCal.timeInMillis
                            dateLabel = frenchDateFmt.format(Date(localCal.timeInMillis)).replaceFirstChar { it.uppercase() }
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentCal = remember(scheduledAtMillis) {
            Calendar.getInstance().apply {
                timeInMillis = scheduledAtMillis ?: (System.currentTimeMillis() + 86_400_000L)
            }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Choisir l’heure") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        currentCal.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        currentCal.set(Calendar.MINUTE, timePickerState.minute)
                        currentCal.set(Calendar.SECOND, 0)
                        currentCal.set(Calendar.MILLISECOND, 0)
                        scheduledAtMillis = currentCal.timeInMillis
                        dateLabel = frenchDateFmt.format(Date(currentCal.timeInMillis)).replaceFirstChar { it.uppercase() }
                        showTimePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Annuler") }
            },
        )
    }

    val parsedDuration = durationText.trim().toIntOrNull()
    val isValid = title.trim().length in 2..140 &&
        dateLabel.trim().length in 2..80 &&
        description.trim().length in 2..4000 &&
        parsedDuration != null && parsedDuration in 5..600

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Programmer une activité") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Type d’activité :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ScheduledActivityDoc.ACTIVITY_TYPES.forEach { (key, label) ->
                        FilterChip(
                            selected = activityType == key,
                            onClick = { activityType = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("activity_type_chip_$key"),
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre *") },
                    placeholder = { Text("Ex. Examen de sécurité web OWASP") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_title_input"),
                )
                Text("Discipline :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ScheduledActivityDoc.SUBJECTS.forEach { option ->
                        FilterChip(
                            selected = subject == option,
                            onClick = { subject = option },
                            label = { Text(option) },
                        )
                    }
                }
                if (subject == "Informatique") {
                    Text("Section Informatique :", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        UserProfile.IT_TRACK_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = subSection == option,
                                onClick = { subSection = option },
                                label = { Text(option) },
                            )
                        }
                    }
                }
                Text("Niveau cible :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ScheduledActivityDoc.TARGET_LEVELS.forEach { option ->
                        FilterChip(
                            selected = targetLevel == option,
                            onClick = { targetLevel = option },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Format :", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ScheduledActivityDoc.FORMATS.forEach { (key, label) ->
                        FilterChip(
                            selected = format == key,
                            onClick = { format = key },
                            label = { Text(label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_pick_date_btn"),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Date")
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_pick_time_btn"),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Heure")
                    }
                }
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Date et horaire *") },
                    placeholder = { Text("Ex. Samedi 24 janv. · 14h00") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_date_input"),
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) durationText = it },
                    label = { Text("Durée (minutes, 5-600) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Consignes / programme *") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_desc_input"),
                )
                OutlinedTextField(
                    value = resourceUrl,
                    onValueChange = { resourceUrl = it },
                    label = { Text("Lien de salle ou support (optionnel)") },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val duration = parsedDuration ?: return@Button
                    onCreate(
                        title.trim(),
                        activityType,
                        subject,
                        if (subject == "Informatique") subSection else null,
                        targetLevel,
                        format,
                        dateLabel.trim(),
                        scheduledAtMillis,
                        duration,
                        description.trim(),
                        resourceUrl.trim().ifEmpty { null },
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("activity_create_confirm_btn"),
            ) { Text("Programmer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
fun AttendanceDialog(
    sessionTitle: String,
    records: List<AttendanceRecordDoc>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onExportCsv: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("dd/MM à HH:mm", Locale.FRANCE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Présence · $sessionTitle") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    isLoading -> Text("Chargement de la feuille de présence…", style = MaterialTheme.typography.bodyMedium)
                    records.isEmpty() -> Text("Aucun participant enregistré pour le moment.", style = MaterialTheme.typography.bodyMedium)
                    else -> {
                        Text(
                            "${records.size} participant(s) enregistré(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        records.forEach { rec ->
                            val timeText = rec.joinedAt?.toDate()?.let { formatter.format(it) } ?: "—"
                            val statusText = if (rec.status == AttendanceRecordDoc.STATUS_PRESENT) "Présent" else "Parti"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("Arrivée : $timeText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rec.status == AttendanceRecordDoc.STATUS_PRESENT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onExportCsv,
                enabled = records.isNotEmpty(),
                modifier = Modifier.testTag("export_attendance_csv_btn"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export CSV")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
    )
}
