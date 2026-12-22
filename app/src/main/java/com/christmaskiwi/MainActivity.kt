package com.christmaskiwi

import android.os.Bundle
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

class MainActivity : ComponentActivity() {
    private val database by lazy { ChristmasDatabase.getInstance(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChristmasKiwiTheme {
                var retryNumber by remember { mutableIntStateOf(0) }
                var importState by remember { mutableStateOf<SeedImportState>(SeedImportState.Loading) }

                LaunchedEffect(retryNumber) {
                    importState = SeedImportState.Loading
                    importState = try {
                        SeedImporter.seedIfNeeded(applicationContext, database)
                        SeedImportState.Ready
                    } catch (error: Exception) {
                        SeedImportState.Failed(error.message ?: "Unknown seed import error")
                    }
                }

                when (val state = importState) {
                    SeedImportState.Loading -> ImportLoadingScreen()
                    SeedImportState.Ready -> ChristmasKiwiApp()
                    is SeedImportState.Failed -> ImportErrorScreen(
                        message = state.message,
                        onRetry = { retryNumber++ }
                    )
                }
            }
        }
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
            Text("Preparing your memories…", modifier = Modifier.padding(top = 16.dp))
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
            Text("ChristmasKiwi couldn't load its starter memories.")
            Text(message, modifier = Modifier.padding(top = 8.dp))
            Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                Text("Try again")
            }
        }
    }
}

