package com.christmaskiwi.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumPhotoDao {
    /** Ignore a link that is already present in the album. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addPhoto(ref: AlbumPhotoCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addPhotos(refs: List<AlbumPhotoCrossRef>)

    @Query("DELETE FROM album_photos WHERE albumId = :albumId AND photoId = :photoId")
    suspend fun removePhoto(albumId: String, photoId: String)

    @Query("DELETE FROM album_photos WHERE albumId = :albumId")
    suspend fun removeAllFromAlbum(albumId: String)

    /** Photos in one album, ordered newest first when a date is known. */
    @Query(
        """
        SELECT photos.* FROM photos
        INNER JOIN album_photos ON photos.id = album_photos.photoId
        WHERE album_photos.albumId = :albumId
        ORDER BY photos.dateTaken DESC, photos.id ASC
        """
    )
    fun observePhotos(albumId: String): Flow<List<PhotoEntity>>

    @Query("SELECT COUNT(*) FROM album_photos WHERE albumId = :albumId")
    fun observePhotoCount(albumId: String): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM album_photos WHERE albumId = :albumId AND photoId = :photoId)")
    suspend fun contains(albumId: String, photoId: String): Boolean
}
