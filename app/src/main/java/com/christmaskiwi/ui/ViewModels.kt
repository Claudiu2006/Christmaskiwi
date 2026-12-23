package com.christmaskiwi.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.christmaskiwi.data.db.ChristmasDatabase
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.data.db.TriviaQuestionEntity
import com.christmaskiwi.data.repository.AlbumRepository
import com.christmaskiwi.data.repository.PhotoImportRepository
import com.christmaskiwi.data.repository.PhotoImportItem
import com.christmaskiwi.data.repository.PhotoRepository
import com.christmaskiwi.data.repository.selectPhotoOfTheDay
import com.christmaskiwi.data.repository.TriviaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shared filter used by the Memories screen. */
enum class PhotoFilter { ALL, FAVORITES }

/** Home data is observed from Room, so edits made in Memories appear here too. */
class HomeViewModel(private val photosRepository: PhotoRepository) : ViewModel() {
    val photos: StateFlow<List<PhotoEntity>> = photosRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A stable featured item for today; it will not randomly change on recomposition. */
    val featuredPhoto: StateFlow<PhotoEntity?> = photosRepository.observeAll()
        .map { photos -> selectPhotoOfTheDay(photos) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** State and actions for the Memories grid, favorite filter, and album batch add. */
@OptIn(ExperimentalCoroutinesApi::class)
class MemoriesViewModel(
    private val photosRepository: PhotoRepository,
    private val albumsRepository: AlbumRepository,
    private val photoImportRepository: PhotoImportRepository
) : ViewModel() {
    private val _filter = MutableStateFlow(PhotoFilter.ALL)
    val filter: StateFlow<PhotoFilter> = _filter.asStateFlow()

    val photos: StateFlow<List<PhotoEntity>> = _filter
        .flatMapLatest { current ->
            if (current == PhotoFilter.FAVORITES) photosRepository.observeFavorites()
            else photosRepository.observeAll()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums = albumsRepository.observeAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    private val _selectedPhotoIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPhotoIds: StateFlow<Set<String>> = _selectedPhotoIds.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage: StateFlow<String?> = _importMessage.asStateFlow()

    fun setFilter(filter: PhotoFilter) {
        _filter.value = filter
    }

    fun toggleFavorite(photoId: String) {
        viewModelScope.launch { photosRepository.toggleFavorite(photoId) }
    }

    fun enterSelectionMode(firstPhotoId: String? = null) {
        _selectionMode.value = true
        if (firstPhotoId != null) _selectedPhotoIds.value += firstPhotoId
    }

    fun toggleSelection(photoId: String) {
        val updated = _selectedPhotoIds.value.toMutableSet()
        if (!updated.add(photoId)) updated.remove(photoId)
        _selectedPhotoIds.value = updated
        if (updated.isEmpty()) _selectionMode.value = false
    }

    fun cancelSelection() {
        _selectedPhotoIds.value = emptySet()
        _selectionMode.value = false
    }

    fun addSelectionToAlbum(albumId: String, onComplete: (Int) -> Unit = {}) {
        val selected = _selectedPhotoIds.value.toList()
        viewModelScope.launch {
            albumsRepository.addPhotos(albumId, selected)
            cancelSelection()
            onComplete(selected.size)
        }
    }

    fun importPhotos(items: List<PhotoImportItem>) {
        if (items.isEmpty() || _isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            _importMessage.value = null
            try {
                val result = photoImportRepository.importUris(items)
                val failureHint = result.firstFailure
                    ?.take(160)
                    ?.let { " Prima poza a facut figuri: $it" }
                    .orEmpty()
                _importMessage.value = when {
                    result.failedCount == 0 -> "${result.addedCount} poze adaugate, BINEEEE!"
                    result.addedCount == 0 -> "Nu am reusit sa adaug pozele e rau mai incearca pls odata.$failureHint"
                    else -> "${result.addedCount} poze adaugate; ${result.failedCount} n-au vrut sa se citeasca fac figuri :(. $failureHint"
                }
            } catch (error: Exception) {
                _importMessage.value = error.message ?: "Importul NU MERGE IN PLM. Mai incearca o data :(."
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun clearImportMessage() {
        _importMessage.value = null
    }

    fun deletePhotos(photoIds: Collection<String>, onComplete: (Int) -> Unit = {}) {
        val ids = photoIds.distinct()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _importMessage.value = null
            try {
                val deletedCount = photoImportRepository.deletePhotos(ids)
                cancelSelection()
                onComplete(deletedCount)
            } catch (error: Exception) {
                _importMessage.value = error.message ?: "Nu am reusit sa sterg pozele mai bine tu vrei sa scapi de mine."
            }
        }
    }
}

/** Album list and album detail state. */
@OptIn(ExperimentalCoroutinesApi::class)
class AlbumsViewModel(private val albumsRepository: AlbumRepository) : ViewModel() {
    val albums = albumsRepository.observeAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _openedAlbumId = MutableStateFlow<String?>(null)
    val openedAlbumId: StateFlow<String?> = _openedAlbumId.asStateFlow()

    val openedAlbumPhotos: StateFlow<List<PhotoEntity>> = _openedAlbumId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else albumsRepository.observePhotos(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun openAlbum(id: String) {
        _openedAlbumId.value = id
    }

    fun closeAlbum() {
        _openedAlbumId.value = null
    }

    fun createAlbum(title: String, description: String = "") {
        viewModelScope.launch {
            runCatching { albumsRepository.createAlbum(title, description) }
                .onFailure { _message.value = it.message ?: "Nu am reusit sa fac albumul try again " }
        }
    }

    fun renameAlbum(id: String, title: String, description: String) {
        viewModelScope.launch {
            runCatching { albumsRepository.renameAlbum(id, title, description) }
                .onFailure { _message.value = it.message ?: "Nu am reusit sa schimb numele albumului. Ma cac in gura mea" }
        }
    }

    fun deleteAlbum(id: String) {
        viewModelScope.launch { albumsRepository.deleteAlbum(id) }
    }

    fun removePhoto(albumId: String, photoId: String) {
        viewModelScope.launch { albumsRepository.removePhoto(albumId, photoId) }
    }

    fun setCoverPhoto(albumId: String, photoId: String?) {
        viewModelScope.launch { albumsRepository.setCoverPhoto(albumId, photoId) }
    }

    fun addPhotos(albumId: String, photoIds: Collection<String>) {
        viewModelScope.launch { albumsRepository.addPhotos(albumId, photoIds) }
    }

    fun clearMessage() {
        _message.value = null
    }
}

data class TriviaGameState(
    val questions: List<TriviaQuestionEntity> = emptyList(),
    val questionIndex: Int = 0,
    val selectedAnswer: Int? = null,
    val score: Int = 0,
    val isStarted: Boolean = false
) {
    val currentQuestion: TriviaQuestionEntity?
        get() = questions.getOrNull(questionIndex)

    val isFinished: Boolean
        get() = isStarted && (questions.isEmpty() || questionIndex >= questions.size)
}

/** Trivia session state. Answering once locks the choices until Next is pressed. */
class TriviaViewModel(private val triviaRepository: TriviaRepository) : ViewModel() {
    private val _state = MutableStateFlow(TriviaGameState())
    val state: StateFlow<TriviaGameState> = _state.asStateFlow()

    fun startGame() {
        viewModelScope.launch {
            val questions = triviaRepository.getQuestions().shuffled()
            _state.value = TriviaGameState(questions = questions, isStarted = true)
        }
    }

    fun answer(index: Int) {
        val current = _state.value
        val question = current.currentQuestion ?: return
        if (current.selectedAnswer != null || index !in 0..3) return
        _state.value = current.copy(
            selectedAnswer = index,
            score = current.score + if (index == question.correctIndex) 1 else 0
        )
    }

    fun nextQuestion() {
        val current = _state.value
        if (current.selectedAnswer == null) return
        _state.value = current.copy(
            questionIndex = current.questionIndex + 1,
            selectedAnswer = null
        )
    }

    fun playAgain() = startGame()
}

/** Supplies an ordered photo list and current photo to the swipeable viewer. */
class PhotoViewerViewModel(private val photosRepository: PhotoRepository) : ViewModel() {
    private val _photoId = MutableStateFlow<String?>(null)

    val photos: StateFlow<List<PhotoEntity>> = photosRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentPhoto: StateFlow<PhotoEntity?> = combine(_photoId, photosRepository.observeAll()) { id, all ->
        all.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun showPhoto(id: String) {
        _photoId.value = id
    }

    fun showPhotoAt(index: Int) {
        _photoId.value = photos.value.getOrNull(index)?.id
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch { photosRepository.toggleFavorite(id) }
    }
}

data class MatchCardState(
    val cardId: String,
    val photoId: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

data class MemoryMatchState(
    val cards: List<MatchCardState> = emptyList(),
    val moves: Int = 0,
    val isResolvingPair: Boolean = false,
    val matchedPhotoId: String? = null,
    val message: String? = null
) {
    val isComplete: Boolean get() = cards.isNotEmpty() && cards.all { it.isMatched }
}

/** Owns the match board so recomposition cannot reshuffle it. */
class MemoryMatchViewModel(
    private val photosRepository: PhotoRepository,
    private val albumsRepository: AlbumRepository
) : ViewModel() {
    private val _state = MutableStateFlow(MemoryMatchState())
    val state: StateFlow<MemoryMatchState> = _state.asStateFlow()
    private var mismatchJob: kotlinx.coroutines.Job? = null

    fun startGame(pairCount: Int = 6, albumId: String? = null) {
        require(pairCount == 6 || pairCount == 8) { "Alege 6 sau 8 perechi (6 daca esti pussy)" }
        mismatchJob?.cancel()
        viewModelScope.launch {
            val source = if (albumId == null) {
                photosRepository.observeAll().first()
            } else {
                albumsRepository.observePhotos(albumId).first()
            }
            val chosen = source.shuffled().take(pairCount)
            if (chosen.size < pairCount) {
                _state.value = MemoryMatchState(
                    message = "Albumul are doar ${chosen.size} poze. Alege mai putine perechi sau alt album"
                )
                return@launch
            }

            val cards = chosen.flatMap { photo ->
                listOf(
                    MatchCardState(cardId = "${photo.id}-a", photoId = photo.id),
                    MatchCardState(cardId = "${photo.id}-b", photoId = photo.id)
                )
            }.shuffled()
            _state.value = MemoryMatchState(cards = cards)
        }
    }

    fun tapCard(cardId: String) {
        val before = _state.value
        if (before.isResolvingPair || before.isComplete) return
        val tapped = before.cards.firstOrNull { it.cardId == cardId } ?: return
        if (tapped.isFaceUp || tapped.isMatched) return

        val flipped = before.cards.map {
            if (it.cardId == cardId) it.copy(isFaceUp = true) else it
        }
        val faceUp = flipped.filter { it.isFaceUp && !it.isMatched }
        if (faceUp.size < 2) {
            _state.value = before.copy(cards = flipped, matchedPhotoId = null)
            return
        }

        val first = faceUp[0]
        val second = faceUp[1]
        val moves = before.moves + 1
        if (first.photoId == second.photoId) {
            _state.value = before.copy(
                cards = flipped.map {
                    if (it.cardId == first.cardId || it.cardId == second.cardId) {
                        it.copy(isMatched = true)
                    } else it
                },
                moves = moves,
                matchedPhotoId = first.photoId
            )
        } else {
            _state.value = before.copy(cards = flipped, moves = moves, isResolvingPair = true)
            mismatchJob = viewModelScope.launch {
                delay(850)
                _state.value = _state.value.copy(
                    cards = _state.value.cards.map {
                        if (it.cardId == first.cardId || it.cardId == second.cardId) {
                            it.copy(isFaceUp = false)
                        } else it
                    },
                    isResolvingPair = false
                )
            }
        }
    }
}

/** Creates the repositories once and supplies them to screen ViewModels. */
class ChristmasKiwiViewModelFactory(context: Context) : ViewModelProvider.Factory {
    private val database = ChristmasDatabase.getInstance(context.applicationContext)
    private val photoRepository = PhotoRepository(database.photoDao())
    private val albumRepository = AlbumRepository(database.albumDao(), database.albumPhotoDao())
    private val photoImportRepository = PhotoImportRepository(
        context = context.applicationContext,
        photos = photoRepository,
        albums = albumRepository,
        database = database
    )
    private val triviaRepository = TriviaRepository(database.triviaDao())

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(photoRepository)
            modelClass.isAssignableFrom(MemoriesViewModel::class.java) ->
                MemoriesViewModel(photoRepository, albumRepository, photoImportRepository)
            modelClass.isAssignableFrom(AlbumsViewModel::class.java) ->
                AlbumsViewModel(albumRepository)
            modelClass.isAssignableFrom(TriviaViewModel::class.java) ->
                TriviaViewModel(triviaRepository)
            modelClass.isAssignableFrom(PhotoViewerViewModel::class.java) ->
                PhotoViewerViewModel(photoRepository)
            modelClass.isAssignableFrom(MemoryMatchViewModel::class.java) ->
                MemoryMatchViewModel(photoRepository, albumRepository)
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}
