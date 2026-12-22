package com.christmaskiwi.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One memory photo. The image bytes live in app assets or private files; Room
 * stores only the location and the information shown by the app.
 *
 * sourceUri examples:
 *   asset:photos/photo_001.webp  -> app/src/main/assets/photos/photo_001.webp
 *   user:7a0...e2.webp           -> filesDir/user_photos/7a0...e2.webp
 *
 * dateTaken is epoch time in milliseconds, or null when the date is unknown.
 */
@Entity(
    tableName = "photos",
    indices = [
        Index(value = ["dateTaken"]),
        Index(value = ["isFavorite"])
    ]
)
data class PhotoEntity(
    @PrimaryKey
    val id: String,

    val sourceUri: String,

    val caption: String = "",

    val story: String = "",

    val dateTaken: Long? = null,

    val isFavorite: Boolean = false,

    val isBundled: Boolean = false
)
