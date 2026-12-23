package com.christmaskiwi.ui.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.ui.TriviaViewModel
import com.christmaskiwi.ui.components.MemoryPhoto
import org.json.JSONArray

@Composable
fun TriviaScreen(viewModel: TriviaViewModel, photos: List<PhotoEntity>, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Inapoi") }
            Text("Quizz get ready quizz", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        when {
            !state.isStarted -> {
                Text("Haide sa vedem cat de atenta ai fost draga", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = viewModel::startGame) { Text("Haide") }
            }
            state.isFinished -> {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Text("✨  Respect Chatgpt pentru aceasta steluta o dau iubitei mele  ✨", color = MaterialTheme.colorScheme.secondary)
                }
                Text("Ai raspuns corect la ${state.score} din ${state.questions.size}. te iubesc orice scor ai avea!", style = MaterialTheme.typography.titleLarge)
                Button(onClick = viewModel::playAgain) { Text("Round cate o fi") }
                OutlinedButton(onClick = onBack) { Text("Gata") }
            }
            else -> {
                val question = state.currentQuestion!!
                val options = JSONArray(question.optionsJson)
                val cluePhoto = photos.firstOrNull { it.id == question.relatedPhotoId }
                Text("Intrebarea ${state.questionIndex + 1} din ${state.questions.size} · Puncte ${state.score}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (cluePhoto != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            MemoryPhoto(
                                sourceUri = cluePhoto.sourceUri,
                                contentDescription = cluePhoto.caption.ifBlank { "Indiciu foto" },
                                modifier = Modifier.fillMaxWidth().height(320.dp),
                                contentScale = ContentScale.Fit
                            )
                            if (cluePhoto.caption.isNotBlank()) {
                                Text(cluePhoto.caption, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                            }
                        }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(question.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(18.dp))
                }
                (0 until options.length()).forEach { index ->
                    val chosen = state.selectedAnswer == index
                    val correct = index == question.correctIndex
                    val label = options.getString(index)
                    val container = when {
                        state.selectedAnswer == null -> MaterialTheme.colorScheme.surface
                        correct -> MaterialTheme.colorScheme.primaryContainer
                        chosen -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        onClick = { viewModel.answer(index) },
                        enabled = state.selectedAnswer == null,
                        shape = RoundedCornerShape(16.dp),
                        color = container,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label)
                            if (state.selectedAnswer != null && correct) Text("✓")
                            else if (chosen) Text("×")
                        }
                    }
                }
                AnimatedVisibility(
                    visible = state.selectedAnswer != null,
                    enter = fadeIn() + scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (state.selectedAnswer == question.correctIndex) "Corect, hai ca ai nimerit o" else "Raspunsul era ${options.getString(question.correctIndex)}, #ihatemyboyfriend",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Povestea pozei", style = MaterialTheme.typography.labelLarge)
                        Text(
                            cluePhoto?.story?.takeIf { it.isNotBlank() }
                                ?: if (cluePhoto == null) "Nu e nicio poza atasata la intrebarea asta."
                                else "Poza asta inca nu are poveste, saracuta :(",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Explicatia raspunsului", style = MaterialTheme.typography.labelLarge)
                        Text(
                            question.explanation.ifBlank { "N-am scris explicatia pentru asta inca :(" },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = viewModel::nextQuestion) { Text("Urmatoarea") }
                    }
                }
            }
        }
    }
}
