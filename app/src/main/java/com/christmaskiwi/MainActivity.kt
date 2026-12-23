package com.christmaskiwi

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.christmaskiwi.data.db.ChristmasDatabase
import com.christmaskiwi.data.seed.SeedImporter
import com.christmaskiwi.ui.navigation.ChristmasKiwiApp
import com.christmaskiwi.ui.theme.ChristmasKiwiTheme
import com.christmaskiwi.widget.WidgetRotationScheduler

class MainActivity : ComponentActivity() {
    private val database by lazy { ChristmasDatabase.getInstance(applicationContext) }
    private val widgetPhotoIdState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        widgetPhotoIdState.value = intent.getStringExtra(EXTRA_WIDGET_PHOTO_ID)
        setContent {
            ChristmasKiwiTheme {
                var retryNumber by remember { mutableIntStateOf(0) }
                var importState by remember { mutableStateOf<SeedImportState>(SeedImportState.Loading) }

                LaunchedEffect(retryNumber) {
                    importState = SeedImportState.Loading
                    importState = try {
                        SeedImporter.seedIfNeeded(applicationContext, database)
                        WidgetRotationScheduler.ensureScheduled(applicationContext)
                        runCatching { WidgetRotationScheduler.updateWidgetNow(applicationContext) }
                        SeedImportState.Ready
                    } catch (_: Exception) {
                        SeedImportState.Failed("Nu am reusit sa incarc amintirile fuckkkk nu merge seeder fuckkkkkk:(")
                    }
                }

                when (val state = importState) {
                    SeedImportState.Loading -> ImportLoadingScreen()
                    SeedImportState.Ready -> ChristmasKiwiApp(
                        initialPhotoId = widgetPhotoIdState.value,
                        onWidgetPhotoOpened = { widgetPhotoIdState.value = null }
                    )
                    is SeedImportState.Failed -> ImportErrorScreen(
                        message = state.message,
                        onRetry = { retryNumber++ }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetPhotoIdState.value = intent.getStringExtra(EXTRA_WIDGET_PHOTO_ID)
    }

    companion object {
        const val EXTRA_WIDGET_PHOTO_ID = "photo_id"
    }
}

private sealed interface SeedImportState {
    data object Loading : SeedImportState
    data object Ready : SeedImportState
    data class Failed(val message: String) : SeedImportState
}

@Composable
private fun ImportLoadingScreen() {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
            Text("Prepar amintiri sunt nebun stai o leaca", modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun ImportErrorScreen(message: String, onRetry: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Ceva nu merge bine ce drq are")
            Text(message, modifier = Modifier.padding(top = 8.dp))
            Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                Text("Mai incearca")
            }
        }
    }
}

