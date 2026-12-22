package com.christmaskiwi.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    /** Observe all photos. The Flow emits a new list whenever the table changes. */
    @Query("SELECT * FROM photos ORDER BY dateTaken DESC, id ASC")
    fun observeAll(): Flow<List<PhotoEntity>>

    /** Observe only favorite photos. */
    @Query("SELECT * FROM photos WHERE isFavorite = 1 ORDER BY dateTaken DESC, id ASC")
    fun observeFavorites(): Flow<List<PhotoEntity>>

    /** Read one photo for a viewer or widget. Returns null when the ID is unknown. */
    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotoEntity?

    /** Insert one photo; an existing ID is left unchanged. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(photo: PhotoEntity)

    /** Insert a batch; existing IDs are left unchanged. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(photos: List<PhotoEntity>)

    @Update
    suspend fun update(photo: PhotoEntity)

    @Query("UPDATE photos SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int
}
