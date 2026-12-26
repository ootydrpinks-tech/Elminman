package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.CustomApiClient
import com.example.data.ai.ElminmanAiEngine
import com.example.data.model.AgentMode
import com.example.data.model.SavedQuiz
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.TagPill
import com.example.ui.theme.ElminmanBluePrimary
import com.example.ui.theme.ElminmanCyanAccent
import com.example.ui.theme.ElminmanNavyOutline
import com.example.ui.theme.ElminmanNavySurface
import com.example.ui.theme.ElminmanNavyVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun QuizCreatorScreen(
    savedQuizzes: List<SavedQuiz>,
    aiEngine: ElminmanAiEngine,
    onSaveQuiz: (SavedQuiz) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onCreateContinueLink: (title: String, summary: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()

    var topic by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("Medium") }
    var count by remember { mutableIntStateOf(5) }
    var isGenerating by remember { mutableStateOf(false) }
    var activeQuiz by remember { mutableStateOf<SavedQuiz?>(null) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var submitted by remember { mutableStateOf(false) }

    fun generateQuiz() {
        val cleanTopic = topic.trim()
        if (cleanTopic.length < 2 || isGenerating) return
        isGenerating = true
        submitted = false
        selectedAnswers.clear()
        scope.launch {
            try {
                val prompt = """
                    Create a $count-question multiple-choice quiz about "$cleanTopic" at $difficulty difficulty.
                    Respond with ONLY a valid JSON array (no markdown fences) in this exact shape:
                    [{"question":"...","options":["A","B","C","D"],"correctIndex":0,"explanation":"..."}]
                """.trimIndent()
                val collected = StringBuilder()
                aiEngine.streamMasterResponse(
                    prompt = prompt,
                    mode = AgentMode.RESEARCH,
                    memoryContext = "",
                    specialistOverride = "You are a precise Quiz Generator. Return ONLY valid JSON array matching the requested schema."
                ).collect { chunk ->
                    collected.setLength(0)
                    collected.append(chunk.accumulatedText)
                }
                val parsed = CustomApiClient.parseQuizJson(collected.toString())
                if (parsed.isEmpty()) {
                    onNotify("Could not parse quiz questions. Try again.")
                } else {
                    val quiz = SavedQuiz(
                        topic = cleanTopic,
                        difficulty = difficulty,
                        questions = parsed
                    )
                    activeQuiz = quiz
                    onSaveQuiz(quiz)
                    onNotify("Quiz created with ${parsed.size} questions!")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onNotify("Quiz error: ${e.localizedMessage ?: "Failed to generate."}")
            } finally {
                isGenerating = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ElminmanNavyVoid)
    ) {
        SubScreenHeader(
            title = "AI Quiz Creator",
            subtitle = "Let AI create a quiz for your subject",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        val q = activeQuiz
                        onCreateContinueLink(
                            "Quiz: ${q?.topic ?: topic.ifBlank { "Creator" }}",
                            q?.let { "Difficulty: ${it.difficulty}, ${it.questions.size} questions" } ?: "Quiz Creator"
                        )
                    },
                    modifier = Modifier.testTag("quiz_continue_button")
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = "Create Continue Link", tint = ElminmanCyanAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HudCard(borderColor = ElminmanCyanAccent.copy(alpha = 0.5f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Let AI Create Quiz for Your Subject", Icons.Outlined.Quiz, "LIVE AI")
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Enter any subject (Math, Science, Space, History...)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_topic_input")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Easy", "Medium", "Hard")) { diff ->
                                FilterChip(
                                    selected = difficulty == diff,
                                    onClick = { difficulty = diff },
                                    label = { Text(diff) }
                                )
                            }
                            items(listOf(3, 5, 8)) { n ->
                                FilterChip(
                                    selected = count == n,
                                    onClick = { count = n },
                                    label = { Text("$n Qs") }
                                )
                            }
                        }
                        Button(
                            onClick = ::generateQuiz,
                            enabled = topic.trim().length >= 2 && !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = ElminmanBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("generate_quiz_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("Generating quiz...")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Create Interactive Quiz")
                            }
                        }
                    }
                }
            }

            activeQuiz?.let { quiz ->
                item {
                    val score = quiz.questions.indices.count { selectedAnswers[it] == quiz.questions[it].correctIndex }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${quiz.topic} (${quiz.difficulty})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (submitted) {
                            TagPill("SCORE $score / ${quiz.questions.size}", if (score == quiz.questions.size) StatusVerified else StatusWarning)
                        }
                    }
                }

                items(quiz.questions.size) { qIdx ->
                    val q = quiz.questions[qIdx]
                    val chosen = selectedAnswers[qIdx]
                    HudCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Q${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            q.options.forEachIndexed { oIdx, opt ->
                                val isPicked = chosen == oIdx
                                val isRight = oIdx == q.correctIndex
                                val borderColor = when {
                                    submitted && isRight -> StatusVerified
                                    submitted && isPicked && !isRight -> StatusError
                                    isPicked -> ElminmanCyanAccent
                                    else -> ElminmanNavyOutline
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isPicked) ElminmanBluePrimary.copy(alpha = 0.2f) else ElminmanNavySurface,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !submitted) { selectedAnswers[qIdx] = oIdx }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (submitted && isRight) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Correct", tint = StatusVerified, modifier = Modifier.size(18.dp))
                                        }
                                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            if (submitted && q.explanation.isNotBlank()) {
                                Text("Explanation: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = ElminmanCyanAccent)
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { submitted = true },
                            enabled = !submitted && selectedAnswers.isNotEmpty(),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Check Score") }
                        OutlinedButton(
                            onClick = {
                                selectedAnswers.clear()
                                submitted = false
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Retry") }
                    }
                }
            }

            if (savedQuizzes.isNotEmpty()) {
                item { SectionHeader("Saved Quizzes", Icons.Outlined.Quiz, "${savedQuizzes.size}") }
                items(savedQuizzes, key = { it.id }) { q ->
                    HudCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeQuiz = q
                                    selectedAnswers.clear()
                                    submitted = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(q.topic, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${q.difficulty} · ${q.questions.size} questions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteQuiz(q.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete quiz", tint = StatusError)
                            }
                        }
                    }
                }
            }
        }
    }
}
