package com.christmaskiwi.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.christmaskiwi.ui.ChristmasKiwiViewModelFactory
import com.christmaskiwi.ui.HomeViewModel
import com.christmaskiwi.ui.home.HomeScreen

private object Route {
    const val HOME = "home"
    const val MEMORIES = "memories"
    const val GAMES = "games"
    const val ALBUMS = "albums"
    const val TRIVIA = "games/trivia"
    const val MATCH = "games/match"
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val symbol: String
)

private val bottomDestinations = listOf(
    BottomDestination(Route.HOME, "Home", "⌂"),
    BottomDestination(Route.MEMORIES, "Memories", "♡"),
    BottomDestination(Route.GAMES, "Games", "✦"),
    BottomDestination(Route.ALBUMS, "Albums", "▣")
)

@Composable
fun ChristmasKiwiApp() {
    val navController = rememberNavController()
    val context = LocalContext.current.applicationContext
    val factory = remember(context) { ChristmasKiwiViewModelFactory(context) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTopLevelRoute = currentRoute?.substringBefore('/')
    val showBottomBar = bottomDestinations.any { it.route == selectedTopLevelRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = selectedTopLevelRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(destination.symbol, style = MaterialTheme.typography.titleMedium) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Route.HOME) {
                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenMemories = { navController.navigate(Route.MEMORIES) },
                    onOpenTrivia = { navController.navigate(Route.TRIVIA) },
                    onOpenMatch = { navController.navigate(Route.MATCH) }
                )
            }
            composable(Route.MEMORIES) {
                PlaceholderPage(
                    title = "Memories",
                    description = "Your photos are safely seeded. The photo grid, favorites, and Add Photos picker are the next build step."
                )
            }
            composable(Route.GAMES) {
                PlaceholderPage(
                    title = "Little games",
                    description = "Choose a game to revisit a favorite moment.",
                    actionText = "When did we…?",
                    onAction = { navController.navigate(Route.TRIVIA) },
                    secondActionText = "Story flip cards",
                    onSecondAction = { navController.navigate(Route.MATCH) }
                )
            }
            composable(Route.ALBUMS) {
                PlaceholderPage(
                    title = "Albums",
                    description = "Your starter albums are ready. Album browsing and editing are the next build step."
                )
            }
            composable(Route.TRIVIA) {
                PlaceholderPage(
                    title = "When did we…?",
                    description = "Trivia questions are stored locally. The answer cards and story reveal are coming in the Games pass.",
                    actionText = "Back to games",
                    onAction = { navController.popBackStack() }
                )
            }
            composable(Route.MATCH) {
                PlaceholderPage(
                    title = "Story flip cards",
                    description = "Your memory match board will use photos already saved on this device.",
                    actionText = "Back to games",
                    onAction = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun PlaceholderPage(
    title: String,
    description: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    secondActionText: String? = null,
    onSecondAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )
        if (actionText != null && onAction != null) {
            Button(onClick = onAction, modifier = Modifier.padding(top = 20.dp)) {
                Text(actionText)
            }
        }
        if (secondActionText != null && onSecondAction != null) {
            OutlinedButton(onClick = onSecondAction) { Text(secondActionText) }
        }
    }
}
