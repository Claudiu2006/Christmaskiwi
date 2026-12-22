package com.christmaskiwi.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Displays either a bundled asset photo or an imported private-file photo with Coil. */
@Composable
fun MemoryPhoto(
    sourceUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val photoFile = produceState<File?>(initialValue = null, key1 = sourceUri) {
        value = withContext(Dispatchers.IO) { resolveLocalPhoto(context, sourceUri) }
    }.value

    if (photoFile == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("♡", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        AsyncImage(
            model = photoFile,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

private fun resolveLocalPhoto(context: Context, sourceUri: String): File? {
    return when {
        sourceUri.startsWith("asset:") -> {
            val assetPath = sourceUri.removePrefix("asset:")
            if (!assetPath.startsWith("photos/") || assetPath.contains("..")) return null
            val cacheName = "bundled_${assetPath.replace('/', '_')}"
            val cached = File(context.cacheDir, cacheName)
            if (!cached.exists()) {
                cached.outputStream().use { output ->
                    context.assets.open(assetPath).use { input -> input.copyTo(output) }
                }
            }
            cached
        }

        sourceUri.startsWith("user:") -> {
            val name = sourceUri.removePrefix("user:")
            val root = File(context.filesDir, "user_photos").canonicalFile
            val candidate = File(root, name).canonicalFile
            if (candidate.path.startsWith(root.path + File.separator) && candidate.isFile) {
                candidate
            } else null
        }

        else -> null
    }
}
