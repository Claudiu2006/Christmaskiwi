# ChristmasKiwi — a step-by-step Android guide for a first app

This walkthrough is for someone opening Android Studio for the first time. It starts with the starter project already in this workspace and builds toward the ChristmasKiwi gift in three passes. It explains what each folder/file is for, what to change, what to click, and what should work before you continue.

**How to use this guide:** complete each step in order and create every file at the path shown. Kotlin examples are meant to be copied into the named files, then adjusted only where a step explicitly tells you to personalize a value. If your Android Studio shows an error, stop at that step and resolve it before moving on. The feature sections specify exact UI states and actions; they are the checklist for completing each screen.

## Table of contents

1. What you need and the words you will see
2. Before you start: inspect and open the project
3. Pass 1 — configure, create Room, import seed data, build Home
4. Pass 2 — photo grid, photo import, albums, viewer
5. Pass 3 — games and widget
6. Final personalization and signed APK
7. Common problems and how to diagnose them

---

## 1. What you need and the words you will see

### Install these tools

1. Install the current stable Android Studio from [developer.android.com/studio](https://developer.android.com/studio).
2. Start Android Studio. If it asks to import settings, choose the default unless you have an older Android Studio setup you want to keep.
3. Let the setup wizard install the Android SDK and emulator tools.
4. Use **Tools → SDK Manager → SDK Platforms** and make sure Android 17 / API 37.2 is installed. Under **SDK Tools**, make sure Android SDK Build-Tools and Android Emulator are installed. If API 37.2 is not listed, update Android Studio/SDK Manager and check for SDK updates.
5. Use **File → Open…** and choose `C:\Projects` (the folder containing `settings.gradle.kts`). Do not open the `app` folder by itself.
6. Wait for the Gradle sync progress at the bottom of Android Studio to finish. If Android Studio offers to update Gradle or Android Gradle Plugin, do not accept every update automatically; make one version change at a time.

Android 17 is API 37. Here, `targetSdk` stays at 37. `compileSdk` is set to API 37.2 because the selected Compose 1.13 and Coil 3.7 AARs declare a minimum compile API of 37.1. A minor compile SDK level only controls which APIs are available to the compiler; it does not change the app's target behavior. API 37.2 requires a recent Android Gradle Plugin; Android's compatibility table lists AGP 9.4.0 as the minimum. [Android build configuration](https://developer.android.com/build) · [AGP/API compatibility](https://developer.android.com/build/releases/about-agp).

### Plain-language glossary

| Word | Meaning in this project |
|---|---|
| APK | An Android install file. You can copy it to a phone and install it. |
| SDK | Android’s APIs and build tools. `compileSdk` chooses which APIs the code can compile against. |
| target SDK | Tells Android which platform behaviors the app is prepared for. The app here targets API 37. |
| min SDK | Oldest Android version allowed to install the app. API 26 means Android 8.0 and newer. |
| Gradle | The build tool. It downloads libraries and turns Kotlin/XML into an APK. |
| Dependency/library | Reusable code added to the app, such as Room or Compose. |
| Kotlin file | A `.kt` source file containing Kotlin code. |
| Package | A code namespace, usually matching its folder. Example: `com.christmaskiwi.ui.home`. |
| Composable | A Kotlin function that describes part of the screen with Jetpack Compose. |
| State | The current values a screen displays: photos, selected tab, score, and so on. |
| ViewModel | A screen’s state holder. It survives rotation and calls repositories. |
| Repository | A class that gives the UI a simple way to read/write app data. |
| Room | Android’s SQLite database library. It stores captions, favorite flags, album membership, and trivia. |
| Flow | A stream of values that updates when the database changes. Compose observes it to refresh the screen. |
| URI | A string describing where content comes from, such as a Photo Picker result. |
| Asset | A read-only file packed inside the APK, such as `assets/photos/photo_001.webp`. |
| `filesDir` | Private app storage on the phone. Other apps cannot browse it as a normal gallery folder. |
| Worker | A job Android may run later, such as rotating a widget photo. The exact run time is not guaranteed. |
| Manifest | `AndroidManifest.xml`; it declares the app, launch activity, permissions, and widget receiver. |
| Keystore | A private signing key. Keep it safe; future APK updates must use the same key. |

### Offline promise

The app should not have a backend, account, cloud sync, analytics, or `INTERNET` permission. A system Photo Picker can display items from a cloud photo provider if the phone has one, but ChristmasKiwi only receives a user-selected URI and copies the selected image into its own storage. After the copy, the app’s copy works offline. Do not add a network image library or network dependency.

---

## 2. Before you start: inspect and open the project

The project is at `C:\Projects`. Android Studio’s left **Project** panel shows the files. Use the dropdown at the top of that panel and choose **Android** for a beginner-friendly grouping or **Project** to see actual folders.

The starter already has:

- `app/build.gradle.kts` — app build settings and dependencies.
- `gradle/libs.versions.toml` — dependency/plugin versions.
- `app/src/main/AndroidManifest.xml` — app declarations.
- `app/src/main/java/com/christmaskiwi/MainActivity.kt` — first screen entry point.
- `app/src/main/java/com/christmaskiwi/ui/theme/` — starter colors/theme/type.
- `app/src/main/res/` — Android resources such as app name and launcher icon.

`MainActivity` is the Android screen container. It calls `setContent { ... }`; the Compose functions inside that block draw the visible app.

### Make a restore point

Before edits, use Android Studio’s **Git** menu or your preferred source control to create a commit named something like `starter project`. If Git is unfamiliar, at least make a copy of the `C:\Projects` folder somewhere safe. Do not copy `.gradle`, `build`, or `.idea` as part of a manual backup if you want to save space; those can be recreated.

### Keep the first goal small

Build in order. After every numbered step, run Gradle sync or the app as instructed. If you paste all the code from all passes at once, an error in one file makes errors in later files much harder to understand.

---

# Pass 1 — project setup, Room database, seed importer, Home

Pass 1 creates the foundation. By its end, the app should open, show a festive home screen, and have demo photos/albums/questions stored in Room.

## 1. Create the package folders

In Android Studio’s Project panel, open `app → src → main → java → com.christmaskiwi`. Right-click `com.christmaskiwi`, choose **New → Package**, and create these package names one at a time:

```text
com.christmaskiwi.data.db
com.christmaskiwi.data.repository
com.christmaskiwi.data.seed
com.christmaskiwi.data.storage
com.christmaskiwi.ui.navigation
com.christmaskiwi.ui.components
com.christmaskiwi.ui.home
com.christmaskiwi.ui.memories
com.christmaskiwi.ui.albums
com.christmaskiwi.ui.games
com.christmaskiwi.widget
```

For example, a file in `ui/home` begins with `package com.christmaskiwi.ui.home`. Android Studio may show nested packages as one combined row; that is normal.

## 2. Update the version catalog and app Gradle file

The version catalog is a list of dependency names and versions. The app build file asks for those named dependencies. Keep a version catalog rather than putting random versions throughout source files.

Open `gradle/libs.versions.toml`. Add version entries and library/plugin aliases. The example uses stable libraries available on 22 Dec 2026. For the Compose BOM, `2026.09.00` is a stable API 37 compatible choice. If Android Studio/Gradle cannot resolve a listed version, check the linked release page and use its latest stable version. Do not substitute an alpha just to make sync proceed.

Add or update the relevant catalog entries (keep existing test entries):

```toml
[versions]
agp = "9.4.1"
kotlin = "2.5.0"
composeBom = "2026.09.00"
activityCompose = "1.12.3"
lifecycle = "2.10.0"
navigation = "2.10.2"
room = "2.8.5"
datastore = "1.3.0"
coil = "3.7.0"
work = "2.12.0"
glance = "1.2.0"
ksp = "2.3.15"

[libraries]
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigation" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
coil-compose = { group = "io.coil-kt.coil3", name = "coil-compose", version.ref = "coil" }
androidx-work-runtime = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "work" }
androidx-glance-appwidget = { group = "androidx.glance", name = "glance-appwidget", version.ref = "glance" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

**Important:** TOML does not allow duplicate `[versions]`, `[libraries]`, or `[plugins]` sections. Your file already has these sections. Add the rows inside the existing matching sections and replace rows with the same alias. Do not paste a second section with the same heading.

Open `app/build.gradle.kts`. Keep the existing application plugin and Compose plugin, and add KSP. Replace/update the module content so it includes:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.christmaskiwi"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.christmaskiwi"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.coil.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.glance.appwidget)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
```

KSP is the Kotlin code generator Room uses. `ksp(libs.androidx.room.compiler)` means “run Room’s compiler while building”; without it, Room annotations exist but generated database implementation does not.

Current docs to check if versions move: [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [Room](https://developer.android.com/jetpack/androidx/releases/room), [Navigation](https://developer.android.com/jetpack/androidx/releases/navigation), [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore), [WorkManager](https://developer.android.com/jetpack/androidx/releases/work), [Glance](https://developer.android.com/jetpack/androidx/releases/glance), [Coil](https://github.com/coil-kt/coil).

Now click **File → Sync Project with Gradle Files**. Wait for “BUILD SUCCESSFUL” or for the red error message. Fix a catalog alias typo before continuing. A common error is `Unresolved reference: ksp`: the KSP plugin alias was not added to TOML or was not applied in `app/build.gradle.kts`.

## 3. Keep the manifest offline

Open `app/src/main/AndroidManifest.xml`. Keep the launcher activity. Do not add internet or broad storage permissions. Use this general shape (preserve your theme/icon attributes if present):

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="false"
        android:label="@string/app_name"
        android:theme="@style/Theme.ChristmasKiwi">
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

There should be no `<uses-permission android:name="android.permission.INTERNET"/>`, `READ_MEDIA_IMAGES`, or `READ_EXTERNAL_STORAGE`. Photo Picker provides selected content without broad storage permission. `allowBackup="false"` is a privacy choice: it prevents Android backup from copying this gift’s private memory data. If you prefer device backups, keep backup on and deliberately review the `backup_rules.xml` and `data_extraction_rules.xml` files.

## 4. Set the ChristmasKiwi colors

Open `ui/theme/Color.kt` and replace the starter purple values with named colors:

```kotlin
val Evergreen = Color(0xFF174B3A)
val EvergreenLight = Color(0xFFB7D3C3)
val Cream = Color(0xFFFFF7E8)
val Cranberry = Color(0xFF9F3344)
val Gold = Color(0xFFD8A94A)
val Kiwi = Color(0xFF8DAA45)
val Ink = Color(0xFF25241F)
val DarkForest = Color(0xFF102C25)
val DarkSurface = Color(0xFF1E2924)
```

Open `ui/theme/Theme.kt`. Set Material 3 `lightColorScheme` and `darkColorScheme` with these roles: primary evergreen, secondary cranberry, tertiary gold/kiwi, background/surface cream in light theme, deep forest/surface in dark theme, and readable `onPrimary`, `onSurface`, and `onBackground` colors. You can turn dynamic color off so the app keeps its Christmas palette on Android 12+:

```kotlin
ChristmasKiwiTheme(dynamicColor = false) { /* app */ }
```

Use colors from `MaterialTheme.colorScheme` in screens; avoid hard-coding colors repeatedly. A theme is a central palette, so changing one color later updates the whole app. Check small text contrast; gold is usually better as an accent than as a text color on cream.

## 5. Create the local database model

Room stores structured values, not image files. Use a short string ID (UUIDs are suitable) as each row’s primary key. Store asset keys like `asset:photos/photo_001.webp` and imported keys like `user:ca9...webp`. Avoid saving `file:///android_asset/...`: assets are inside the APK and are not ordinary filesystem files.

Create `data/db/PhotoEntity.kt`:

```kotlin
@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey val id: String,
    val sourceUri: String,
    val caption: String,
    val story: String,
    val dateTaken: Long?,
    val isFavorite: Boolean = false,
    val isBundled: Boolean
)
```

`dateTaken` is epoch milliseconds (a number of milliseconds since 1 Jan 1970). Nullable `Long?` means the date can be unknown. `isBundled` distinguishes APK assets from user-imported files.

Create `AlbumEntity.kt`:

```kotlin
@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val coverPhotoId: String?,
    val createdAt: Long,
    val isStarter: Boolean = false
)
```

Create `AlbumPhotoCrossRef.kt`:

```kotlin
@Entity(
    tableName = "album_photos",
    primaryKeys = ["albumId", "photoId"],
    indices = [Index("photoId")],
    foreignKeys = [
        ForeignKey(AlbumEntity::class, ["id"], ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(PhotoEntity::class, ["id"], ["photoId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class AlbumPhotoCrossRef(val albumId: String, val photoId: String)
```

The pair of IDs is the primary key, so the same photo cannot accidentally be added to one album twice. The album foreign key cascades removal only to join rows; it does not point from album to photo. That is how deleting an album leaves the photo intact.

Create `TriviaQuestionEntity.kt`:

```kotlin
@Entity(tableName = "trivia_questions")
data class TriviaQuestionEntity(
    @PrimaryKey val id: String,
    val question: String,
    val optionsJson: String,
    val correctIndex: Int,
    val relatedPhotoId: String?,
    val explanation: String
)
```

For a simple beginner version, put the four answer strings in `optionsJson` as a JSON array, for example `["A café","The beach","At home","The park"]`. Parse it into a Kotlin list in one helper function. Always validate that there are four strings and `correctIndex` is 0, 1, 2, or 3 before inserting. A more strongly typed version uses a Room `TypeConverter` for `List<String>`; JSON text is less setup for this app.

Every entity file needs imports. Android Studio can add them: put the cursor on a red class name and press **Alt+Enter** (Windows). Typical imports are `androidx.room.Entity`, `PrimaryKey`, `Index`, `ForeignKey`, `Insert`, `Dao`, `Query`, `OnConflictStrategy`, and `androidx.room.RoomDatabase`.

## 6. Write DAOs and the database

A DAO (database access object) defines queries. It keeps SQL out of the screen code. Use `Flow` when a screen should refresh after a change, and `suspend` for a one-time read/write.

Create `PhotoDao.kt`:

```kotlin
@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY dateTaken DESC, id")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE isFavorite = 1 ORDER BY dateTaken DESC")
    fun observeFavorites(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun getById(id: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<PhotoEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: PhotoEntity)

    @Query("UPDATE photos SET isFavorite = :value WHERE id = :id")
    suspend fun setFavorite(id: String, value: Boolean)

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int
}
```

Create matching DAOs with these operations:

- `AlbumDao`: observe all albums, get album by ID, insert/update/delete album.
- `AlbumPhotoDao`: add a `AlbumPhotoCrossRef` with `IGNORE`, remove one membership, observe photos by album, and clear memberships for one album if needed.
- `TriviaDao`: observe all questions, insert seed questions, and get a random question (or load all then shuffle in Kotlin).

For the album photo list, use a query joining `photos` and `album_photos`:

```kotlin
@Query("""
    SELECT photos.* FROM photos
    INNER JOIN album_photos ON photos.id = album_photos.photoId
    WHERE album_photos.albumId = :albumId
    ORDER BY photos.dateTaken DESC, photos.id
""")
fun observePhotos(albumId: String): Flow<List<PhotoEntity>>
```

Create `ChristmasDatabase.kt` with `@Database(entities = [PhotoEntity::class, AlbumEntity::class, AlbumPhotoCrossRef::class, TriviaQuestionEntity::class], version = 1, exportSchema = true)`. Extend `RoomDatabase`, then expose `abstract fun photoDao()`, `albumDao()`, `albumPhotoDao()`, and `triviaDao()`. Build one database instance for the entire app using a singleton provider:

```kotlin
object DatabaseProvider {
    @Volatile private var instance: ChristmasDatabase? = null

    fun get(context: Context): ChristmasDatabase = instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
            context.applicationContext,
            ChristmasDatabase::class.java,
            "christmaskiwi.db"
        ).build().also { instance = it }
    }
}
```

Never use `allowMainThreadQueries()`. The UI must not pause while a database read happens.

## 7. Make demo assets and `seed.json`

In Android Studio, right-click `app/src/main`, choose **New → Directory**, and create `assets`. Inside it create `photos`. The resulting paths are:

```text
app/src/main/assets/seed.json
app/src/main/assets/photos/placeholder_001.webp
app/src/main/assets/photos/placeholder_002.webp
```

The files must really exist. For placeholders, make two simple WebP images with any image editor (a green background, snowflake, or initials is enough). Copy them into `photos`. Use only lowercase filenames to avoid mistakes. Android includes assets in the APK without further registration.

Create `seed.json`:

```json
{
  "photos": [
    {"id":"demo-001","file":"photos/placeholder_001.webp","caption":"Our first Christmas","story":"Replace this demo story with what happened that day.","dateTaken":"2024-12-25","favorite":true},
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

This is JSON: property names and text use double quotes; commas separate values; do not put a comma after the last item in an object/array. `photoIds` should reference IDs that exist in `photos`. A question should always have exactly four options and a valid zero-based `correctIndex`.

## 8. Import seed content one time

The importer needs to read JSON, convert date strings, create Room entities, and insert everything. Use Preferences DataStore for the `seed_imported` flag. Do not decide “already seeded” only by asking if Room has a photo: she could remove all photos later, and the next app start should not surprise her by restoring them.

The recommended sequence is:

1. Read the DataStore flag.
2. If true, stop.
3. Read `seed.json` from assets on `Dispatchers.IO`.
4. Parse and validate every item.
5. Open one Room transaction and insert photos, starter albums, album links, and trivia.
6. Only after Room succeeds, set the DataStore flag true.

Use `database.withTransaction { ... }` so a crash halfway through cannot leave half the seed in the database. If the seed insert fails, leave the flag false so the next start can try again.

The implementation for this project is in `app/src/main/java/com/christmaskiwi/data/seed/SeedImporter.kt`. It exposes `SeedImporter.seedIfNeeded(context, database)`. `MainActivity` calls this from a Compose `LaunchedEffect` before showing the app content. The importer:

1. Uses Preferences DataStore key `seed_imported` and a `Mutex` to avoid duplicate concurrent imports.
2. Reads and parses `seed.json` on `Dispatchers.IO`.
3. Checks asset paths, unique IDs, album/photo references, date format, four answer choices, and trivia answer indexes before writing.
4. Converts each bundled photo path into an `asset:` source key and each blank date string into a Room `null` date.
5. Inserts photos, albums, membership links, and trivia in one `database.withTransaction { ... }` block.
6. Sets `seed_imported = true` only after that transaction succeeds. If parsing or insertion fails, MainActivity shows the error and a Retry button; the next attempt can retry because the flag was not set.

Do not move the flag write above the Room transaction. The database and DataStore are separate stores, so marking complete first could leave an empty/partial database permanently marked as seeded.

Conversion rules:

- `file` becomes `sourceUri = "asset:" + file` and `isBundled = true`.
- Convert `dateTaken` from ISO text `YYYY-MM-DD` to local date then epoch milliseconds; if blank, store `null`.
- `favorite` becomes `isFavorite`.
- Albums become `isStarter = true`, `createdAt = System.currentTimeMillis()` on first import.
- Trivia `options` become a JSON array string stored in `optionsJson`.
- If any reference is invalid, log a helpful development error and skip/reject that malformed item; do not crash the user’s first screen.

For import tests while developing, clear the app’s data from Android settings or uninstall/reinstall. That deletes user-imported photos too. Never tell the recipient to do this after she has added real photos.

## 9. Add repositories and ViewModels

The screen calls a ViewModel; the ViewModel calls a repository; the repository uses DAOs. This flow stops a composable from knowing SQL or file details:

```text
Compose button/screen → ViewModel → Repository → Room DAO / private files
```

The repository implementations are in `app/src/main/java/com/christmaskiwi/data/repository/Repositories.kt`:

- `PhotoRepository` exposes all/favorite photo flows, gets a photo by ID, toggles favorites, inserts a photo, and deletes a photo.
- `AlbumRepository` creates/renames/deletes albums, observes album contents/counts, adds/removes photos, and chooses a replacement cover when the current cover is removed.
- `TriviaRepository` exposes and reads questions.

Pass the DAOs into repository constructors; keep database access in repositories. Photo file copying is added in Pass 2’s photo storage helper and should call `PhotoRepository.insert()` only after the copied file is safely written.

Screen ViewModels are in `app/src/main/java/com/christmaskiwi/ui/ViewModels.kt`:

- `HomeViewModel` exposes photos and a deterministic memory-of-the-day choice.
- `MemoriesViewModel` exposes the All/Favorites flow, favorite changes, selected IDs, and batch-add-to-album action.
- `AlbumsViewModel` exposes the album list/current album contents and create/rename/delete/add/remove actions.
- `TriviaViewModel` owns question order, answer lock, score, next-question, and replay state.
- `MemoryMatchViewModel` owns shuffled cards, pair checking, mismatch delay, moves, and completion state.
- `ChristmasKiwiViewModelFactory` creates the shared repositories and the requested ViewModel from the one Room database instance.

A ViewModel exposes screen state with `StateFlow`. In Compose, collect it with `collectAsStateWithLifecycle()`, which stops collecting while the screen is not active. Use `viewModelScope.launch { ... }` for operations. Avoid database work directly in a `@Composable` body: Compose can redraw the function many times.

## 10. Build the first Home screen and navigation shell

The working implementation is now split across `ui/navigation/ChristmasKiwiApp.kt`, `ui/home/HomeScreen.kt`, and `ui/components/MemoryPhoto.kt`. `MainActivity.kt` keeps `enableEdgeToEdge()`, imports the seed, then shows `ChristmasKiwiApp()`.

The app root should contain:

1. A `Scaffold` with the bottom navigation bar.
2. A `NavHost` filling the remaining area.
3. Four top destinations: Home, Memories, Games, Albums.
4. Detail destinations: `viewer/{photoId}`, `album/{albumId}`, `trivia`, and `match`.
5. Navigation callbacks passed into screens (e.g. `onOpenPhoto(id)`), so screens don’t need to know how routes are built.

The navigation shell provides Home, Memories, Games, and Albums bottom tabs. Memories and Albums currently show friendly placeholders; the Games tab links to Trivia and Story Flip Cards placeholders. These are intentional staging screens for the later passes.

The Home screen should be a `LazyColumn` or `Column` with vertical scrolling and these blocks in order:

1. Header: “Merry Christmas” and “ChristmasKiwi”.
2. Days together card.
3. Featured photo card.
4. Three actions: Trivia, Flip Cards, Add photo.

The counter in `HomeScreen.kt` uses the date you provided, `LocalDate.of(2026, 7, 9)`. It calculates total days with `ChronoUnit.DAYS.between(startDate, LocalDate.now())` and the year/month/day breakdown with `Period.between`. If that date needs correcting, update the `START_DATE` constant near the top of `HomeScreen.kt`.

For “Random Memory of the Day”, choose a photo deterministically from the current date (e.g., use day-of-year modulo photo count) rather than rolling a new random photo every recomposition. Recomposition happens frequently, so a plain `random()` in the UI can cause flicker.

Snowfall is implemented with a Compose `Canvas` in `HomeScreen.kt`: 22 low-alpha particles drift down behind the content. The featured photo loads locally with Coil through `MemoryPhoto.kt`; no internet fetcher is added.

**Pass 1 checkpoint:** click Run ▶. The emulator/device should open ChristmasKiwi, show a home screen and four tabs, and you should see demo data after the seed completes. If there are no demo photo images yet, the home card should show a placeholder shape and text instead of crashing.

---

# Pass 2 — Memories, Photo Picker import, Albums, viewer

Pass 2 makes the photo data useful. Keep image bytes out of Room; Room stores source keys and text while files stay in assets or app-private storage.

## 1. Implement image loading for assets and local files

Coil is an image-loading library that works with Compose. The UI passes it a model; Coil loads and downsamples the image asynchronously. Coil 3 uses imports under `coil3.*`.

Use one source convention everywhere:

```text
asset:photos/photo_001.webp
user:uuid.webp
```

Create a centralized composable/helper `PhotoImage(sourceUri, modifier, contentScale)`. It should:

- If the key starts with `user:`, resolve the rest under `context.filesDir/user_photos/` and load that file.
- If it starts with `asset:`, open `context.assets.open(path)` and decode the image. Either register a small Coil 3 custom fetcher for `asset:` or use a `produceState`/background decode helper that returns a decoded `ImageBitmap`.
- For an unknown/broken source, show a bundled placeholder.
- Never create a URL request. Do not add Coil’s OkHttp/network artifact.
- Set a requested size suitable for the displayed box; a 120 dp grid tile should not decode a 4000 px image at full size.

Do not pass `file:///android_asset/...` to Coil and assume it is a disk file. APK assets are accessed through `AssetManager`.

## 2. Show the grid and favorite filter

Create `MemoriesScreen` with:

- `Scaffold` or top app bar titled “Memories”.
- A filter control labeled All / Favorites.
- An Add Photos button.
- A selection toggle (e.g. “Select”).
- An adaptive grid using `LazyVerticalGrid(GridCells.Adaptive(minSize = 112.dp))`.

For each tile: use a stable Compose key `photo.id`, square aspect ratio, rounded corners, downsampled image, favorite heart marker, and caption below or overlaid. Tapping the image calls `onOpenPhoto(photo.id)`. Long-press or selection mode toggles the ID in a `Set<String>` in UI state. When selected, display a clear checkmark overlay.

The ViewModel chooses one observable Room query based on the filter. With `Flow`, favorite changes automatically update the grid. For 300 images, a lazy grid only composes visible items; do not use `Column { photos.forEach { ... } }`, which eagerly creates every tile.

## 3. Import from Android Photo Picker

Use Android’s Photo Picker so the app does not ask to read the entire gallery. In Compose:

```kotlin
val picker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
) { selectedUris ->
    if (selectedUris.isNotEmpty()) viewModel.importPhotos(selectedUris)
}

Button(onClick = {
    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
}) { Text("Add photos") }
```

Add imports for `rememberLauncherForActivityResult`, `ActivityResultContracts`, and `PickVisualMediaRequest`. The picker can return no items when cancelled. If she selected 80 photos but the picker limit is 50, she can repeat the import. You can raise the limit where supported, but keep a reasonable batch size so conversion does not consume excessive memory.

For each returned content URI, the repository/storage helper should:

1. Generate a unique filename, for example `UUID.webp`.
2. Create `filesDir/user_photos/` if it does not exist.
3. Open an input stream with `contentResolver.openInputStream(uri)`. This works without asking for broad storage access.
4. Decode image bounds first. Calculate a sample size to keep the longest side around 2400 pixels, rather than loading an enormous image unbounded.
5. Decode, correct orientation if needed (ExifInterface is useful), then compress to WebP around quality 85.
6. Write to a temporary file first. If compression succeeds, rename it to its final filename.
7. Insert a `PhotoEntity` whose `sourceUri` is `user:<filename>`, `isBundled = false`, caption defaults to “A new memory”, `story = ""`, and date can be read from EXIF or left `null`.
8. If Room insert fails, delete the just-created file so it does not become an orphan.
9. Keep going if one image fails; report “3 added, 1 couldn’t be read” instead of losing all successes.

Do file copy/decode/compression inside `withContext(Dispatchers.IO)`. Show a progress indicator and disable repeated Add taps while the current batch is processing. Never delete or modify the original gallery item.

Photo Picker details and fallback behavior are documented at [Android Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker).

## 4. Implement selection and “Add to Album”

When selection mode is active:

1. Tapping a tile toggles `photo.id` in the selected-ID set.
2. Show a bottom action bar: “N selected” and “Add to album”.
3. Tapping Add to album opens a dialog or bottom sheet listing albums.
4. Selecting an album calls `albumPhotoDao.insert(AlbumPhotoCrossRef(albumId, photoId))` for each selected ID.
5. `OnConflictStrategy.IGNORE` means an existing membership stays single.
6. Clear selection and show a small confirmation message.

Never copy image bytes when adding to an album. The cross-reference is just two IDs.

## 5. Build the full-screen viewer

`PhotoViewerScreen` receives the current ordered list of photo IDs and initial photo ID. Resolve the initial ID to its index, then display a `HorizontalPager` (Compose Foundation). Each page reads a photo from the repository. The screen should include:

- Back button and photo position like “3 of 22”.
- Main image using `ContentScale.Fit` so the photo is not cropped.
- Caption, formatted date, and favorite heart.
- An Expand story button that reveals the full story.
- An Add to Album action.
- Optional fade/scale entrance animation.

For date formatting, convert epoch milliseconds with the device’s local timezone and locale. If `dateTaken == null`, show “Date unknown”. A shared-element animation is optional; first make pager and navigation work. Animated navigation should not block Back or cause an inaccessible image-only experience.

To keep pager context, navigate with a route like `viewer/{photoId}?source=all`, `source=favorites`, or `source=album&albumId=...`. Simpler alternative: pass only `photoId` and have the viewer query a complete list; the visible next/previous ordering then stays consistent with “All photos”.

## 6. Album screens and CRUD

Album list should show starter and custom albums, title, description, photo count, and cover. If there is no cover, use the generic placeholder. Provide Create Album. Each album opens an album detail screen with a photo grid and actions to add/remove photos.

Creating an album:

1. Open a dialog with title and optional description fields.
2. Validate that title is not blank.
3. Create UUID and set `createdAt = System.currentTimeMillis()`.
4. Save through repository and close dialog.

Renaming updates title/description. Deleting asks for confirmation because it is destructive to the album organization. Delete the `AlbumEntity`; foreign key cascade removes its `album_photos` rows. Do not delete `PhotoEntity` records or disk files. For a photo removed from an album, remove only that cross-reference. If that photo was the cover, use another photo or set `coverPhotoId = null`.

Starter albums from seed data can be protected from deletion or deletable with the same confirmation. Either choice is okay; document your choice in the UI.

**Pass 2 checkpoint:** import at least two phone photos, force close/reopen the app (the copies should still load), favorite a photo, add it to an album, delete that album, and confirm the photo still exists under Memories.

---

# Pass 3 — trivia, memory match, Glance widget

## 1. Trivia game

Create `TriviaViewModel` with a state object containing question list, current index, chosen answer, score, and finished flag. Keep the current question in Room; game progress can remain in ViewModel memory for a single session.

Screen sequence:

1. Start screen: “When did we…?” and Play.
2. Question screen: question number, optional photo clue, question text, four large answer buttons.
3. On tap, save the selected index. Immediately show correct/incorrect styling and disable all four choices so the score cannot be counted twice.
4. Reveal the explanation and related memory story/photo after answering.
5. Next button moves forward.
6. End screen shows score, short sparkle/confetti, and Play again.

Pick the photo clue with the question’s `relatedPhotoId`. If the ID no longer exists, hide the clue. If using a blurred clue, use a blur effect only as decoration; the answer buttons and explanation must still make sense with accessibility services. Confetti should run once on game completion, not every recomposition. Use a short animation and avoid adding a large animation dependency.

## 2. Flip memory matching game

At game start, choose either 6 or 8 distinct photos (6 pairs = 12 cards, 8 pairs = 16 cards). For album-specific play, use the selected album’s photos. If there are too few, tell the player and offer the smaller size or a different album.

Represent each card in Kotlin as `cardId`, `photoId`, `isFaceUp`, and `isMatched`. Each photo appears on two cards with different `cardId`. Shuffle the cards once at new-game creation.

Tap behavior:

1. Ignore taps on a matched card or an already face-up card.
2. Turn one card face up.
3. When exactly two unmatched cards are face up, disable taps on other cards.
4. If `photoId` is the same, mark both matched and show the caption/story snippet.
5. If different, wait briefly (about 700–1000 ms), then turn both face down.
6. When every card is matched, show a one-time sparkle/confetti message and a Play again button.

Use `animateFloatAsState` for rotation, `graphicsLayer { rotationY = ... }`, and a `cameraDistance` that prevents a flat-looking flip. The back/front content changes at about 90 degrees so text/images do not show mirrored. Cancel the delay coroutine if a new game starts or the screen leaves. Keep the game board state in the ViewModel so recomposition doesn’t reshuffle cards.

## 3. Create a Jetpack Glance widget

A widget is hosted by the launcher outside your app. It cannot directly collect the Room `Flow`, so write a separate update routine that reads Room, prepares a small image, and asks Glance to redraw.

Create these files:

```text
widget/MemoryWidget.kt
widget/MemoryWidgetReceiver.kt
widget/WidgetPhotoWorker.kt
res/xml/memory_widget_info.xml
```

`MemoryWidgetReceiver` extends `GlanceAppWidgetReceiver` and returns your `MemoryWidget`. Register it in the manifest and point metadata at `@xml/memory_widget_info`. The widget XML should include minimum width/height, `resizeMode="horizontal|vertical"`, `widgetCategory="home_screen"`, and a human-readable description. Test it at compact and wide sizes on the emulator.

Update routine:

1. Query Room for photos.
2. Pick a random photo ID (or next one after the previous ID).
3. Resolve `asset:` from Android assets and `user:` under `filesDir/user_photos`.
4. Decode bounds first and downsample to fit widget dimensions. A ~500–600 px wide output is a sensible starting point, but actual good size depends on widget size/density.
5. Save a widget-sized local bitmap or persist the `Bitmap` in an appropriate local state holder; do not put a giant source image in a Glance state string.
6. Update Glance with the small image, caption/date, and selected `photoId`.
7. If no photos exist or an image is unavailable, show a pleasant placeholder with “Open ChristmasKiwi”.

For Android 17, RemoteViews imposes a strict bitmap/icon memory limit. Use one downsampled bitmap that fits the widget, and avoid sending the original image, multiple sizes, or an oversized bitmap in a single update. Widget tap should open `MainActivity` with the photo ID so app navigation opens the correct viewer page. Manual refresh should enqueue a one-time worker or call the widget’s update flow.

Schedule a `PeriodicWorkRequest` every 6 hours with unique work name, `ExistingPeriodicWorkPolicy.KEEP`. WorkManager is inexact: battery saver and OS scheduling may delay the rotation. It is not a clock alarm. Widget should also update immediately on placement and manual refresh. Do not add network constraints; this worker is local-only.

## 4. Android 17 behavior to account for

API 37 targeting opts into Android 17’s target behavior changes. For this app:

- Make screens resize to available space. Do not hard-code a portrait-only layout for tablets/foldables. Adaptive Compose grids and scrollable columns already help.
- Test the widget at different sizes and stay under the RemoteViews bitmap memory limit.
- Read the official changes before final release, because target SDK behavior affects system compatibility. See [Android 17 behavior changes](https://developer.android.com/about/versions/17/behavior-changes-17).

---

## 5. Finish visual polish and accessibility

Apply the same visual rules on every screen:

- Evergreen surfaces and headers, cream reading surfaces, cranberry for hearts/important actions, gold/kiwi as small accents.
- Use Material 3 spacing consistently (8 dp / 16 dp / 24 dp are reasonable steps).
- Make touch targets around 48 dp high.
- Add content descriptions for meaningful images/buttons; decorative snow/confetti can be omitted from accessibility announcements.
- Do not use color alone to say “correct”; include a check mark and text.
- Respect system light/dark mode. Check both using Android Studio emulator settings.
- Ensure stories can scroll and controls do not sit behind system bars. `enableEdgeToEdge()` is already in MainActivity; pass `Scaffold`’s `innerPadding` to screen content.
- Animations should be short, interruptible, and not prevent navigation or taps. Respect Android’s reduced/disabled animation setting if you add an app-level motion preference.

## 6. Manual run-through before release

Use a real phone if available; widget behavior can vary between launchers. These are manual checks, not automated tests:

1. Fresh install: seed appears once and Home loads.
2. Close and reopen: no duplicate starter albums/questions/photos.
3. Add one photo and several photos; cancel the picker once; app remains stable.
4. Turn on airplane mode and verify bundled and copied photos still display.
5. Favorite/unfavorite, select multiple, add to album, remove membership.
6. Create, rename, and delete an album; photos still remain in Memories.
7. Open viewer at a middle photo, swipe in both directions, expand story, toggle heart.
8. Finish trivia, then play again; correct answer scores once.
9. Match cards; mismatches turn back; matching all pairs completes once.
10. Add widget, resize it, refresh it, tap it, and wait for scheduled rotation (remember the schedule is inexact).
11. Rotate the device and try a wide emulator/window if possible.
12. Check dark mode, long captions, empty album, no trivia data, and no photo state.

Do not add internet permission accidentally. In Android Studio’s merged manifest view, search `INTERNET` to verify it is absent. Some dependency manifests can contribute permissions; if one appears, identify the dependency before removing it with manifest tools.

---

# Final personalization and signed APK

## Add your real content

1. Put up to about 300 compressed WebP images in `app/src/main/assets/photos/`.
2. Use simple filenames: `photo_001.webp`, `photo_002.webp`, etc.
3. Update `seed.json` photo records. Each `file` field is relative to `assets/`, such as `photos/photo_001.webp`.
4. Make each ID unique. Set meaningful caption/story/date/favorite values.
5. Ensure every album `photoIds` and `coverPhotoId` points at an existing photo ID.
6. Ensure trivia options have exactly four answers and `correctIndex` is 0–3.
7. Check the `START_DATE` constant in `ui/home/HomeScreen.kt` (currently `2026-07-09`).
8. Keep the placeholder WebP files in the project as a fallback.
9. Keep copies of your original photos and seed file outside the project. Assets become part of the APK; user photos imported on the phone live in app-private storage and are not the same files.

Large assets directly increase APK size. Resize images before adding them. If a photo is only shown as a tile, there is no benefit in bundling it as a huge 8000 px original. Use good quality WebP and inspect the release APK size.

## Build a debug APK first

In Android Studio, choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**. Wait for “APK(s) generated successfully” and click **Locate**. Debug APK is for your own tests; Android Studio signs it with a debug key. Do not give the debug build as the final keepsake if you want a stable release identity.

## Create and protect a release signing key

1. Choose **Build → Generate Signed Bundle / APK…**.
2. Choose **APK**, then **Next**.
3. Select **Create new…** under Key store path.
4. Choose a keystore file location that is backed up securely and outside the app source folder.
5. Enter a strong keystore password and key password. Save them in a password manager.
6. Enter a key alias and validity period; follow the wizard’s guidance.
7. Store at least two secure backups of the keystore and record alias/passwords. Do not put these in Git or send them in chat.
8. Complete the wizard, choose the `release` build variant, and generate the APK.

Future updates must use the same keystore and same `applicationId` (`com.christmaskiwi`) and increase `versionCode`. If you lose the signing key, Android will not accept your future APK as an update to the installed one. This matters even if you only plan to share directly today.

The release APK is normally located at `app/build/outputs/apk/release/`. Transfer it to the phone. The phone may ask permission for the file manager to install apps; enable that for the file manager, install ChristmasKiwi, and then you can disable that setting again if desired. Direct APK sharing does not require publishing on Play Store.

---

## Troubleshooting guide

### Gradle sync fails

Read the first red error, not the last cascading error. Confirm internet is available on the development computer for Gradle dependency download (the finished app itself is offline). Check that `libs.versions.toml` has one section per heading and that aliases in `app/build.gradle.kts` match TOML names. If AGP is changed, Gradle wrapper must be compatible with it. Android 17/API37 requires a current AGP; follow the official compatibility table.

### `Unresolved reference: ksp`

Add the KSP plugin alias in TOML and apply `alias(libs.plugins.ksp)` in the app module. Then sync Gradle. Check version compatibility with the chosen Kotlin/AGP pair.

### Room implementation missing

Confirm `room-compiler` is declared with `ksp(...)`, not `implementation(...)`. Check that entities have `@Entity`, DAO methods are annotated, and the database lists each entity. Run a build again after sync.

### JSON parse crash

Validate braces, commas, quotes, unique IDs, image references, exactly four options, correct answer range, and album references. Temporarily clear app data to retry the first-launch importer. Do not make the importer mark completion before the DB transaction succeeds.

### Image is blank

Check exact filename/case in the assets folder and source key. `asset:` path is relative to `assets/` (so `asset:photos/photo_001.webp`). For `user:` confirm the copied file exists under `filesDir/user_photos/`. Add error logging to the storage helper and render a placeholder instead of throwing.

### Widget image is blank or widget missing

Check manifest receiver class/package, `memory_widget_info.xml`, exported status, and that receiver returns your Glance widget. Check that the worker uses application context and updates Glance after the seed import. Confirm the downsampled image is small enough and file can be decoded.

### Imported photo disappears

Confirm the code copied bytes to `filesDir/user_photos` instead of storing only the original picker URI. Confirm the filename stored in Room matches the final file name. Do not clear app data; Android deletes private files when app data is cleared/uninstalled.

### APK fails to update

Use the same signing keystore and alias, keep `applicationId` unchanged, and raise `versionCode`. A debug APK signed with the debug key cannot normally replace a release APK signed with your private key; uninstalling first removes local app data, so back up what you need before doing that.

---

## Official reference links

- [Android 17 SDK setup/API 37](https://developer.android.com/about/versions/17/setup-sdk)
- [Android 17 behavior changes](https://developer.android.com/about/versions/17/behavior-changes-17)
- [AGP and SDK compatibility](https://developer.android.com/build/releases/about-agp)
- [Compose BOM](https://developer.android.com/develop/ui/compose/bom)
- [Room guide](https://developer.android.com/training/data-storage/room)
- [Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker)
- [Navigation in Compose](https://developer.android.com/develop/ui/compose/navigation)
- [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started)
- [Glance widgets](https://developer.android.com/develop/ui/compose/glance)
- [Android app signing](https://developer.android.com/studio/publish/app-signing)
