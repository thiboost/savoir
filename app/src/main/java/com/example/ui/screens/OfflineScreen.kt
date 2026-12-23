package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CourseRepository
import com.example.data.QuizAttemptEntity
import com.example.data.cloud.UserProfile
import com.example.ui.CourseUiModel
import com.example.ui.SavoirUiState
import com.example.ui.components.CourseCoverImage
import com.example.ui.components.formatMb
import com.example.ui.theme.SavoirExtras
import com.example.util.ExportHelper
import com.example.util.LocationHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OfflineScreen(
    uiState: SavoirUiState,
    userProfile: UserProfile,
    isAdmin: Boolean,
    userDisplayName: String,
    userEmail: String?,
    onEditRegistration: () -> Unit,
    onSignOut: () -> Unit,
    onSetForceOffline: (Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onShareLocation: (latitude: Double, longitude: Double, label: String, updatedAtMillis: Long) -> Unit = { _, _, _, _ -> },
    onClearLocation: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onNotify: (String) -> Unit = {},
    onDownloadAll: () -> Unit,
    onClearAll: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenQuiz: (String) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onBrowseCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmClearDialog by remember { mutableStateOf(false) }
    var confirmDeleteAccountDialog by remember { mutableStateOf(false) }
    var isFetchingLocation by remember { mutableStateOf(false) }

    val fetchAndSaveLocation: () -> Unit = {
        if (!isFetchingLocation) {
            isFetchingLocation = true
            scope.launch {
                LocationHelper.getApproximateLocation(context)
                    .onSuccess { res ->
                        onShareLocation(res.latitude, res.longitude, res.label, res.updatedAtMillis)
                    }
                    .onFailure { err ->
                        onNotify(err.message ?: "Impossible d’obtenir votre position.")
                    }
                isFetchingLocation = false
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            fetchAndSaveLocation()
        } else {
            onNotify("Autorisation de localisation approximative refusée.")
        }
    }

    val storageFraction = if (uiState.totalCatalogMb > 0f) {
        (uiState.totalDownloadedMb / uiState.totalCatalogMb).coerceIn(0f, 1f)
    } else 0f

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            title = { Text("Vider le stockage hors-ligne ?") },
            text = {
                Text("Les ${uiState.downloadedCourses.size} cours téléchargés seront retirés de l’appareil. Votre progression et vos scores de quiz seront conservés.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Vider")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) {
                    Text("Annuler")
                }
            },
        )
    }

    if (confirmDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAccountDialog = false },
            title = { Text("Supprimer définitivement mon compte ?") },
            text = {
                Text("Votre fiche d’inscription, vos notes locales, vos tentatives de quiz et votre compte seront effacés. Cette action est irréversible.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_account_btn"),
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAccountDialog = false }) {
                    Text("Annuler")
                }
            },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWideTop = maxWidth >= 760.dp
        val isTwoColCourses = maxWidth >= 700.dp
        val horizontalPad = if (maxWidth >= 600.dp) 24.dp else 18.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
        item {
            Column {
                Text(
                    text = "Hors-ligne",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Téléchargements, réseau et compte connecté",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val accountCard: @Composable (Modifier) -> Unit = { cardMod ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = cardMod.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName.ifBlank { "Participant" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = if (userProfile.role == UserProfile.ROLE_TEACHER) "Enseignant" else "Élève",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    val workText = if (userProfile.employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED &&
                        !userProfile.profession.isNullOrBlank()
                    ) {
                        userProfile.profession
                    } else {
                        "Sans emploi / Étudiant"
                    }
                    Text(
                        text = "${userProfile.age} ans · ${userProfile.city}, ${userProfile.neighborhood}\n$workText · ${userProfile.maritalStatus}\nIT : ${userProfile.itTrack} · Maths : ${userProfile.mathLevel} · Physique : ${userProfile.physicsLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "Administrateur",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onEditRegistration,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_registration_btn"),
                        ) {
                            Text("Modifier fiche")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("sign_out_btn"),
                        ) {
                            Text("Déconnexion")
                        }
                    }
                }
            }
        }

        val connectivityCard: @Composable (Modifier) -> Unit = { cardMod ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = cardMod.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isOffline) MaterialTheme.colorScheme.secondaryContainer
                                    else SavoirExtras.semantic.successContainer
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (uiState.isOffline) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = if (uiState.isOffline) MaterialTheme.colorScheme.onSecondaryContainer else SavoirExtras.semantic.success,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !uiState.deviceIsOnline -> "Aucune connexion réseau"
                                    uiState.forceOfflineMode -> "Mode hors-ligne forcé"
                                    else -> "Connecté à Internet"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (uiState.isOffline) {
                                    "Seuls vos cours téléchargés sont accessibles."
                                } else {
                                    "Vous pouvez télécharger de nouveaux cours."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode hors-ligne manuel",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Économiser les données ou réviser en avion",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.forceOfflineMode,
                            onCheckedChange = onSetForceOffline,
                            modifier = Modifier.testTag("offline_mode_switch"),
                        )
                    }
                }
            }
        }

        val storageCard: @Composable (Modifier) -> Unit = { cardMod ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = cardMod.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Stockage local",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = "${formatMb(uiState.totalDownloadedMb)} / ${formatMb(uiState.totalCatalogMb)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { storageFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )

                    Text(
                        text = "${uiState.downloadedCourses.size} sur ${uiState.courses.size} cours enregistrés avec leçons et quiz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onDownloadAll,
                            enabled = !uiState.isOffline && uiState.downloadedCourses.size < uiState.courses.size,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_all_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tout sauver")
                        }
                        OutlinedButton(
                            onClick = { confirmClearDialog = true },
                            enabled = uiState.downloadedCourses.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("clear_downloads_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Vider")
                        }
                    }
                }
            }
        }

        if (isWideTop) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    accountCard(Modifier.weight(1f))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        connectivityCard(Modifier)
                        storageCard(Modifier)
                    }
                }
            }
        } else {
            item { accountCard(Modifier) }
            item { connectivityCard(Modifier) }
            item { storageCard(Modifier) }
        }

        // Theme appearance selector
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text("Apparence", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            CourseRepository.THEME_SYSTEM to "Système",
                            CourseRepository.THEME_LIGHT to "Clair",
                            CourseRepository.THEME_DARK to "Sombre",
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = uiState.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_$mode"),
                            )
                        }
                    }
                }
            }
        }

        // Offline sync queue card
        item {
            val pendingCount = uiState.pendingSyncItems.size
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("Synchronisation hors-ligne", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (pendingCount == 0) "À jour" else "$pendingCount en attente",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pendingCount == 0) SavoirExtras.semantic.success else MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = if (pendingCount == 0) {
                            "Tous vos messages de classe et résultats de quiz sont synchronisés."
                        } else {
                            "$pendingCount élément(s) enregistré(s) localement seront envoyés automatiquement dès le retour du réseau."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onSyncNow,
                        enabled = !uiState.isOffline && pendingCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_queue_now_btn"),
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Synchroniser maintenant")
                    }
                }
            }
        }

        // Gradebook & PDF certificates summary
        val eligibleCerts = uiState.courses.filter { it.progressFraction >= 1f || (it.bestQuizScorePercent ?: 0) >= 60 }
        item {
            val examCount = uiState.quizAttempts.count { it.isExamMode }
            val avg = uiState.averageQuizScorePercent?.let { "$it%" } ?: "—"
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text("Relevé de notes & Attestations", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Moyenne générale", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(avg, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Examens passés", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$examCount", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Attestations", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${eligibleCerts.size}", style = MaterialTheme.typography.headlineSmall, color = SavoirExtras.semantic.success, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (eligibleCerts.isNotEmpty()) {
                        eligibleCerts.take(3).forEach { certCourse ->
                            OutlinedButton(
                                onClick = {
                                    ExportHelper.generateCertificatePdfAndShare(
                                        context = context,
                                        studentName = userDisplayName,
                                        courseTitle = certCourse.course.title,
                                        category = certCourse.course.category,
                                        level = certCourse.course.level,
                                        completionPercent = (certCourse.progressFraction * 100).toInt(),
                                        bestScorePercent = certCourse.bestQuizScorePercent,
                                    ).onSuccess {
                                        onNotify("Attestation PDF prête à partager.")
                                    }.onFailure {
                                        onNotify("Erreur lors de la création du PDF.")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = SavoirExtras.semantic.success)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF · ${certCourse.course.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Privacy & Personal Data Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text("Confidentialité & Données", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Exportez une copie de vos données personnelles (JSON) ou supprimez définitivement votre compte.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            ExportHelper.exportPersonalDataJsonAndShare(
                                context = context,
                                profile = userProfile,
                                email = userEmail,
                                attempts = uiState.quizAttempts,
                            ).onSuccess {
                                onNotify("Export JSON prêt à partager.")
                            }.onFailure {
                                onNotify("Impossible d’exporter vos données.")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_personal_json_btn"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exporter mes données (JSON)")
                    }
                    OutlinedButton(
                        onClick = { confirmDeleteAccountDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_btn"),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Supprimer mon compte", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Voluntary approximate location sharing card
        item {
            val hasShared = userProfile.locationShared && userProfile.latitude != null && userProfile.longitude != null
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (hasShared) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                                contentDescription = null,
                                tint = if (hasShared) SavoirExtras.semantic.success else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text("Ma localisation (optionnelle)", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (hasShared) "Partagée" else "Désactivée",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasShared) SavoirExtras.semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = if (hasShared) {
                            val coords = String.format(Locale.US, "%.4f, %.4f", userProfile.latitude ?: 0.0, userProfile.longitude ?: 0.0)
                            val labelPart = userProfile.locationLabel?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                            "Position approximative visible uniquement par l’administrateur : $coords$labelPart."
                        } else {
                            "Partagez volontairement votre position approximative pour que l’administrateur puisse vous localiser si nécessaire (aucun suivi en arrière-plan)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (LocationHelper.hasCoarseLocationPermission(context)) {
                                    fetchAndSaveLocation()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            enabled = !isFetchingLocation && !uiState.isOffline,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_location_btn"),
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isFetchingLocation -> "Localisation…"
                                    hasShared -> "Actualiser"
                                    else -> "Partager position"
                                },
                                maxLines = 1,
                            )
                        }
                        if (hasShared) {
                            OutlinedButton(
                                onClick = onClearLocation,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("clear_location_btn"),
                            ) {
                                Text("Retirer")
                            }
                        }
                    }
                }
            }
        }

        // Downloaded courses section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Cours disponibles (${uiState.downloadedCourses.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        if (uiState.downloadedCourses.isEmpty()) {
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
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = "Votre bibliothèque hors-ligne est vide",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Téléchargez un cours depuis le catalogue pour l’étudier sans connexion.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(onClick = onBrowseCatalog) {
                            Text("Parcourir le catalogue")
                        }
                    }
                }
            }
        } else {
            val cols = if (isTwoColCourses) 2 else 1
            val rows = uiState.downloadedCourses.chunked(cols)
            items(rows, key = { row -> "dl_" + row.joinToString("_") { it.course.id } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    rowItems.forEach { item ->
                        OfflineCourseRow(
                            item = item,
                            onOpenCourse = { onOpenCourse(item.course.id) },
                            onOpenQuiz = { onOpenQuiz(item.course.id) },
                            onRemove = { onRemoveDownload(item.course.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Quiz history section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Historique des quiz",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        if (uiState.quizAttempts.isEmpty()) {
            item {
                Text(
                    text = "Vos résultats de quiz apparaîtront ici dès votre première tentative.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(uiState.quizAttempts.take(8), key = { it.id }) { attempt ->
                QuizAttemptRow(attempt = attempt)
            }
        }
    }
    }
}

@Composable
private fun OfflineCourseRow(
    item: CourseUiModel,
    onOpenCourse: () -> Unit,
    onOpenQuiz: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenCourse)
            .testTag("offline_course_row_${item.course.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CourseCoverImage(
                coverKey = item.course.coverKey,
                contentDescription = item.course.title,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.course.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = SavoirExtras.semantic.success,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${formatMb(item.course.sizeMb)} · ${item.completedLessons}/${item.totalLessons} leçons",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenQuiz) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = "Lancer le quiz",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Retirer du hors-ligne",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizAttemptRow(attempt: QuizAttemptEntity) {
    val formatter = remember { SimpleDateFormat("d MMM · HH:mm", Locale.FRANCE) }
    val dateLabel = remember(attempt.timestamp) { formatter.format(Date(attempt.timestamp)) }
    val passed = attempt.percentage >= 60

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (passed) SavoirExtras.semantic.successContainer else MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "${attempt.percentage}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (passed) SavoirExtras.semantic.onSuccessContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.courseTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${attempt.score}/${attempt.totalQuestions} bonnes · $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "+${attempt.xpEarned} XP",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
