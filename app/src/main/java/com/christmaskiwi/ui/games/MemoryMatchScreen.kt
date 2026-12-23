package com.christmaskiwi.ui.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.christmaskiwi.data.db.AlbumEntity
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.ui.MemoryMatchViewModel
import com.christmaskiwi.ui.components.MemoryPhoto

@Composable
fun MemoryMatchScreen(
    viewModel: MemoryMatchViewModel,
    photos: List<PhotoEntity>,
    albums: List<AlbumEntity> = emptyList(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var pairCount by remember { mutableStateOf(6) }
    var albumId by remember { mutableStateOf<String?>(null) }
    var albumMenuOpen by remember { mutableStateOf(false) }
    val selectedAlbumTitle = albums.firstOrNull { it.id == albumId }?.title ?: "Toate pozele"

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Inapoi") }
            Text("Cartonase cu amintiri", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        if (state.cards.isEmpty()) {
            Text("Gaseste perechile de poze, o sa fiu complet sincer e putin filler jocul asta ca sunt out of ideas, este un boss in cuphead cu acest joc si m am jucat recent si am zis na", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = pairCount == 6, onClick = { pairCount = 6 }, label = { Text("6 perechi") })
                FilterChip(selected = pairCount == 8, onClick = { pairCount = 8 }, label = { Text("8 perechi") })
            }
            Box {
                OutlinedButton(onClick = { albumMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Poze: $selectedAlbumTitle")
                }
                DropdownMenu(expanded = albumMenuOpen, onDismissRequest = { albumMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Toate pozele") },
                        onClick = { albumId = null; albumMenuOpen = false }
                    )
                    albums.forEach { album ->
                        DropdownMenuItem(
                            text = { Text(album.title) },
                            onClick = { albumId = album.id; albumMenuOpen = false }
                        )
                    }
                }
            }
            Button(
                onClick = { viewModel.startGame(pairCount, albumId) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Incepe jocul") }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } else {
            Text("${state.moves} mutari", color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.cards, key = { it.cardId }) { card ->
                    val photo = photos.firstOrNull { it.id == card.photoId }
                    val angle by animateFloatAsState(
                        targetValue = if (card.isFaceUp || card.isMatched) 180f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "memory card flip"
                    )
                    Card(
                        onClick = { viewModel.tapCard(card.cardId) },
                        enabled = !state.isResolvingPair && !card.isMatched && !card.isFaceUp,
                        modifier = Modifier.fillMaxWidth().aspectRatio(0.78f).graphicsLayer {
                            rotationY = angle
                            cameraDistance = 12f * density
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (card.isMatched) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (angle < 90f || photo == null) {
                                Text("✦", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            } else {
                                MemoryPhoto(
                                    sourceUri = photo.sourceUri,
                                    contentDescription = photo.caption,
                                    modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }
                                )
                            }
                        }
                    }
                }
            }
            val matchedPhoto = photos.firstOrNull { it.id == state.matchedPhotoId }
            if (matchedPhoto != null) {
                Text(
                    "Pereche gasita ${matchedPhoto.caption.ifBlank { "Sorry daca sunt 2 foarte apropriate ca poze nu am fost selectiv deloc la pozele de inceput." }}",
                    color = MaterialTheme.colorScheme.primary
                )
                if (matchedPhoto.story.isNotBlank()) {
                    Text(matchedPhoto.story, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (state.isComplete) {
                AnimatedVisibility(
                    visible = true,
                    enter = scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Text("✨ Alta stea de la ChatGpt repsect te iubesc femeie ✨", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                }
                OutlinedButton(onClick = { viewModel.startGame(pairCount, albumId) }) { Text("Inca o runda?") }
                TextButton(onClick = onBack) { Text("Gata") }
            } else {
                TextButton(onClick = { viewModel.startGame(pairCount, albumId) }) { Text("Joc nou") }
            }
        }
    }
}
