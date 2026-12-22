package com.christmaskiwi.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** An album is a named collection of photos. Photos are linked separately. */
@Entity(
    tableName = "albums",
    indices = [Index(value = ["createdAt"])]
)
data class AlbumEntity(
    @PrimaryKey
    val id: String,

    val title: String,

    val description: String = "",

    /** ID of the photo used for the album cover, or null for an automatic placeholder. */
    val coverPhotoId: String? = null,

    /** Epoch time in milliseconds. */
    val createdAt: Long = System.currentTimeMillis(),

    /** True for an album provided by seed.json. */
    val isStarter: Boolean = false
)
