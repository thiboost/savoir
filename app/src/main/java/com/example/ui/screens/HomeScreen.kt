package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.UserProfile
import com.example.ui.CourseUiModel
import com.example.ui.SavoirUiState
import com.example.ui.components.CourseCard
import com.example.ui.components.CourseCoverImage
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.StatMiniBadge
import com.example.ui.theme.SavoirExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: SavoirUiState,
    userProfile: UserProfile,
    onToggleOffline: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenQuiz: (String) -> Unit,
    onSeeAllCourses: () -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenOfflineManager: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val featuredCourses = if (uiState.isOffline) {
        uiState.downloadedCourses
    } else {
        uiState.courses.take(6)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 840.dp
        val isMedium = maxWidth >= 600.dp
        val courseColumns = when {
            maxWidth >= 1000.dp -> 3
            maxWidth >= 640.dp -> 2
            else -> 1
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isMedium) 24.dp else 18.dp,
                end = if (isMedium) 24.dp else 18.dp,
                top = 16.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
        // Header greeting + real/simulated offline toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Savoir",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Votre bibliothèque de cours & quiz",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                OfflineStatusPill(
                    isOffline = uiState.isOffline,
                    deviceIsOnline = uiState.deviceIsOnline,
                    onToggleOffline = onToggleOffline,
                )
            }
        }

        // Offline active banner
        item {
            AnimatedVisibility(visible = uiState.isOffline) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode hors-ligne actif",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "${uiState.downloadedCourses.size} cours accessibles sans connexion.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        TextButton(
                            onClick = onOpenOfflineManager,
                            modifier = Modifier.testTag("offline_banner_manage_btn"),
                        ) {
                            Text("Gérer")
                        }
                    }
                }
            }
        }

        // Continue learning Hero + Personalized path (side-by-side on wide screens)
        val recommendedCourses = uiState.courses.filter { model ->
            when (model.course.category) {
                "Informatique" -> model.course.subSection.equals(userProfile.itTrack, ignoreCase = true)
                "Mathématiques" -> model.course.level.equals(userProfile.mathLevel, ignoreCase = true)
                "Physique" -> model.course.level.equals(userProfile.physicsLevel, ignoreCase = true)
                else -> false
            }
        }.take(3)

        val personalizedCardContent: @Composable (Modifier) -> Unit = { cardMod ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = cardMod.testTag("personalized_path_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Votre parcours personnalisé",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            onClick = onOpenAgenda,
                            modifier = Modifier.testTag("home_open_agenda_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventNote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Agenda")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "IT : ${userProfile.itTrack}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "Maths : ${userProfile.mathLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "Phys. : ${userProfile.physicsLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    if (recommendedCourses.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recommendedCourses.forEach { rec ->
                                Surface(
                                    onClick = { onOpenCourse(rec.course.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.course.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val tag = if (rec.course.subSection.isNotBlank()) {
                                                "${rec.course.category} · ${rec.course.subSection}"
                                            } else {
                                                "${rec.course.category} · Niveau ${rec.course.level}"
                                            }
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Ouvrir",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val heroCourse = uiState.continueCourse
        if (isWide && heroCourse != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(modifier = Modifier.weight(1.1f)) {
                        ContinueLearningHeroCard(
                            item = heroCourse,
                            onContinue = { onOpenCourse(heroCourse.course.id) },
                            onStartQuiz = { onOpenQuiz(heroCourse.course.id) },
                        )
                    }
                    personalizedCardContent(Modifier.weight(1f))
                }
            }
        } else {
            uiState.continueCourse?.let { heroCourse ->
                item {
                    ContinueLearningHeroCard(
                        item = heroCourse,
                        onContinue = { onOpenCourse(heroCourse.course.id) },
                        onStartQuiz = { onOpenQuiz(heroCourse.course.id) },
                    )
                }
            }
            item {
                personalizedCardContent(Modifier.fillMaxWidth())
            }
        }

        // Quick stats row (4-up on tablets/desktops, 2x2 on phones)
        if (isMedium) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMiniBadge(
                        value = "${uiState.totalXp} XP",
                        label = "Points gagnés",
                        icon = Icons.Rounded.Bolt,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBadge(
                        value = "${uiState.totalCompletedLessons}/${uiState.totalLessonsCount}",
                        label = "Leçons lues",
                        icon = Icons.Rounded.CheckCircle,
                        iconTint = SavoirExtras.semantic.success,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBadge(
                        value = uiState.averageQuizScorePercent?.let { "$it%" } ?: "—",
                        label = "Moyenne quiz",
                        icon = Icons.Rounded.Quiz,
                        iconTint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBadge(
                        value = "${uiState.downloadedCourses.size} cours",
                        label = "Hors-ligne",
                        icon = Icons.Rounded.CloudDone,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenOfflineManager),
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMiniBadge(
                        value = "${uiState.totalXp} XP",
                        label = "Points gagnés",
                        icon = Icons.Rounded.Bolt,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBadge(
                        value = "${uiState.totalCompletedLessons}/${uiState.totalLessonsCount}",
                        label = "Leçons lues",
                        icon = Icons.Rounded.CheckCircle,
                        iconTint = SavoirExtras.semantic.success,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMiniBadge(
                        value = uiState.averageQuizScorePercent?.let { "$it%" } ?: "—",
                        label = "Moyenne quiz",
                        icon = Icons.Rounded.Quiz,
                        iconTint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBadge(
                        value = "${uiState.downloadedCourses.size} cours",
                        label = "Hors-ligne",
                        icon = Icons.Rounded.CloudDone,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenOfflineManager),
                    )
                }
            }
        }

        // Quick interactive quiz carousel
        if (uiState.courses.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Quiz rapides",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "5 questions chacun",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val quizCandidates = if (uiState.isOffline) {
                            uiState.downloadedCourses
                        } else {
                            uiState.courses
                        }
                        items(quizCandidates, key = { "quiz_${it.course.id}" }) { item ->
                            QuickQuizTile(
                                item = item,
                                onClick = { onOpenQuiz(item.course.id) },
                            )
                        }
                    }
                }
            }
        }

        // Featured courses header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (uiState.isOffline) "Vos cours hors-ligne" else "À explorer",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                    onClick = onSeeAllCourses,
                    modifier = Modifier.testTag("see_all_courses_btn"),
                ) {
                    Text("Tout voir")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (featuredCourses.isEmpty()) {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = "Aucun cours téléchargé",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Repassez en ligne pour télécharger vos cours et y accéder partout sans connexion.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(onClick = onToggleOffline) {
                            Text("Repasser en ligne")
                        }
                    }
                }
            }
        } else {
            val rows = featuredCourses.chunked(courseColumns)
            items(rows) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    rowItems.forEach { item ->
                        CourseCard(
                            item = item,
                            isOffline = uiState.isOffline,
                            onClick = { onOpenCourse(item.course.id) },
                            onToggleBookmark = { onToggleBookmark(item.course.id) },
                            onToggleDownload = { onToggleDownload(item.course.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(courseColumns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ContinueLearningHeroCard(
    item: CourseUiModel,
    onContinue: () -> Unit,
    onStartQuiz: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_continue_card"),
    ) {
        Box {
            // Subtle cover art on right
            CourseCoverImage(
                coverKey = item.course.coverKey,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .clip(MaterialTheme.shapes.extraLarge),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0E352F).copy(alpha = 0.96f),
                                Color(0xFF164E46).copy(alpha = 0.88f),
                                Color(0xFF164E46).copy(alpha = 0.68f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier.padding(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFF3C689),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "REPRENDRE L’ÉTUDE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF3C689),
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = item.course.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${item.completedLessons} sur ${item.totalLessons} leçons terminées · ${item.course.durationMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                )

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color(0xFFF0A678),
                    trackColor = Color.White.copy(alpha = 0.24f),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFAF7F2),
                            contentColor = Color(0xFF164E46),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("hero_continue_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Continuer")
                    }

                    Button(
                        onClick = onStartQuiz,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC86D3B),
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("hero_quiz_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Quiz,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Quiz")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickQuizTile(
    item: CourseUiModel,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(196.dp)
            .testTag("quick_quiz_tile_${item.course.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        text = item.course.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (item.course.isDownloaded) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = "Disponible hors-ligne",
                        tint = SavoirExtras.semantic.success,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.course.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(42.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.bestQuizScorePercent?.let { "Meilleur score : $it%" } ?: "Pas encore tenté",
                style = MaterialTheme.typography.labelSmall,
                color = if (item.bestQuizScorePercent != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
