package com.christmaskiwi.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import androidx.room.withTransaction
import com.christmaskiwi.data.db.ChristmasDatabase
import com.christmaskiwi.data.db.PhotoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class PhotoImportItem(
    val uri: Uri,
    val caption: String = "",
    val story: String = ""
)

data class PhotoImportSummary(
    val addedCount: Int,
    val failedCount: Int,
    val firstFailure: String? = null
)

/** Copies picker selections into private storage and records the completed copy in Room. */
class PhotoImportRepository(
    context: Context,
    private val photos: PhotoRepository,
    private val albums: AlbumRepository,
    private val database: ChristmasDatabase
) {
    private val appContext = context.applicationContext

    suspend fun importUris(items: List<PhotoImportItem>): PhotoImportSummary = withContext(Dispatchers.IO) {
        val destinationDir = File(appContext.filesDir, "user_photos")
        check(destinationDir.exists() || destinationDir.mkdirs()) {
            "Nu am putut pregati locul pentru poze sunt prost rau smr eu."
        }

        var added = 0
        var failed = 0
        var firstFailure: String? = null
        items.forEach { item ->
            val uri = item.uri
            var stagedFile: File? = null
            var completedFile: File? = null
            var temporaryFile: File? = null
            try {
                // Picker URIs come from many different providers. Copy the selected
                // content once while its temporary read grant is active, then work
                // from our own file for metadata and image decoding.
                val staged = File(destinationDir, "${UUID.randomUUID()}.source")
                stagedFile = staged
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    staged.outputStream().buffered().use { output -> input.copyTo(output) }
                } ?: error("Nu am putut deschide poza aleasa. :(")
                check(staged.length() > 0L) { "Poza aleasa pare goala. Mai incearca una pls." }

                val metadata = readMetadata(staged)
                val bitmap = decodeDownsampled(staged)
                val filename = "${UUID.randomUUID()}.webp"
                val temporary = File(destinationDir, "$filename.tmp")
                temporaryFile = temporary
                val output = File(destinationDir, filename)

                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                val encoded = try {
                    temporary.outputStream().buffered().use { stream ->
                        bitmap.compress(format, 85, stream)
                    }
                } finally {
                    bitmap.recycle()
                }
                check(encoded) { "Poza asta nu vrea sa se micsoreze. Chat te rog help" }
                check(temporary.renameTo(output)) { "Nu am reusit sa salvez poza asta serios nush ce are" }
                temporaryFile = null
                completedFile = output

                photos.insert(
                    PhotoEntity(
                        id = UUID.randomUUID().toString(),
                        sourceUri = "user:$filename",
                        caption = item.caption.trim().ifBlank { "O amintire noua" },
                        story = item.story.trim(),
                        dateTaken = metadata.dateTaken,
                        isFavorite = false,
                        isBundled = false
                    )
                )
                completedFile = null // Room now owns a reference to this file.
                added++
            } catch (error: Exception) {
                completedFile?.delete()
                temporaryFile?.delete()
                failed++
                if (firstFailure == null) firstFailure = error.localizedMessage
            } finally {
                stagedFile?.delete()
            }
        }
        PhotoImportSummary(addedCount = added, failedCount = failed, firstFailure = firstFailure)
    }

    /** Removes photo rows and album-cover references atomically, then deletes private image copies. */
    suspend fun deletePhotos(photoIds: Collection<String>): Int = withContext(Dispatchers.IO) {
        val toDelete = photoIds.distinct().mapNotNull { photos.getById(it) }
        if (toDelete.isEmpty()) return@withContext 0

        database.withTransaction {
            toDelete.forEach { photo ->
                albums.clearCoversForPhoto(photo.id)
                photos.delete(photo.id)
            }
        }

        toDelete.forEach(::deletePrivatePhotoCopy)
        toDelete.size
    }

    private fun deletePrivatePhotoCopy(photo: PhotoEntity) {
        if (photo.isBundled || !photo.sourceUri.startsWith("user:")) return
        val root = File(appContext.filesDir, "user_photos").canonicalFile
        val filename = photo.sourceUri.removePrefix("user:")
        val file = File(root, filename).canonicalFile
        if (file.path.startsWith(root.path + File.separator) && file.isFile) {
            file.delete()
        }
    }

    private data class ImageMetadata(val dateTaken: Long?)

    private fun readMetadata(file: File): ImageMetadata {
        return try {
            val exif = ExifInterface(file.absolutePath)
            val dateText = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            val dateTaken = dateText?.let { text ->
                runCatching {
                    LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"))
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                }.getOrNull()
            }
            ImageMetadata(dateTaken)
        } catch (_: Exception) {
            ImageMetadata(null)
        }
    }

    private fun decodeDownsampled(file: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "E prea smecher ce imi dai aici nu pot sa citesc." }

        var sampleSize = 1
        val maxDimension = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDimension / sampleSize > MAX_EDGE * 2) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: error("Nu am reusit sa citesc poza asta. :(")

        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            }
        }
        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        val longest = maxOf(oriented.width, oriented.height)
        if (longest <= MAX_EDGE) return oriented
        val scale = MAX_EDGE.toFloat() / longest
        val resized = Bitmap.createScaledBitmap(
            oriented,
            (oriented.width * scale).toInt().coerceAtLeast(1),
            (oriented.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (resized !== oriented) oriented.recycle()
        return resized
    }

    private companion object {
        const val MAX_EDGE = 2400
    }
}
