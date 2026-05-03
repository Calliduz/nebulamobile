package com.example.nebula_mobile.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.nebula_mobile.ui.components.SecureUplink
import com.example.nebula_mobile.ui.detail.DetailScreen
import com.example.nebula_mobile.ui.detail.DetailViewModel
import com.example.nebula_mobile.ui.home.HomeViewModel
import com.example.nebula_mobile.ui.home.HomeUiState
import com.example.nebula_mobile.ui.home.HomeScreen
import com.example.nebula_mobile.ui.player.PlayerScreen
import com.example.nebula_mobile.ui.search.SearchScreen
import com.example.nebula_mobile.ui.search.SearchViewModel
import com.example.nebula_mobile.ui.discovery.DiscoveryScreen
import com.example.nebula_mobile.ui.library.LibraryScreen
import com.example.nebula_mobile.ui.theme.Obsidian
import kotlinx.coroutines.delay

@Composable
fun NebulaNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            val viewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = viewModel,
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }
        
        composable("search") {
            val viewModel: SearchViewModel = hiltViewModel()
            SearchScreen(
                viewModel = viewModel,
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }

        composable("movies") {
            DiscoveryScreen(
                category = "movie",
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }

        composable("tvshows") {
            DiscoveryScreen(
                category = "tv",
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }

        composable("dramas") {
            DiscoveryScreen(
                category = "dramas",
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }

        composable("library") {
            LibraryScreen(
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }

        composable(
            route = "detail/{type}/{id}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type") ?: "movie"
            val id = backStackEntry.arguments?.getString("id") ?: ""
            val viewModel: DetailViewModel = hiltViewModel()
            
            DetailScreen(
                id = id,
                type = type,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onPlay = { movie, season, episode ->
                    viewModel.addToHistory(movie)
                    val logoParam = if (movie.clearLogo != null) "&logo=${java.net.URLEncoder.encode(movie.clearLogo, "UTF-8")}" else ""
                    val path = if (season != null && episode != null) {
                        "uplink/${movie.type}/${movie.id}?season=$season&episode=$episode$logoParam"
                    } else {
                        "uplink/${movie.type}/${movie.id}?logo=${if (movie.clearLogo != null) java.net.URLEncoder.encode(movie.clearLogo, "UTF-8") else ""}"
                    }
                    navController.navigate(path)
                },
                onMovieClick = { movie ->
                    navController.navigate("detail/${movie.type}/${movie.id}")
                }
            )
        }

        composable(
            route = "uplink/{type}/{id}?season={season}&episode={episode}&logo={logo}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
                navArgument("season") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("episode") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("logo") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type") ?: "movie"
            val id = backStackEntry.arguments?.getString("id") ?: ""
            val season = backStackEntry.arguments?.getString("season")
            val episode = backStackEntry.arguments?.getString("episode")
            val logo = backStackEntry.arguments?.getString("logo")
            
            androidx.compose.runtime.LaunchedEffect(Unit) {
                delay(1500)
                val encodedLogo = if (logo != null) java.net.URLEncoder.encode(logo, "UTF-8") else null
                val playerPath = buildString {
                    append("player/$type/$id")
                    val params = mutableListOf<String>()
                    if (season != null) params.add("season=$season")
                    if (episode != null) params.add("episode=$episode")
                    if (encodedLogo != null) params.add("logo=$encodedLogo")
                    if (params.isNotEmpty()) append("?${params.joinToString("&")}")
                }
                navController.navigate(playerPath) {
                    // Pop up to the detail screen, not home, so back button works correctly
                    popUpTo("detail/$type/$id") { inclusive = false }
                }
            }
            SecureUplink(logoUrl = logo)
        }

        composable(
            route = "player/{type}/{id}?season={season}&episode={episode}&logo={logo}",
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
                navArgument("season") { type = NavType.IntType; defaultValue = 1 },
                navArgument("episode") { type = NavType.IntType; defaultValue = 1 },
                navArgument("logo") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type") ?: "movie"
            val id = backStackEntry.arguments?.getString("id") ?: ""
            val season = backStackEntry.arguments?.getInt("season")
            val episode = backStackEntry.arguments?.getInt("episode")
            val logo = backStackEntry.arguments?.getString("logo")
            
            PlayerScreen(id, type, season, episode, logoUrl = logo)
        }

    }
}
