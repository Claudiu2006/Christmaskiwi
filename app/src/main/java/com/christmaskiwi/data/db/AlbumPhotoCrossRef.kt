package com.christmaskiwi.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Join table for the many-to-many relationship between albums and photos.
 * The pair (albumId, photoId) is unique, so the same photo cannot be added to
 * the same album twice. Deleting an album/photo removes only these link rows.
 */
@Entity(
    tableName = "album_photos",
    primaryKeys = ["albumId", "photoId"],
    indices = [Index(value = ["photoId"])],
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["photoId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AlbumPhotoCrossRef(
    val albumId: String,
    val photoId: String
)
