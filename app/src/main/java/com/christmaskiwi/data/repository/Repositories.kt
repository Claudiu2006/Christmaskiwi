package com.christmaskiwi.data.repository

import com.christmaskiwi.data.db.AlbumDao
import com.christmaskiwi.data.db.AlbumEntity
import com.christmaskiwi.data.db.AlbumPhotoCrossRef
import com.christmaskiwi.data.db.AlbumPhotoDao
import com.christmaskiwi.data.db.PhotoDao
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.data.db.TriviaDao
import com.christmaskiwi.data.db.TriviaQuestionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

/** Reads and changes photo records. It never deals with Compose UI. */
class PhotoRepository(private val photoDao: PhotoDao) {
    fun observeAll(): Flow<List<PhotoEntity>> = photoDao.observeAll()

    fun observeFavorites(): Flow<List<PhotoEntity>> = photoDao.observeFavorites()

    suspend fun getById(id: String): PhotoEntity? = photoDao.getById(id)

    suspend fun setFavorite(id: String, favorite: Boolean) {
        photoDao.setFavorite(id, favorite)
    }

    suspend fun toggleFavorite(id: String) {
        val photo = photoDao.getById(id) ?: return
        photoDao.setFavorite(id, !photo.isFavorite)
    }

    suspend fun insert(photo: PhotoEntity) = photoDao.insert(photo)

    suspend fun delete(id: String) = photoDao.deleteById(id)
}

/** Handles album records and the many-to-many links between albums and photos. */
class AlbumRepository(
    private val albumDao: AlbumDao,
    private val albumPhotoDao: AlbumPhotoDao
) {
    fun observeAlbums(): Flow<List<AlbumEntity>> = albumDao.observeAll()

    fun observePhotos(albumId: String): Flow<List<PhotoEntity>> =
        albumPhotoDao.observePhotos(albumId)

    fun observePhotoCount(albumId: String): Flow<Int> =
        albumPhotoDao.observePhotoCount(albumId)

    suspend fun getAlbum(id: String): AlbumEntity? = albumDao.getById(id)

    suspend fun createAlbum(title: String, description: String = ""): String {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Albumul trebuie sa aiba un nume, iubire :)" }
        val id = UUID.randomUUID().toString()
        albumDao.insert(
            AlbumEntity(
                id = id,
                title = cleanTitle,
                description = description.trim(),
                createdAt = System.currentTimeMillis(),
                isStarter = false
            )
        )
        return id
    }

    suspend fun renameAlbum(id: String, title: String, description: String) {
        val current = albumDao.getById(id) ?: return
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Albumul trebuie sa aiba un nume, iubire :)" }
        albumDao.update(current.copy(title = cleanTitle, description = description.trim()))
    }

    suspend fun setCoverPhoto(id: String, photoId: String?) {
        val current = albumDao.getById(id) ?: return
        albumDao.update(current.copy(coverPhotoId = photoId))
    }

    suspend fun clearCoversForPhoto(photoId: String) {
        albumDao.clearCoversForPhoto(photoId)
    }

    /** Deleting an album cascades to its link rows, never to the photos. */
    suspend fun deleteAlbum(id: String) = albumDao.deleteById(id)

    suspend fun addPhoto(albumId: String, photoId: String) {
        albumPhotoDao.addPhoto(AlbumPhotoCrossRef(albumId = albumId, photoId = photoId))
    }

    suspend fun addPhotos(albumId: String, photoIds: Collection<String>) {
        if (photoIds.isEmpty()) return
        albumPhotoDao.addPhotos(photoIds.distinct().map { photoId ->
            AlbumPhotoCrossRef(albumId = albumId, photoId = photoId)
        })
    }

    suspend fun removePhoto(albumId: String, photoId: String) {
        albumPhotoDao.removePhoto(albumId, photoId)
        val current = albumDao.getById(albumId) ?: return
        if (current.coverPhotoId == photoId) {
            val nextCover = albumPhotoDao.observePhotos(albumId)
                .first()
                .firstOrNull()
                ?.id
            albumDao.update(current.copy(coverPhotoId = nextCover))
        }
    }
}

/** Read-only question access plus the operations needed to edit seed questions. */
class TriviaRepository(private val triviaDao: TriviaDao) {
    fun observeQuestions(): Flow<List<TriviaQuestionEntity>> = triviaDao.observeAll()

    suspend fun getQuestions(): List<TriviaQuestionEntity> = triviaDao.getAll()

    suspend fun getRandomQuestion(): TriviaQuestionEntity? = triviaDao.getRandom()

    suspend fun deleteQuestion(id: String) = triviaDao.deleteById(id)
}
