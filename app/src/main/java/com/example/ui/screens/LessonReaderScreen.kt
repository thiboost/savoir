package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.example.R
import com.example.data.LessonEntity
import com.example.ui.CourseUiModel
import com.example.ui.components.RichLessonBlock
import com.example.ui.theme.SavoirExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LessonReaderScreen(
    courseItem: CourseUiModel,
    lesson: LessonEntity,
    fontScale: Float,
    noteText: String = "",
    noteUpdatedAt: Long? = null,
    onSaveNote: (String) -> Unit = {},
    onNotify: (String) -> Unit = {},
    onBack: () -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onToggleComplete: () -> Unit,
    onOpenNextLesson: (String) -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var notesExpanded by remember(lesson.id) { mutableStateOf(noteText.isNotBlank()) }
    var draftNote by remember(lesson.id, noteText) { mutableStateOf(noteText) }

    val lessonIndex = courseItem.lessons.indexOfFirst { it.id == lesson.id }.coerceAtLeast(0)
    val totalLessons = courseItem.lessons.size.coerceAtLeast(1)
    val nextLesson = courseItem.lessons.getOrNull(lessonIndex + 1)
    val paragraphs = lesson.content.split("\n\n").filter { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Editorial Reader Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lesson_reader_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Leçon ${lessonIndex + 1} sur $totalLessons",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (courseItem.course.isDownloaded) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = SavoirExtras.semantic.success,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "Lecture hors-ligne",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SavoirExtras.semantic.success,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAdjustFontScale(-0.1f) },
                            modifier = Modifier.testTag("font_decrease_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextDecrease,
                                contentDescription = stringResource(R.string.cd_decrease_text),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { onAdjustFontScale(0.1f) },
                            modifier = Modifier.testTag("font_increase_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextIncrease,
                                contentDescription = stringResource(R.string.cd_increase_text),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { (lessonIndex + 1).toFloat() / totalLessons.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }
        }

        // Reading body
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = courseItem.course.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = (26f * fontScale).sp,
                            lineHeight = (33f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${lesson.durationMinutes} min de lecture · ${lesson.summary}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            paragraphs.forEach { paragraph ->
                item {
                    Text(
                        text = paragraph.trim(),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = (16f * fontScale).sp,
                            lineHeight = (26f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                    )
                }
            }

            // Syntax-highlighted code or formula block
            item {
                RichLessonBlock(
                    title = lesson.exampleTitle,
                    block = lesson.exampleBlock,
                    fontScale = fontScale,
                    onCopied = { onNotify("Code copié dans le presse-papiers.") },
                )
            }

            // Key Takeaway Callout
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "À retenir",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = lesson.keyTakeaway,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (14.5f * fontScale).sp,
                                    lineHeight = (22f * fontScale).sp,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Personal Offline Notes Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { notesExpanded = !notesExpanded }
                                .testTag("toggle_lesson_notes_btn"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column {
                                    Text(
                                        text = "Mes notes personnelles",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val subtitle = if (noteUpdatedAt != null && noteText.isNotBlank()) {
                                        val fmt = SimpleDateFormat("dd/MM à HH:mm", Locale.FRANCE)
                                        "Enregistrée hors-ligne le ${fmt.format(Date(noteUpdatedAt))}"
                                    } else {
                                        "Sauvegardées automatiquement hors-ligne"
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (notesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (notesExpanded) "Réduire" else "Ouvrir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (notesExpanded) {
                            OutlinedTextField(
                                value = draftNote,
                                onValueChange = { draftNote = it },
                                label = { Text("Écrire un résumé, une formule ou une question…") },
                                minLines = 3,
                                maxLines = 8,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lesson_notes_input"),
                            )
                            Button(
                                onClick = {
                                    onSaveNote(draftNote)
                                    onNotify("Note enregistrée sur l’appareil.")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("save_lesson_note_btn"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enregistrer la note")
                            }
                        }
                    }
                }
            }

            // Action footer inside reader
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onToggleComplete,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (lesson.isCompleted) SavoirExtras.semantic.success else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("toggle_lesson_complete_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (lesson.isCompleted) SavoirExtras.semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lesson.isCompleted) {
                                stringResource(R.string.lesson_completed)
                            } else {
                                stringResource(R.string.mark_complete)
                            },
                            color = if (lesson.isCompleted) SavoirExtras.semantic.success else MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (nextLesson != null) {
                        Button(
                            onClick = { onOpenNextLesson(nextLesson.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_lesson_btn"),
                        ) {
                            Text(stringResource(R.string.next_lesson))
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Button(
                            onClick = onStartQuiz,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("finish_lesson_start_quiz_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Passer au quiz interactif")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
