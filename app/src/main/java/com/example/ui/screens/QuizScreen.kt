package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseEntity
import com.example.data.QuizQuestionEntity
import com.example.ui.components.CircularScoreGauge
import com.example.ui.theme.SavoirExtras

@Composable
fun QuizScreen(
    course: CourseEntity,
    questions: List<QuizQuestionEntity>,
    isExamMode: Boolean = false,
    alreadyPassedExam: Boolean = false,
    onBack: () -> Unit,
    onQuizCompleted: (score: Int, total: Int, durationSeconds: Int, onXpAwarded: (Int) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    if (questions.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Aucune question disponible pour ce cours.")
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Retour") }
            }
        }
        return
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var isAnswerSubmitted by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    var currentStreak by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var xpEarned by remember { mutableIntStateOf(0) }
    var startTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    val userAnswers = remember { mutableStateMapOf<Int, Int>() }

    val totalExamSeconds = remember(questions.size) { (questions.size * 60).coerceAtLeast(60) }
    var remainingSeconds by remember { mutableIntStateOf(totalExamSeconds) }
    var timedOut by remember { mutableStateOf(false) }

    fun finishExam() {
        if (showSummary) return
        elapsedSeconds = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        val computedScore = questions.indices.count { idx -> userAnswers[idx] == questions[idx].correctIndex }
        score = computedScore
        onQuizCompleted(computedScore, questions.size, elapsedSeconds) { awarded ->
            xpEarned = awarded
        }
        showSummary = true
    }

    LaunchedEffect(isExamMode, showSummary) {
        if (!isExamMode || showSummary) return@LaunchedEffect
        while (remainingSeconds > 0 && !showSummary) {
            delay(1000L)
            remainingSeconds -= 1
        }
        if (remainingSeconds <= 0 && !showSummary) {
            timedOut = true
            finishExam()
        }
    }

    fun restartQuiz() {
        currentIndex = 0
        selectedOption = null
        isAnswerSubmitted = false
        showSummary = false
        currentStreak = 0
        score = 0
        xpEarned = 0
        startTimeMs = System.currentTimeMillis()
        elapsedSeconds = 0
        remainingSeconds = totalExamSeconds
        timedOut = false
        userAnswers.clear()
    }

    if (showSummary) {
        QuizSummaryView(
            courseTitle = course.title,
            questions = questions,
            userAnswers = userAnswers,
            score = score,
            xpEarned = xpEarned,
            elapsedSeconds = elapsedSeconds,
            isExamMode = isExamMode,
            timedOut = timedOut,
            retakeLocked = isExamMode && (alreadyPassedExam || score * 100 / questions.size.coerceAtLeast(1) >= 60),
            onRetake = ::restartQuiz,
            onBack = onBack,
            modifier = modifier,
        )
        return
    }

    val currentQuestion = questions[currentIndex]
    val progress by animateFloatAsState(
        targetValue = (currentIndex + if (isAnswerSubmitted) 1 else 0).toFloat() / questions.size.toFloat(),
        animationSpec = spring(),
        label = "quizProgress",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Quiz Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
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
                        modifier = Modifier.testTag("quiz_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isExamMode) {
                            Text(
                                text = "MODE EXAMEN",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "Question ${currentIndex + 1} sur ${questions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (isExamMode) {
                        val urgent = remainingSeconds <= 30
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(end = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "Chronomètre",
                                    tint = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (currentStreak >= 2) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.padding(end = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Série",
                                    tint = if (currentStreak >= 2) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "$currentStreak",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }
        }

        // Scrollable quiz card
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentQuestion.question,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            itemsIndexed(currentQuestion.options()) { optionIndex, optionText ->
                val isSelected = selectedOption == optionIndex
                val isCorrect = optionIndex == currentQuestion.correctIndex

                val containerColor = when {
                    isAnswerSubmitted && isCorrect -> SavoirExtras.semantic.successContainer
                    isAnswerSubmitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    isAnswerSubmitted && isCorrect -> SavoirExtras.semantic.success
                    isAnswerSubmitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val letterLabel = listOf("A", "B", "C", "D").getOrElse(optionIndex) { "?" }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = containerColor,
                    border = BorderStroke(if (isSelected || (isAnswerSubmitted && isCorrect)) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(enabled = !isAnswerSubmitted) {
                            selectedOption = optionIndex
                        }
                        .testTag("quiz_option_$optionIndex"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isAnswerSubmitted && isCorrect -> SavoirExtras.semantic.success
                                        isAnswerSubmitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = letterLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected || (isAnswerSubmitted && isCorrect)) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected || (isAnswerSubmitted && isCorrect)) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                        )

                        if (isAnswerSubmitted && isCorrect) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Bonne réponse",
                                tint = SavoirExtras.semantic.success,
                                modifier = Modifier.size(22.dp),
                            )
                        } else if (isAnswerSubmitted && isSelected && !isCorrect) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = "Mauvaise réponse",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Explanation reveal
            item {
                AnimatedVisibility(
                    visible = isAnswerSubmitted,
                    enter = fadeIn() + slideInVertically { it / 3 },
                ) {
                    val wasRight = selectedOption == currentQuestion.correctIndex
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (wasRight) SavoirExtras.semantic.successContainer else MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(
                            1.dp,
                            if (wasRight) SavoirExtras.semantic.success.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (wasRight) "Exact ! Bonne réponse" else "Pas tout à fait",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (wasRight) SavoirExtras.semantic.onSuccessContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = currentQuestion.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Bottom CTA Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                if (isExamMode) {
                    val isLast = currentIndex == questions.lastIndex
                    Button(
                        onClick = {
                            val chosen = selectedOption ?: return@Button
                            userAnswers[currentIndex] = chosen
                            if (isLast) {
                                finishExam()
                            } else {
                                currentIndex += 1
                                selectedOption = userAnswers[currentIndex]
                            }
                        },
                        enabled = selectedOption != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("exam_next_btn"),
                    ) {
                        Text(
                            text = if (isLast) "Soumettre l’examen" else "Valider et passer à la suivante",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else if (!isAnswerSubmitted) {
                    Button(
                        onClick = {
                            val chosen = selectedOption ?: return@Button
                            userAnswers[currentIndex] = chosen
                            isAnswerSubmitted = true
                            if (chosen == currentQuestion.correctIndex) {
                                score += 1
                                currentStreak += 1
                            } else {
                                currentStreak = 0
                            }
                        },
                        enabled = selectedOption != null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("quiz_validate_btn"),
                    ) {
                        Text("Valider la réponse", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    val isLast = currentIndex == questions.lastIndex
                    Button(
                        onClick = {
                            if (isLast) {
                                elapsedSeconds = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
                                onQuizCompleted(score, questions.size, elapsedSeconds) { awarded ->
                                    xpEarned = awarded
                                }
                                showSummary = true
                            } else {
                                currentIndex += 1
                                selectedOption = null
                                isAnswerSubmitted = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("quiz_next_btn"),
                    ) {
                        Text(
                            text = if (isLast) "Voir mes résultats" else "Question suivante",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizSummaryView(
    courseTitle: String,
    questions: List<QuizQuestionEntity>,
    userAnswers: Map<Int, Int>,
    score: Int,
    xpEarned: Int,
    elapsedSeconds: Int,
    isExamMode: Boolean,
    timedOut: Boolean,
    retakeLocked: Boolean,
    onRetake: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = questions.size.coerceAtLeast(1)
    val fraction = score.toFloat() / total.toFloat()
    val percentage = (fraction * 100).toInt()
    val verdict = when {
        isExamMode && percentage >= 60 -> "Examen réussi !"
        isExamMode && timedOut -> "Temps écoulé — examen remis"
        isExamMode -> "Examen non validé (< 60%)"
        percentage >= 80 -> "Excellent résultat !"
        percentage >= 60 -> "Très bon travail !"
        else -> "Continuez sur cette lancée"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = verdict,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = courseTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    CircularScoreGauge(
                        progress = fraction,
                        label = "$percentage%",
                        subtitle = "$score / $total bonnes",
                        activeColor = if (percentage >= 60) SavoirExtras.semantic.success else MaterialTheme.colorScheme.secondary,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "+$xpEarned XP",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Text(
                                text = "${elapsedSeconds}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (retakeLocked) {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quiz_retake_locked_btn"),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Validé")
                    }
                } else {
                    OutlinedButton(
                        onClick = onRetake,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quiz_retake_btn"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refaire")
                    }
                }
                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quiz_done_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cours")
                }
            }
        }

        item {
            Text(
                text = "Correction détaillée",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        itemsIndexed(questions) { index, q ->
            val userChoice = userAnswers[index]
            val isRight = userChoice == q.correctIndex
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isRight) SavoirExtras.semantic.success.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isRight) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = if (isRight) SavoirExtras.semantic.success else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Question ${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isRight) SavoirExtras.semantic.success else MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = q.question,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Bonne réponse : ${q.options()[q.correctIndex]}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SavoirExtras.semantic.success,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
