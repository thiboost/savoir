package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AssignmentDoc
import com.example.data.cloud.LiveSessionDoc
import com.example.data.cloud.ScheduledActivityDoc
import com.example.data.cloud.SharedCourseDoc
import com.example.data.cloud.SubmissionDoc
import com.example.data.cloud.UserProfile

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

    val parsedAge = ageText.trim().toIntOrNull()
    val isEmployed = employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED
    val isValid = fullName.trim().length in 2..100 &&
        parsedAge != null && parsedAge in 10..110 &&
        city.trim().length in 2..80 &&
        neighborhood.trim().length in 2..80 &&
        (!isEmployed || profession.trim().length in 2..80)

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
    ) -> Unit,
) {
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
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(title, category, courseFormat, summary, content, takeaway, url) },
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
    onSubmit: (answerText: String, linkUrl: String) -> Unit,
) {
    var answerText by remember { mutableStateOf(existingSubmission?.answerText ?: "") }
    var linkUrl by remember { mutableStateOf(existingSubmission?.linkUrl ?: "") }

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
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(answerText, linkUrl) },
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

@OptIn(ExperimentalLayoutApi::class)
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
    var durationText by remember { mutableStateOf("60") }
    var description by remember { mutableStateOf("") }
    var resourceUrl by remember { mutableStateOf("") }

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
