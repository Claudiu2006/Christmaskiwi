package com.christmaskiwi.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.cornerRadius
import androidx.glance.GlanceId
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.christmaskiwi.MainActivity
import com.christmaskiwi.data.db.ChristmasDatabase
import com.christmaskiwi.data.db.PhotoEntity
import com.christmaskiwi.data.repository.selectPhotoOfTheDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private val WidgetPhotoId = ActionParameters.Key<String>(MainActivity.EXTRA_WIDGET_PHOTO_ID)

/** Shows the same app-selected memory of the day in every widget instance. */
class ChristmasKiwiWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val selected: Pair<PhotoEntity, Bitmap>? = withContext(Dispatchers.IO) {
            runCatching {
                val database = ChristmasDatabase.getInstance(context.applicationContext)
                val photos = database.photoDao().observeAll().first()
                val photo = selectPhotoOfTheDay(photos) ?: return@runCatching null
                val bitmap = loadWidgetBitmap(context, photo) ?: return@runCatching null
                photo to bitmap
            }.getOrNull()
        }

        provideContent {
            GlanceTheme {
                val openAction = if (selected == null) {
                    actionStartActivity<MainActivity>()
                } else {
                    actionStartActivity<MainActivity>(parameters = actionParametersOf(WidgetPhotoId to selected.first.id))
                }
                Box(
                    modifier = androidx.glance.GlanceModifier.fillMaxSize()
                        .cornerRadius(18.dp)
                        .background(GlanceTheme.colors.inverseSurface)
                        .clickable(onClick = openAction),
                    contentAlignment = Alignment.BottomStart
                ) {
                    val (photo, bitmap) = selected ?: (null to null)
                    if (photo != null && bitmap != null) {
                        Image(
                            provider = ImageProvider(bitmap),
                            contentDescription = photo.caption.ifBlank { "Amintire ChristmasKiwi" },
                            modifier = androidx.glance.GlanceModifier.fillMaxSize().clickable(onClick = openAction),
                            contentScale = ContentScale.Crop
                        )
                        Column(
                            modifier = androidx.glance.GlanceModifier.fillMaxWidth()
                                .background(GlanceTheme.colors.inverseSurface)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .clickable(onClick = openAction)
                        ) {
                            Text(
                                text = photo.caption.ifBlank { "O amintire mica" },
                                style = TextStyle(color = GlanceTheme.colors.inverseOnSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            )
                            Text(
                                text = photo.dateTaken?.let(::formatDate) ?: "Amintirea noastra",
                                style = TextStyle(color = GlanceTheme.colors.inverseOnSurface, fontSize = 11.sp)
                            )
                        }
                    } else {
                        Box(
                            modifier = androidx.glance.GlanceModifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "ChristmasKiwi",
                                    style = TextStyle(color = GlanceTheme.colors.inverseOnSurface, fontWeight = FontWeight.Bold, fontSize = 17.sp),
                                    modifier = androidx.glance.GlanceModifier.clickable(onClick = openAction)
                                )
                                Spacer(androidx.glance.GlanceModifier.height(5.dp))
                                Text("Adauga o poza ACUM ", style = TextStyle(color = GlanceTheme.colors.inverseOnSurface, fontSize = 12.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}

class ChristmasKiwiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChristmasKiwiWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetRotationScheduler.ensureScheduled(context)
    }
}

class WidgetRotationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        ChristmasKiwiWidget().updateAll(applicationContext)
        WidgetRotationScheduler.scheduleNextDaily(applicationContext)
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}

object WidgetRotationScheduler {
    private const val UNIQUE_WORK_NAME = "christmaskiwi_widget_daily_photo_v2"
    private const val LEGACY_ROTATION_WORK_NAME = "christmaskiwi_widget_photo_rotation"
    private const val LEGACY_REFRESH_WORK_NAME = "christmaskiwi_widget_photo_refresh"

    fun ensureScheduled(context: Context) {
        val request = nextDailyRequest()
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(LEGACY_ROTATION_WORK_NAME)
        workManager.cancelUniqueWork(LEGACY_REFRESH_WORK_NAME)
        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    suspend fun updateWidgetNow(context: Context) {
        ChristmasKiwiWidget().updateAll(context.applicationContext)
    }

    internal fun scheduleNextDaily(context: Context) {
        val request = nextDailyRequest()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    private fun nextDailyRequest() = OneTimeWorkRequestBuilder<WidgetRotationWorker>()
        .setInitialDelay(millisUntilNextLocalDay(), TimeUnit.MILLISECONDS)
        .build()

    private fun millisUntilNextLocalDay(): Long {
        val now = ZonedDateTime.now()
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1L)
    }
}

private fun loadWidgetBitmap(context: Context, photo: PhotoEntity): Bitmap? {
    val streamProvider: () -> java.io.InputStream? = when {
        photo.sourceUri.startsWith("asset:") -> {
            val path = photo.sourceUri.removePrefix("asset:")
            if (!path.startsWith("photos/") || path.contains("..")) return null
            ({ context.assets.open(path) })
        }
        photo.sourceUri.startsWith("user:") -> {
            val name = photo.sourceUri.removePrefix("user:")
            val root = File(context.filesDir, "user_photos").canonicalFile
            val file = File(root, name).canonicalFile
            if (!file.path.startsWith(root.path + File.separator) || !file.isFile) return null
            ({ file.inputStream() })
        }
        else -> return null
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = streamProvider() ?: return null
    boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > MAX_WIDGET_EDGE) sampleSize *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    return streamProvider()?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun formatDate(epochMillis: Long): String =
    java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("ro", "RO")).format(java.util.Date(epochMillis))

private const val MAX_WIDGET_EDGE = 600
