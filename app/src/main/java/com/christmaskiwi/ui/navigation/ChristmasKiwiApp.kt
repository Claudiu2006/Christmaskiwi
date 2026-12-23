package com.christmaskiwi.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.christmaskiwi.ui.AlbumsViewModel
import com.christmaskiwi.ui.ChristmasKiwiViewModelFactory
import com.christmaskiwi.ui.HomeViewModel
import com.christmaskiwi.ui.MemoryMatchViewModel
import com.christmaskiwi.ui.MemoriesViewModel
import com.christmaskiwi.ui.PhotoViewerViewModel
import com.christmaskiwi.ui.TriviaViewModel
import com.christmaskiwi.ui.albums.AlbumsScreen
import com.christmaskiwi.ui.games.MemoryMatchScreen
import com.christmaskiwi.ui.games.TriviaScreen
import com.christmaskiwi.ui.home.HomeScreen
import com.christmaskiwi.ui.memories.MemoriesScreen
import com.christmaskiwi.ui.memories.PhotoViewerScreen

private object Route {
    const val HOME = "home"
    const val MEMORIES = "memories"
    const val GAMES = "games"
    const val ALBUMS = "albums"
    const val TRIVIA = "games/trivia"
    const val MATCH = "games/match"
    const val VIEWER = "viewer/{photoId}"
    fun viewer(photoId: String) = "viewer/$photoId"
}

private data class BottomDestination(val route: String, val label: String, val symbol: String)

private val bottomDestinations = listOf(
    BottomDestination(Route.HOME, "Acasa", "⌂"),
    BottomDestination(Route.MEMORIES, "Amintiri", "♡"),
    BottomDestination(Route.GAMES, "Joculete", "✦"),
    BottomDestination(Route.ALBUMS, "Albume", "▣")
)

/** App navigation. initialPhotoId is used by the home-screen widget. */
@Composable
fun ChristmasKiwiApp(
    initialPhotoId: String? = null,
    onWidgetPhotoOpened: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current.applicationContext
    val factory = remember(context) { ChristmasKiwiViewModelFactory(context) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTopLevelRoute = when {
        currentRoute == Route.TRIVIA || currentRoute == Route.MATCH -> Route.GAMES
        else -> currentRoute
    }
    val showBottomBar = bottomDestinations.any { it.route == selectedTopLevelRoute }

    LaunchedEffect(initialPhotoId) {
        if (!initialPhotoId.isNullOrBlank()) {
            navController.navigate(Route.viewer(initialPhotoId)) { launchSingleTop = true }
            onWidgetPhotoOpened()
        }
    }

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
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(destination.symbol, style = MaterialTheme.typography.titleMedium) },
                            label = { Text(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController, startDestination = Route.HOME, modifier = Modifier.padding(innerPadding)) {
            composable(Route.HOME) {
                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenMemories = { navController.navigate(Route.MEMORIES) },
                    onOpenPhoto = { navController.navigate(Route.viewer(it)) },
                    onOpenTrivia = { navController.navigate(Route.TRIVIA) },
                    onOpenMatch = { navController.navigate(Route.MATCH) }
                )
            }
            composable(Route.MEMORIES) {
                val memoriesViewModel: MemoriesViewModel = viewModel(factory = factory)
                MemoriesScreen(
                    viewModel = memoriesViewModel,
                    onOpenPhoto = { navController.navigate(Route.viewer(it)) }
                )
            }
            composable(Route.GAMES) {
                GamesScreen(
                    onTrivia = { navController.navigate(Route.TRIVIA) },
                    onMatch = { navController.navigate(Route.MATCH) }
                )
            }
            composable(Route.ALBUMS) {
                val albumsViewModel: AlbumsViewModel = viewModel(factory = factory)
                val memoriesViewModel: MemoriesViewModel = viewModel(factory = factory)
                AlbumsScreen(
                    albumsViewModel = albumsViewModel,
                    memoriesViewModel = memoriesViewModel,
                    onOpenPhoto = { navController.navigate(Route.viewer(it)) }
                )
            }
            composable(Route.TRIVIA) {
                val triviaViewModel: TriviaViewModel = viewModel(factory = factory)
                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                val photos by homeViewModel.photos.collectAsStateWithLifecycle()
                TriviaScreen(
                    viewModel = triviaViewModel,
                    photos = photos,
                    onBack = { if (!navController.popBackStack()) navController.navigate(Route.GAMES) }
                )
            }
            composable(Route.MATCH) {
                val matchViewModel: MemoryMatchViewModel = viewModel(factory = factory)
                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                val photos by homeViewModel.photos.collectAsStateWithLifecycle()
                val albumsViewModel: AlbumsViewModel = viewModel(factory = factory)
                val albums by albumsViewModel.albums.collectAsStateWithLifecycle()
                MemoryMatchScreen(
                    viewModel = matchViewModel,
                    photos = photos,
                    albums = albums,
                    onBack = { if (!navController.popBackStack()) navController.navigate(Route.GAMES) }
                )
            }
            composable(
                route = Route.VIEWER,
                arguments = listOf(navArgument("photoId") { type = NavType.StringType })
            ) { entry ->
                val photoId = entry.arguments?.getString("photoId").orEmpty()
                val viewerViewModel: PhotoViewerViewModel = viewModel(factory = factory)
                val albumsViewModel: AlbumsViewModel = viewModel(factory = factory)
                val memoriesViewModel: MemoriesViewModel = viewModel(factory = factory)
                PhotoViewerScreen(
                    initialPhotoId = photoId,
                    viewerViewModel = viewerViewModel,
                    albumsViewModel = albumsViewModel,
                    memoriesViewModel = memoriesViewModel,
                    onBack = {
                        if (!navController.popBackStack()) navController.navigate(Route.HOME)
                    }
                )
            }
        }
    }
}

@Composable
private fun GamesScreen(onTrivia: () -> Unit, onMatch: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Joculete pentru tine", style = MaterialTheme.typography.headlineSmall)
        androidx.compose.material3.Card(onClick = onTrivia) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text("Quiz ca tot esti smart", style = MaterialTheme.typography.titleLarge)
                Text("Joc de memorie si intrebari stupide", style = MaterialTheme.typography.bodyMedium)
            }
        }
        androidx.compose.material3.Card(onClick = onMatch) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text("Gaseste perechea", style = MaterialTheme.typography.titleLarge)
                Text("Gaseste pozele la fel, doar ca sunt pozele noastre", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
