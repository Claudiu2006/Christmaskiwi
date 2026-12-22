# ChristmasKiwi: beginner build guide

This guide is written for the starter Android Studio project in this workspace (`com.christmaskiwi`). Follow it in three passes. Each pass leaves you with a useful app you can open and run before adding the next set of features.

## First understand the shape of the app

- **Compose** draws the screens. A composable receives state and draws UI; button taps call functions.
- **ViewModels** hold screen state and call repositories. They survive rotation and keep database work out of UI code.
- **Room** stores structured data (photos, albums, trivia). Store paths and captions in Room, never the image bytes.
- **The app’s private files directory** stores copied photos selected through the Photo Picker.
- **Assets** are bundled read-only inside the APK. The ~300 WebP images make the APK larger, so keep them compressed and test the final APK size.
- **A repository** is the boundary between the UI and storage. The UI observes `Flow`s from the repository and does not issue SQL itself.

All data stays on this device. Do not add a network client, cloud SDK, analytics, or `INTERNET` permission. A chooser may show cloud-backed items supplied by the system’s photo provider; if the phone is offline, the user can choose local items. Copying a selected item into `filesDir` makes that imported copy available offline thereafter.

## Project layout

Create these under `app/src/main/java/com/christmaskiwi/`:

```text
data/db/             Entities, DAOs, database, converters
data/repository/     Photo, album, and game repositories
data/seed/           Seed DTOs, JSON parser, one-time importer
data/storage/        Photo import, asset URI and bitmap helpers
ui/navigation/       Routes and bottom navigation
ui/components/       Photo tile, snowfall, feedback, shared controls
ui/home/             HomeScreen + HomeViewModel
ui/memories/         Grid, viewer, MemoriesViewModel
ui/albums/           Album list, editor, details
ui/games/            Trivia, match cards, game state
ui/theme/            Existing Color.kt, Theme.kt, Type.kt
widget/              Glance widget, receiver, rotation worker
```

In Android Studio, create a package by right-clicking `com.christmaskiwi` → **New → Package**. Create Kotlin files inside the matching package. The package declaration at the top of each file must match its folder.

# Pass 1 — Setup, Room, seed importer, Home

## 1. Set the SDK and dependencies

Your current starter is already configured for API 37. The requested target is API 36, so change both SDK values to 36. API 36 is Android 16. The exact stable library versions move over time; use the current stable versions shown on the linked AndroidX release pages when you start. Avoid alpha versions for a gift app.

Use Gradle’s version catalog (`gradle/libs.versions.toml`) to keep versions in one place. Your current project already has a Compose BOM entry (`2026.02.01`); keep that API-36-compatible BOM while targeting SDK 36. Newer Compose releases can require a newer compile SDK: Compose 1.12 requires API 37. For this project, follow the requested SDK 36 rather than combining it with a Compose release that requires 37. The example below uses your current BOM and stable library versions confirmed on 22 Dec 2026:

```kotlin
// app/build.gradle.kts
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.christmaskiwi"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.christmaskiwi"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.02.01"))
    implementation("androidx.activity:activity-compose:1.12.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("androidx.glance:glance-appwidget:1.2.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

Do not add Coil’s OkHttp/network artifact; Coil 3 needs its Compose artifact, and local-file/asset support is sufficient. Add KSP using the KSP release compatible with your Kotlin compiler and declare its plugin in `libs.versions.toml`. If you keep the project’s existing Kotlin Compose plugin, do not add the old `kotlin-android` plugin on top of a modern AGP setup. Sync Gradle after editing; fix the first reported dependency/plugin issue before adding code.

The project has no internet permission today. Keep it that way. Add no `<uses-permission android:name="android.permission.INTERNET"/>` entry. `minSdk 26` is compatible with the libraries named here.

Current references: [Android 16 SDK setup](https://developer.android.com/about/versions/16/setup-sdk), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [Room releases](https://developer.android.com/jetpack/androidx/releases/room), [Navigation releases](https://developer.android.com/jetpack/androidx/releases/navigation), [WorkManager releases](https://developer.android.com/jetpack/androidx/releases/work), [Glance releases](https://developer.android.com/jetpack/androidx/releases/glance), [Coil](https://github.com/coil-kt/coil).

## 2. Manifest and edge-to-edge

`MainActivity` already calls `enableEdgeToEdge()`. Keep the manifest without storage permissions. Widget declarations are added in Pass 3. A compact manifest for Pass 1 is:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
  <application
      android:theme="@style/Theme.ChristmasKiwi"
      android:label="@string/app_name"
      android:allowBackup="false">
    <activity
        android:name=".MainActivity"
        android:exported="true">
      <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
      </intent-filter>
    </activity>
  </application>
</manifest>
```

For a private photo gift, `allowBackup="false"` prevents the app from including its local memories in Android backup. If you want device backup instead, choose that deliberately and review `data_extraction_rules.xml` so you understand what gets copied. Apply insets with `Scaffold`’s `innerPadding`; edge-to-edge means content can draw behind system bars, not that important controls should sit under them.

## 3. Define Room tables

Use stable string IDs (UUIDs) for photos and albums. An asset source should be stored as `asset:photos/photo_001.webp`; a user photo as a relative name such as `user:UUID.webp`. Do not persist `file:///android_asset/...`: it is not a normal filesystem path and can be misinterpreted by image loaders. Resolve the two source forms in one image helper.

```kotlin
@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey val id: String,
    val sourceUri: String,             // asset:photos/... or user:<filename>
    val caption: String,
    val story: String,
    val dateTaken: Long?,              // epoch millis; null means unknown
    val isFavorite: Boolean = false,
    val isBundled: Boolean
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val coverPhotoId: String?,
    val createdAt: Long,
    val isStarter: Boolean = false
)

@Entity(
    tableName = "album_photos",
    primaryKeys = ["albumId", "photoId"],
    indices = [Index("photoId")],
    foreignKeys = [
        ForeignKey(entity = AlbumEntity::class, parentColumns = ["id"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PhotoEntity::class, parentColumns = ["id"], childColumns = ["photoId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class AlbumPhotoCrossRef(val albumId: String, val photoId: String)

@Entity(tableName = "trivia_questions")
data class TriviaQuestionEntity(
    @PrimaryKey val id: String,
    val question: String,
    val optionsJson: String,           // JSON string with exactly four strings
    val correctIndex: Int,
    val relatedPhotoId: String?,
    val explanation: String
)
```

The JSON list is straightforward for a first app: serialize/parse it with `org.json.JSONArray`, or add a Room `TypeConverter` for `List<String>`. Validate exactly four options and `correctIndex in 0..3` while importing, rather than hoping the UI handles bad seed data. Keep foreign keys enabled and delete an album with its cross references only. Never delete a photo file when deleting an album.

DAOs return `Flow` for data displayed by screens and `suspend` methods for changes. Example:

```kotlin
@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY dateTaken DESC, id")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE isFavorite = 1 ORDER BY dateTaken DESC")
    fun observeFavorites(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun get(id: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<PhotoEntity>)

    @Query("UPDATE photos SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)
}
```

Create `ChristmasDatabase` with all three entities, `version = 1`, and `exportSchema = true`. Add schema export configuration in Gradle once the Room plugin/KSP is configured. Add DAOs for albums, cross references, and trivia with analogous query methods. Useful album operations include observing albums with count/cover, observing a particular album’s photos, inserting/removing a cross-reference, and deleting an album. Mark a relation query `@Transaction` when loading a parent and its children together.

## 4. Seed JSON and import exactly once

Put `seed.json` at `app/src/main/assets/seed.json`; put placeholder images under `app/src/main/assets/photos/`. Example:

```json
{
  "photos": [
    {"id":"demo-001","file":"photos/placeholder_001.webp","caption":"Our first Christmas","story":"Replace this with the story behind the photo.","dateTaken":"2024-12-25","favorite":true},
    {"id":"demo-002","file":"photos/placeholder_002.webp","caption":"A little adventure","story":"A cozy day together.","dateTaken":"2025-03-08","favorite":false}
  ],
  "albums": [
    {"id":"starter-christmas","title":"Christmas together","description":"Our festive memories","coverPhotoId":"demo-001","photoIds":["demo-001","demo-002"]}
  ],
  "trivia": [
    {"id":"q-001","question":"Where did we take this photo?","options":["The coast","The park","A café","At home"],"correctIndex":1,"relatedPhotoId":"demo-002","explanation":"We had just finished our walk in the park."}
  ]
}
```

Generate a valid starter file with a tiny script or copy the example and make all referenced image files exist. A missing photo must not break startup: use a bundled placeholder when the file is absent. Do not overwrite edited captions, favorites, custom albums, or user photos on later launches. A boolean in Preferences DataStore named `seed_imported` is safer than checking whether the photos table is empty: a user can intentionally delete every photo, and the next launch must not unexpectedly reseed. Import photos, starter albums, cross references, and trivia inside one Room transaction, then set the DataStore flag only after that succeeds. Parse on `Dispatchers.IO`; do not block the main thread.

Pseudo-code for the importer:

```kotlin
suspend fun seedIfNeeded(context: Context) {
    context.seedDataStore.edit { prefs ->
        if (prefs[SEED_IMPORTED] == true) return@edit
        val seed = withContext(Dispatchers.IO) {
            context.assets.open("seed.json").bufferedReader().use { parseSeed(it.readText()) }
        }
        database.withTransaction {
            photoDao.insertAll(seed.photos.map { it.toEntity(sourceUri = "asset:${it.file}") })
            albumDao.insertAll(seed.albums.map { it.toEntity() })
            crossRefDao.insertAll(seed.albums.flatMap { a -> a.photoIds.map { AlbumPhotoCrossRef(a.id, it) } })
            triviaDao.insertAll(seed.trivia.map { it.toEntity() })
        }
        prefs[SEED_IMPORTED] = true
    }
}
```

For a gift you may replace `seed.json` during development. To test changed starter content after initial import, clear app data on the test phone/emulator or temporarily clear the `seed_imported` preference. Do not do that in the release build.

## 5. Show a festive Home screen

Set `START_DATE` to your actual date together. Use `LocalDate` and `ChronoUnit.DAYS` for the live day count. Years/months can use `Period.between(start, today)`; keep the total day number as the headline because “months” have different lengths.

```kotlin
private val START_DATE = LocalDate.of(2022, 6, 14) // change this

fun daysTogether(today: LocalDate = LocalDate.now()): Long =
    ChronoUnit.DAYS.between(START_DATE, today).coerceAtLeast(0)
```

Home should observe the photo repository, select a stable “memory of the day” (for example, sort by ID and choose using the current date’s day-of-year), and navigate with the selected photo ID. This makes the featured photo stay the same all day and work without a random network call. Add cards for trivia, memory match, and Add Photo. A small Canvas snowfall can draw a list of particles with positions derived from `rememberInfiniteTransition`; cap it around 30 particles and keep it decorative with `contentDescription = null`. Disable or reduce motion if you later add an accessibility setting.

Build the theme with Material 3 color schemes: evergreen primary, cranberry secondary, warm cream surface, muted gold tertiary; define a separate dark palette with readable contrast. Do not put cream text on gold or red on green without checking contrast. Use `AnimatedContent`/`AnimatedVisibility` for gentle UI changes. Don’t make the entire screen continuously animate; reserve the particle movement for the Home background.

MainActivity should call the seed initializer off the UI thread, then set content. Keep `ChristmasKiwiTheme { ChristmasKiwiApp() }` as the root. `ChristmasKiwiApp` should use a `Scaffold` with a `NavHost`, bottom bar, and `innerPadding`. Use four top-level routes (`home`, `memories`, `games`, `albums`) and detail routes (`viewer/{photoId}`, `album/{albumId}`, `trivia`, `match`). Make IDs route-safe or encode them.

**End of Pass 1:** app starts, shows the greeting and days counter, seed content appears in Room, and the bottom tabs navigate to placeholder screens. Keep this checkpoint in version control before Pass 2.

# Pass 2 — Memories, importing, albums, viewer

## 1. Photo source and Coil

Use a single helper to turn your source key into a Coil request. For local images, never request network access. The easiest robust pattern is a custom Coil 3 `Fetcher` for `asset:` sources and normal `File` requests for `user:` sources. The asset fetcher opens `context.assets.open(path)` and decodes the stream; the file branch resolves only beneath `context.filesDir/user_photos/`. Ensure you validate user file names so a path cannot escape that folder.

For grids, use `LazyVerticalGrid(GridCells.Adaptive(minSize = 112.dp))`, a stable `key = { it.id }`, a square aspect ratio, and a Coil request with a size around the displayed tile (not original resolution). Set a placeholder/error drawable. For 300 photos this is small; memory trouble usually comes from decoding all full-size images at once, so let LazyGrid compose visible cells and downsample thumbnails.

## 2. Multi-photo picker and safe copy

Register `ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)` in a composable using `rememberLauncherForActivityResult`. Launch with `PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)`. The returned URI list can be empty. No broad storage permission is needed. Android Photo Picker is available through the system picker/fallback and returns access only to selected items. Copy each selected stream promptly into the app’s private `filesDir/user_photos/` directory; then store the copied file key in Room. If you choose not to copy, persist URI permission when available, but this app’s copy approach makes the imported photo reliably local.

Do the potentially large work on `Dispatchers.IO`. For each URI: open through `contentResolver`, decode bounds first, choose a sample size to cap the longest edge (for example 2400 px), decode, then encode WebP at a reasonable quality (80–88) to a temporary file. Rename the temporary file only after a successful encode. Insert Room records after the copy succeeds; if database insertion fails, remove the new orphan file. Never delete the source photo from the gallery. Display a progress indicator and report any failed item without discarding successful imports.

Use the source URI’s returned list with `PickMultipleVisualMedia`; do not hard-code a maximum without a reason. The picker may return cloud-provider content, so handle stream-open failures gracefully and show a useful message when a selected item is unavailable offline.

## 3. Grid, favorites, selection, and viewer

Keep `isFavorite` in Room, and expose separate `observeAll()` / `observeFavorites()` flows. Use `collectAsStateWithLifecycle()`. A filter chip toggles the query. Multi-select is UI state (`Set<String>`); once the user selects photos, show an album chooser and insert cross-reference rows with `IGNORE` conflict behavior so adding an already-present photo is harmless.

The viewer route should take `photoId` plus an optional list context (all/favorites/album). Load the relevant ordered IDs and use `HorizontalPager`; a pager requires an index, so resolve the ID to index when opening. Show image with `ContentScale.Fit`, caption, formatted local date, expandable story, favorite button, and Add to Album action. Use a fade/scale transition on navigation first; shared-element transitions need stable keys and add complexity, so only add them once the basic viewer works. For dates, handle null as “Date unknown” instead of inventing one.

## 4. Albums

Create, rename, and delete albums through the repository. Offer a photo picker within the app’s own photo grid as the cover chooser; do not make a cover ID mandatory. For deletion, delete the album entity and rely on the foreign-key cascade for `album_photos`. Never cascade from an album to `photos`, and never delete image files when removing an album membership. When a cover photo is removed from an album, choose a remaining photo or set its cover to null. Consider preventing deletion of starter albums or allowing it with a “delete this album?” confirmation; deleting an album should not erase memories.

Suggested screen state is `StateFlow<UiState>` with loading, content, and error states. Have repositories expose `Flow`s for lists so edits appear immediately. Keep user-facing labels clear: “Remove from album” is different from “Delete photo.”

**End of Pass 2:** all local photos can be browsed and favorited, selected phone photos are copied into private storage, and custom albums manage membership without deleting underlying memories.

# Pass 3 — Trivia, matching game, and Glance widget

## 1. Trivia

Load question rows from Room and make the game state a ViewModel state (`questionIndex`, `selectedIndex`, `score`, `finished`). After one answer, disable all options so it cannot score twice. Show correct/incorrect feedback, then show the explanation and optional related photo. The photo clue may be clear or blurred; if blurred, keep answer text accessible and don’t make the image the only way to identify the question. On completion, use a short one-shot sparkle/confetti animation and display score with a “Play again” action. Keep questions and answers in seed JSON, not in code.

## 2. Story Flip Cards

Select 6 or 8 distinct photos (which means 6 or 8 pairs, 12 or 16 cards). Use a pure Kotlin game model: each card has a unique card ID, a photo ID, and `isFaceUp`/`isMatched`. Shuffle once when a new game begins. While two cards are face up, reject taps on other cards; after a short delay, mark a matching pair or turn both down. Cancel pending coroutines when starting a new game or leaving the screen. Match status is based on photo IDs, not card IDs. Use `graphicsLayer { rotationY = angle; cameraDistance = ... }` with `animateFloatAsState` and show the image on the back-facing side only after 90 degrees. Celebrate once when every pair matches and show a small caption/story snippet. If an album has fewer photos than the selected difficulty, show an explanation and let the user choose a smaller game.

## 3. Widget and rotation

Glance widgets are remote views and cannot directly observe Room. Keep the widget simple: a small `GlanceAppWidgetReceiver` launches an update coroutine, reads the database in a worker or repository, chooses one photo, downsamples it to a modest bitmap (for example, 600 px wide), saves that rendered widget copy to app-private storage, and updates widget state with the local path, caption, date, and photo ID. Glance then uses `ImageProvider(bitmap)` or a supported local provider. Do not pass a full-resolution 12 MP bitmap into widget state.

For bundled assets, open `context.assets` using the asset path. For imported images, resolve the safe `user:` key within `filesDir/user_photos`. Decode bounds first and sample down before creating the bitmap. If a widget image is missing, show a placeholder. Tapping the image should use a Glance action that launches `MainActivity` with a `photoId` extra/deep-link route, then the app opens that photo. The refresh icon triggers a one-time update worker.

Schedule periodic rotation with unique periodic work, e.g. every 6 hours (WorkManager periodic work has a 15-minute minimum and execution time is inexact; Android may delay it for battery optimization). Use `ExistingPeriodicWorkPolicy.KEEP` so app startup does not create duplicates. The worker must be local-only and must not add a network constraint. Also update on widget add and manual refresh. For a cozy photo frame, a longer interval is kinder to battery and less distracting.

Manifest receiver entry and widget metadata:

```xml
<receiver
    android:name=".widget.MemoryWidgetReceiver"
    android:exported="true">
  <intent-filter>
    <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
  </intent-filter>
  <meta-data
      android:name="android.appwidget.provider"
      android:resource="@xml/memory_widget_info" />
</receiver>
```

Create `res/xml/memory_widget_info.xml` with `minWidth`, `minHeight`, `resizeMode="horizontal|vertical"`, `widgetCategory="home_screen"`, and an initial layout/description. Add a Glance `SizeMode.Responsive` only if you actually supply useful compact and wide layouts. Android launchers can resize widgets differently, so test at more than one size. The worker should return `Result.retry()` for temporary local failures and `Result.success()` when there are no photos (the widget can display its empty state).

**End of Pass 3:** games work fully offline and the home-screen widget rotates among seeded and imported memories with a manual refresh action.

# Run, personalize, and build the APK

1. Install Android Studio and the Android 16 / API 36 SDK from SDK Manager. Open this project and wait for Gradle sync. Use the Gradle JDK recommended by Android Studio (Java 17 is a safe baseline for current Android builds).
2. Set `START_DATE`, captions, stories, trivia answers, and album names. Put compressed WebP files in `app/src/main/assets/photos/`, update `seed.json` so each `file` exactly matches its path, and keep IDs unique. Add only photos referenced by the seed. A starter placeholder should stay in the assets so an empty/incorrect seed still displays something.
3. Run on an emulator or phone. To test first-launch import again, uninstall the app or clear its app data; this also deletes imported user photos. Do not clear app data on the phone after giving the gift.
4. In Android Studio choose **Build → Generate Signed Bundle / APK → APK → Create new…**. Make a release keystore, write down its password and alias, and keep a secure backup in at least two places. Do not commit the keystore or passwords to source control. For every future update, sign with the same keystore and keep the same `applicationId`; increment `versionCode`. Losing the key prevents in-place updates of the installed app.
5. The release APK is normally under `app/build/outputs/apk/release/`. Copy it to the phone and install it. Since this is an APK gift installed directly, no Play Store account is required. Android may ask to allow installation from the file manager used to open it.

Build the release after replacing demo memories and review the APK size. Three hundred compressed WebPs can add a lot to the single APK; resize originals to a sensible display size and use WebP quality that looks good on the target phone. Keep a second copy of the source photos and seed file outside the project.

## Beginner troubleshooting

- **“Unresolved reference” after a dependency edit:** sync Gradle first; check the artifact name and import. Coil 3 uses `coil3.*` packages, not Coil 2’s `coil.*` imports.
- **Room says no implementation exists:** check that KSP is applied and `room-compiler` is declared with `ksp(...)`; then sync/rebuild.
- **Image not found:** verify the asset path is relative to `assets/`, e.g. `photos/photo_001.webp`, and that filename case matches exactly.
- **App crashes during seed:** validate JSON, unique IDs, all `photoIds` and cover IDs, four options per trivia question, and correct index 0–3. Keep the import transaction atomic.
- **Widget says no photo:** check the widget receiver and XML metadata, request widget update after seed completes, and verify that the downsampled bitmap file exists.
- **Release won’t update an older install:** confirm the same keystore, same application ID, and a higher `versionCode`.

## Current references

- [Android Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker) — selected-media access without broad storage permission.
- [Room](https://developer.android.com/training/data-storage/room) and [Room release notes](https://developer.android.com/jetpack/androidx/releases/room).
- [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started) and [Glance App Widgets](https://developer.android.com/develop/ui/compose/glance).
- [Compose navigation](https://developer.android.com/develop/ui/compose/navigation) and [edge-to-edge](https://developer.android.com/develop/ui/views/layout/edge-to-edge).
- [Android app signing](https://developer.android.com/studio/publish/app-signing).
