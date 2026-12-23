package com.christmaskiwi.ui.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.christmaskiwi.data.db.AlbumEntity
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.ui.AlbumsViewModel
import com.christmaskiwi.ui.MemoriesViewModel
import com.christmaskiwi.ui.components.MemoryPhoto

@Composable
fun AlbumsScreen(
    albumsViewModel: AlbumsViewModel,
    memoriesViewModel: MemoriesViewModel,
    onOpenPhoto: (String) -> Unit
) {
    val albums by albumsViewModel.albums.collectAsStateWithLifecycle()
    val allPhotos by memoriesViewModel.photos.collectAsStateWithLifecycle()
    val openedAlbumId by albumsViewModel.openedAlbumId.collectAsStateWithLifecycle()
    val openedPhotos by albumsViewModel.openedAlbumPhotos.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var editAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    var deleteAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    var showAddPhotos by remember { mutableStateOf(false) }

    val openedAlbum = albums.firstOrNull { it.id == openedAlbumId }
    if (openedAlbum != null) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = albumsViewModel::closeAlbum) { Text("← Albume") }
                Row {
                    TextButton(onClick = { editAlbum = openedAlbum }) { Text("Editeaza") }
                    TextButton(onClick = { deleteAlbum = openedAlbum }) { Text("Sterge") }
                }
            }
            Text(openedAlbum.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (openedAlbum.description.isNotBlank()) {
                Text(openedAlbum.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { showAddPhotos = true }, modifier = Modifier.padding(vertical = 12.dp)) {
                Text("Adauga poze")
            }

            if (openedPhotos.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Albumul asta asteapta amintiri. BAGA HAI")
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(112.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(openedPhotos, key = { it.id }) { photo ->
                        AlbumPhotoTile(
                            photo = photo,
                            isCover = photo.id == openedAlbum.coverPhotoId,
                            onOpen = { onOpenPhoto(photo.id) },
                            onCover = { albumsViewModel.setCoverPhoto(openedAlbum.id, photo.id) },
                            onRemove = { albumsViewModel.removePhoto(openedAlbum.id, photo.id) }
                        )
                    }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Albume", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { showCreate = true }) { Text("＋ Album nou") }
            }
            if (albums.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Fa un album pentru pozele tale preferate, daca nu faci ma supar") }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(albums, key = { it.id }) { album ->
                        val cover = allPhotos.firstOrNull { it.id == album.coverPhotoId }
                        AlbumListCard(album, cover, onClick = { albumsViewModel.openAlbum(album.id) })
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlbumEditDialog(
            title = "Album nou",
            initialTitle = "",
            initialDescription = "",
            onDismiss = { showCreate = false },
            onSave = { title, description ->
                albumsViewModel.createAlbum(title, description)
                showCreate = false
            }
        )
    }
    editAlbum?.let { album ->
        AlbumEditDialog(
            title = "Editeaza albumul",
            initialTitle = album.title,
            initialDescription = album.description,
            onDismiss = { editAlbum = null },
            onSave = { title, description ->
                albumsViewModel.renameAlbum(album.id, title, description)
                editAlbum = null
            }
        )
    }
    deleteAlbum?.let { album ->
        AlertDialog(
            onDismissRequest = { deleteAlbum = null },
            title = { Text("Stergem albumul ${album.title}? :( ") },
            text = { Text("Albumul dispare, dar pozele raman la Amintiri dar totusi urat ca stergi albumul aiurea") },
            confirmButton = {
                TextButton(onClick = {
                    albumsViewModel.deleteAlbum(album.id)
                    deleteAlbum = null
                }) { Text("Sterge") }
            },
            dismissButton = { TextButton(onClick = { deleteAlbum = null }) { Text("Lasa-l") } }
        )
    }
    if (showAddPhotos && openedAlbum != null) {
        AddPhotosToAlbumDialog(
            photos = allPhotos,
            alreadyInAlbum = openedPhotos.mapTo(mutableSetOf()) { it.id },
            onDismiss = { showAddPhotos = false },
            onAdd = { ids ->
                albumsViewModel.addPhotos(openedAlbum.id, ids)
                showAddPhotos = false
            }
        )
    }
}

@Composable
private fun AlbumListCard(album: AlbumEntity, cover: PhotoEntity?, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (cover != null) {
                MemoryPhoto(cover.sourceUri, cover.caption, Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)))
            } else {
                Box(Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Text("♡", color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(album.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    album.description.ifBlank { if (album.isStarter) "O gramada mica de amintiri" else "Colectia ta personala nu ma bag" },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AlbumPhotoTile(
    photo: PhotoEntity,
    isCover: Boolean,
    onOpen: () -> Unit,
    onCover: () -> Unit,
    onRemove: () -> Unit
) {
    Column {
        MemoryPhoto(
            photo.sourceUri,
            photo.caption,
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
        )
        TextButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text(photo.caption.ifBlank { "Deschide poza" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = onCover,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Text(
                    if (isCover) "Coperta ✓" else "Coperta",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            TextButton(
                onClick = onRemove,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
            ) {
                Text(
                    "Scoate",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AlbumEditDialog(
    title: String,
    initialTitle: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var albumTitle by remember(title, initialTitle) { mutableStateOf(initialTitle) }
    var description by remember(title, initialDescription) { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(albumTitle, { albumTitle = it }, label = { Text("Numele albumului") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Descriere este optional dar am muncit la asta pune pls") })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(albumTitle, description) }, enabled = albumTitle.isNotBlank()) { Text("Gata") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuleaza ") } }
    )
}

@Composable
private fun AddPhotosToAlbumDialog(
    photos: List<PhotoEntity>,
    alreadyInAlbum: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (List<String>) -> Unit
) {
    val selected = remember { mutableStateOf(emptySet<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alege pozele") },
        text = {
            if (photos.isEmpty()) Text("Nu ai poze de adaugat inca L")
            else LazyColumn(modifier = Modifier.height(320.dp)) {
                items(photos, key = { it.id }) { photo ->
                    val alreadyAdded = photo.id in alreadyInAlbum
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(
                            checked = alreadyAdded || photo.id in selected.value,
                            enabled = !alreadyAdded,
                            onCheckedChange = { checked ->
                                selected.value = if (checked) selected.value + photo.id else selected.value - photo.id
                            }
                        )
                        Text(photo.caption.ifBlank { "Poza cu amintire" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(selected.value.toList()) }) { Text("Adauga ${selected.value.size}") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuleaza :) ") } }
    )
}
