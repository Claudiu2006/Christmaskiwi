package com.christmaskiwi.data.seed

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.christmaskiwi.data.db.AlbumEntity
import com.christmaskiwi.data.db.AlbumPhotoCrossRef
import com.christmaskiwi.data.db.ChristmasDatabase
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.data.db.TriviaQuestionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

private val Context.seedDataStore by preferencesDataStore(name = "christmaskiwi_seed_preferences")

/** Imports assets/seed.json on the first successful app launch only. */
object SeedImporter {
    private val importedKey = booleanPreferencesKey("seed_imported")
    private val mutex = Mutex()

    /**
     * Parse and validate the bundled seed, write all rows in a single Room
     * transaction, then record completion in DataStore. If anything fails,
     * the flag remains false and a later app launch can retry.
     */
    suspend fun seedIfNeeded(context: Context, database: ChristmasDatabase) {
        val appContext = context.applicationContext

        // Avoid two simultaneous callers both trying to perform the import.
        mutex.withLock {
            val alreadyImported = appContext.seedDataStore.data.first()[importedKey] == true
            if (alreadyImported) return

            val seed = withContext(Dispatchers.IO) {
                val json = appContext.assets.open("seed.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                parseAndValidate(json, appContext)
            }

            database.withTransaction {
                database.photoDao().insertAll(seed.photos)
                database.albumDao().insertAll(seed.albums)
                database.albumPhotoDao().addPhotos(seed.albumPhotoLinks)
                database.triviaDao().insertAll(seed.triviaQuestions)
            }

            // Set this only after the Room transaction succeeds.
            appContext.seedDataStore.edit { preferences ->
                preferences[importedKey] = true
            }
        }
    }

    private data class ParsedSeed(
        val photos: List<PhotoEntity>,
        val albums: List<AlbumEntity>,
        val albumPhotoLinks: List<AlbumPhotoCrossRef>,
        val triviaQuestions: List<TriviaQuestionEntity>
    )

    private fun parseAndValidate(jsonText: String, context: Context): ParsedSeed {
        val root = JSONObject(jsonText)
        val photosJson = root.getJSONArray("photos")
        val albumsJson = root.optJSONArray("albums") ?: JSONArray()
        val triviaJson = root.optJSONArray("trivia") ?: JSONArray()

        val photoIds = mutableSetOf<String>()
        val photos = buildList {
            for (index in 0 until photosJson.length()) {
                val item = photosJson.getJSONObject(index)
                val id = item.requiredString("id", "photos[$index]")
                val assetPath = item.requiredString("file", "photos[$index]")
                require(assetPath.startsWith("photos/") && !assetPath.contains("..")) {
                    "photos[$index].file must be a safe path under assets/photos/."
                }
                require(photoIds.add(id)) { "Duplicate photo id '$id' in seed.json." }

                // Fail before touching Room if an asset reference is misspelled.
                context.assets.open(assetPath).use { /* Confirm that the asset exists. */ }

                val dateText = item.optString("dateTaken", "").trim()
                val dateTaken = if (dateText.isEmpty()) {
                    null
                } else {
                    try {
                        LocalDate.parse(dateText)
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    } catch (error: Exception) {
                        throw IllegalArgumentException(
                            "photos[$index].dateTaken must be blank or YYYY-MM-DD.", error
                        )
                    }
                }

                add(
                    PhotoEntity(
                        id = id,
                        sourceUri = "asset:$assetPath",
                        caption = item.optString("caption", ""),
                        story = item.optString("story", ""),
                        dateTaken = dateTaken,
                        isFavorite = item.optBoolean("favorite", false),
                        isBundled = true
                    )
                )
            }
        }

        val albumIds = mutableSetOf<String>()
        val albums = mutableListOf<AlbumEntity>()
        val albumPhotoLinks = mutableListOf<AlbumPhotoCrossRef>()
        for (index in 0 until albumsJson.length()) {
            val item = albumsJson.getJSONObject(index)
            val id = item.requiredString("id", "albums[$index]")
            require(albumIds.add(id)) { "Duplicate album id '$id' in seed.json." }

            val coverPhotoId = item.optionalString("coverPhotoId")
            require(coverPhotoId == null || coverPhotoId in photoIds) {
                "Album '$id' refers to missing cover photo '$coverPhotoId'."
            }

            albums += AlbumEntity(
                id = id,
                title = item.requiredString("title", "albums[$index]"),
                description = item.optString("description", ""),
                coverPhotoId = coverPhotoId,
                createdAt = System.currentTimeMillis() + index,
                isStarter = true
            )

            val photoIdsJson = item.optJSONArray("photoIds") ?: JSONArray()
            val linkedIds = mutableSetOf<String>()
            for (photoIndex in 0 until photoIdsJson.length()) {
                val photoId = photoIdsJson.getString(photoIndex)
                require(photoId in photoIds) {
                    "Album '$id' refers to missing photo '$photoId'."
                }
                // Ignore repeated IDs in the seed instead of creating duplicates.
                if (linkedIds.add(photoId)) {
                    albumPhotoLinks += AlbumPhotoCrossRef(albumId = id, photoId = photoId)
                }
            }
        }

        val triviaIds = mutableSetOf<String>()
        val triviaQuestions = buildList {
            for (index in 0 until triviaJson.length()) {
                val item = triviaJson.getJSONObject(index)
                val id = item.requiredString("id", "trivia[$index]")
                require(triviaIds.add(id)) { "Duplicate trivia id '$id' in seed.json." }

                val optionsJson = item.optJSONArray("options")
                    ?: throw IllegalArgumentException("trivia[$index].options must be an array.")
                require(optionsJson.length() == 4) {
                    "Trivia question '$id' must have exactly four options."
                }
                val options = List(4) { optionIndex ->
                    optionsJson.getString(optionIndex).also { option ->
                        require(option.isNotBlank()) {
                            "Trivia question '$id' has a blank option at index $optionIndex."
                        }
                    }
                }

                val correctIndex = item.getInt("correctIndex")
                require(correctIndex in 0..3) {
                    "Trivia question '$id' correctIndex must be between 0 and 3."
                }

                val relatedPhotoId = item.optionalString("relatedPhotoId")
                require(relatedPhotoId == null || relatedPhotoId in photoIds) {
                    "Trivia question '$id' refers to missing photo '$relatedPhotoId'."
                }

                add(
                    TriviaQuestionEntity(
                        id = id,
                        question = item.requiredString("question", "trivia[$index]"),
                        optionsJson = JSONArray(options).toString(),
                        correctIndex = correctIndex,
                        relatedPhotoId = relatedPhotoId,
                        explanation = item.optString("explanation", "")
                    )
                )
            }
        }

        return ParsedSeed(photos, albums, albumPhotoLinks, triviaQuestions)
    }

    private fun JSONObject.requiredString(name: String, location: String): String {
        val value = optString(name, "").trim()
        require(value.isNotEmpty()) { "$location.$name is required and cannot be blank." }
        return value
    }

    private fun JSONObject.optionalString(name: String): String? {
        val value = opt(name)
        if (value == null || value === JSONObject.NULL) return null
        return value.toString().trim().takeIf { it.isNotEmpty() }
    }
}
