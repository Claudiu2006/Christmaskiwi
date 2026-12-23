package com.christmaskiwi.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {
    @Query("SELECT * FROM albums ORDER BY isStarter DESC, createdAt ASC, title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AlbumEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(album: AlbumEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(albums: List<AlbumEntity>)

    @Update
    suspend fun update(album: AlbumEntity)

    @Query("UPDATE albums SET coverPhotoId = NULL WHERE coverPhotoId = :photoId")
    suspend fun clearCoversForPhoto(photoId: String)

    /** Foreign-key cascade removes album-photo links, but never the photos. */
    @Query("DELETE FROM albums WHERE id = :id")
    suspend fun deleteById(id: String)
}
