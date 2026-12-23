package com.christmaskiwi.ui.memories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.christmaskiwi.data.db.AlbumEntity
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.data.repository.PhotoImportItem
import com.christmaskiwi.ui.AlbumsViewModel
import com.christmaskiwi.ui.MemoriesViewModel
import com.christmaskiwi.ui.PhotoFilter
import com.christmaskiwi.ui.PhotoViewerViewModel
import com.christmaskiwi.ui.components.MemoryPhoto
import com.christmaskiwi.ui.theme.PurpleAccent
import java.util.Date
import java.util.Locale

@Composable
fun MemoriesScreen(
    viewModel: MemoriesViewModel,
    onOpenPhoto: (String) -> Unit
) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedPhotoIds.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val importing by viewModel.isImporting.collectAsStateWithLifecycle()
    val importMessage by viewModel.importMessage.collectAsStateWithLifecycle()
    var showAlbumPicker by remember { mutableStateOf(false) }
    var showDeleteSelected by remember { mutableStateOf(false) }
    var photoDrafts by remember { mutableStateOf<List<PhotoImportItem>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 100)
    ) { uris -> photoDrafts = uris.map { uri -> PhotoImportItem(uri) } }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> photoDrafts = uris.map { uri -> PhotoImportItem(uri) } }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Amintiri", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(
                enabled = !importing && photoDrafts.isEmpty(),
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) { Text(if (importing) "Adauga…" else "＋ Adauga fotografii") }
        }
        TextButton(
            onClick = { filePicker.launch(arrayOf("image/*")) },
            enabled = !importing && photoDrafts.isEmpty(),
            modifier = Modifier.align(Alignment.End).padding(bottom = 2.dp)
        ) {
            Text("Alege din fisiere direct")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            FilterChip(selected = filter == PhotoFilter.ALL, onClick = { viewModel.setFilter(PhotoFilter.ALL) }, label = { Text("Toate") })
            FilterChip(selected = filter == PhotoFilter.FAVORITES, onClick = { viewModel.setFilter(PhotoFilter.FAVORITES) }, label = { Text("Favorite") })
            if (!selectionMode) {
                TextButton(onClick = { viewModel.enterSelectionMode() }) { Text("Selecteaza") }
            } else {
                TextButton(onClick = viewModel::cancelSelection) { Text("Anuleaza") }
            }
        }

        if (importing) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(" Salvez o copie aici, promit ca nu o pierd…", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (importMessage != null) {
            TextButton(onClick = viewModel::clearImportMessage) {
                Text("$importMessage   ×", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (photos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (filter == PhotoFilter.FAVORITES) "Inca nu ai poze favorite:(." else "NU AI POZE :(. Adauga o memorie hai.")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(photos, key = { it.id }) { photo ->
                    PhotoGridTile(
                        photo = photo,
                        selected = photo.id in selectedIds,
                        selectionMode = selectionMode,
                        onClick = {
                            if (selectionMode) viewModel.toggleSelection(photo.id) else onOpenPhoto(photo.id)
                        },
                        onLongClick = { viewModel.enterSelectionMode(photo.id) },
                        onFavorite = { viewModel.toggleFavorite(photo.id) }
                    )
                }
            }
        }
    }

    if (selectionMode && selectedIds.isNotEmpty()) {
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${selectedIds.size} poze selectate", modifier = Modifier.weight(1f))
                TextButton(onClick = { showDeleteSelected = true }) { Text("Sterge :(") }
                Button(onClick = { showAlbumPicker = true }) { Text("Adauga la album") }
            }
        }
    }

    if (showAlbumPicker) {
        AlbumPickerDialog(
            albums = albums,
            onDismiss = { showAlbumPicker = false },
            onChoose = { album ->
                viewModel.addSelectionToAlbum(album.id)
                showAlbumPicker = false
            }
        )
    }

    if (showDeleteSelected) {
        AlertDialog(
            onDismissRequest = { showDeleteSelected = false },
            title = { Text("Sterge ${selectedIds.size} amintiri? :( ") },
            text = { Text("Aceste poze o sa fie sterse si din albume si din memorie serios faci asta urat niko urat :(.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePhotos(selectedIds)
                    showDeleteSelected = false
                }) { Text("Sterge", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteSelected = false }) { Text("Anuleaza :)") } }
        )
    }

    if (photoDrafts.isNotEmpty()) {
        PhotoDetailsDialog(
            drafts = photoDrafts,
            onDraftChange = { index, updated ->
                photoDrafts = photoDrafts.toMutableList().also { it[index] = updated }
            },
            onDismiss = { photoDrafts = emptyList() },
            onAdd = {
                val selected = photoDrafts
                photoDrafts = emptyList()
                viewModel.importPhotos(selected)
            }
        )
    }
}

@Composable
private fun PhotoDetailsDialog(
    drafts: List<PhotoImportItem>,
    onDraftChange: (Int, PhotoImportItem) -> Unit,
    onDismiss: () -> Unit,
    onAdd: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (drafts.size == 1) "Povestea pozei" else "Povestile pozelor") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(drafts, key = { index, draft -> "${draft.uri}-$index" }) { index, draft ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = draft.uri,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                "Poza ${index + 1} (da-i un nume si o poveste)",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = draft.caption,
                            onValueChange = { onDraftChange(index, draft.copy(caption = it)) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Caption / titlu") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draft.story,
                            onValueChange = { onDraftChange(index, draft.copy(story = it)) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Povestea din spate") },
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAdd) { Text("Adauga ${drafts.size} poze") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Lasa pe alta data") }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoGridTile(
    photo: PhotoEntity,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorite: () -> Unit
) {
    Column {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            MemoryPhoto(photo.sourceUri, photo.caption.ifBlank { "Amintire" }, Modifier.fillMaxSize())
            if (photo.isFavorite) {
                Surface(
                    color = Color.Black.copy(alpha = 0.46f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Text("♥", color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            if (selected) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)), contentAlignment = Alignment.Center) {
                    Text("✓", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                }
            }
            if (!selectionMode) {
                IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp)) {
                    Text(if (photo.isFavorite) "♥" else "♡", color = if (photo.isFavorite) Color(0xFFFFC5D0) else Color.White)
                }
            }
        }
        Text(
            photo.caption.ifBlank { "Amintire fara nume" },
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 3.dp, top = 4.dp)
        )
    }
}

@Composable
private fun AlbumPickerDialog(
    albums: List<AlbumEntity>,
    onDismiss: () -> Unit,
    onChoose: (AlbumEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Selecteaza un album") },
        text = {
            if (albums.isEmpty()) Text("Te rog sa creezi un album.")
            else Column {
                albums.forEach { album ->
                    TextButton(onClick = { onChoose(album) }, modifier = Modifier.fillMaxWidth()) {
                        Text(album.title, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Inchide") } }
    )
}

@Composable
fun PhotoViewerScreen(
    initialPhotoId: String,
    viewerViewModel: PhotoViewerViewModel,
    albumsViewModel: AlbumsViewModel,
    memoriesViewModel: MemoriesViewModel,
    onBack: () -> Unit
) {
    val photos by viewerViewModel.photos.collectAsStateWithLifecycle()
    val albums by albumsViewModel.albums.collectAsStateWithLifecycle()
    val deleteMessage by memoriesViewModel.importMessage.collectAsStateWithLifecycle()
    var showAlbumPicker by remember { mutableStateOf(false) }
    var showDeletePhoto by remember { mutableStateOf(false) }
    var storyExpanded by remember { mutableStateOf(false) }
    val startIndex = remember(photos, initialPhotoId) {
        photos.indexOfFirst { it.id == initialPhotoId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { photos.size })
    LaunchedEffect(initialPhotoId) { viewerViewModel.showPhoto(initialPhotoId) }
    LaunchedEffect(startIndex, photos.size) {
        if (photos.isNotEmpty() && pagerState.currentPage != startIndex) pagerState.scrollToPage(startIndex)
    }
    LaunchedEffect(pagerState.currentPage) { storyExpanded = false }
    val photo = photos.getOrNull(pagerState.currentPage)

    AnimatedVisibility(
        visible = true,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn() + scaleIn(initialScale = 0.96f)
    ) {
      Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("← Inapoi") }
            if (photos.isNotEmpty()) Text("${pagerState.currentPage + 1} / ${photos.size}")
            if (photo != null) {
                IconButton(onClick = { viewerViewModel.toggleFavorite(photo.id) }) {
                    Text(if (photo.isFavorite) "♥" else "♡", color = PurpleAccent)
                }
            }
        }

        if (photos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Acesta amintire nu mai exista :(((.") }
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                val pagePhoto = photos[page]
                MemoryPhoto(
                    pagePhoto.sourceUri,
                    pagePhoto.caption.ifBlank { "Poza cu amintire" },
                    Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
                    contentScale = ContentScale.Fit
                )
            }
            if (photo != null) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(photo.caption.ifBlank { "Un moment in timp" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        photo.dateTaken?.let { java.text.SimpleDateFormat("d MMMM yyyy", Locale("ro", "RO")).format(Date(it)) } ?: "Data e un mister :)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    if (photo.story.isNotBlank()) {
                        TextButton(onClick = { storyExpanded = !storyExpanded }) {
                            Text(if (storyExpanded) "Ascunde povestea:(" else "Citeste povestea:)")
                        }
                        if (storyExpanded) Text(photo.story, style = MaterialTheme.typography.bodyLarge)
                    }
                    OutlinedButton(onClick = { showAlbumPicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Adauga la album")
                    }
                    TextButton(onClick = { showDeletePhoto = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sterge din memorii :(", color = MaterialTheme.colorScheme.error)
                    }
                    deleteMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
      }
    }

    if (showAlbumPicker && photo != null) {
        AlbumPickerDialog(
            albums = albums,
            onDismiss = { showAlbumPicker = false },
            onChoose = { album ->
                albumsViewModel.addPhotos(album.id, listOf(photo.id))
                showAlbumPicker = false
            }
        )
    }

    if (showDeletePhoto && photo != null) {
        AlertDialog(
            onDismissRequest = { showDeletePhoto = false },
            title = { Text("STERGE POZA?") },
            text = { Text("NU MA STERGE NU O SA DISPAR COMPLET NU AI CUM SA UNDO") },
            confirmButton = {
                TextButton(onClick = {
                    memoriesViewModel.deletePhotos(listOf(photo.id)) { onBack() }
                    showDeletePhoto = false
                }) { Text("Sterge", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeletePhoto = false }) { Text("ANULEAZA PLS") } }
        )
    }
}
