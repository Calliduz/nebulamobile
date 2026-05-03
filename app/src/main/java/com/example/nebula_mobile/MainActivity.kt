package com.example.nebula_mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.nebula_mobile.ui.navigation.NebulaNavGraph
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.NebulaMobileTheme
import com.example.nebula_mobile.ui.theme.Obsidian
import com.example.nebula_mobile.ui.components.TransmissionBar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NebulaMobileTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                Scaffold(
                    topBar = {
                        if (currentRoute != null && !currentRoute.startsWith("player") && !currentRoute.startsWith("uplink")) {
                            TransmissionBar()
                        }
                    },
                    bottomBar = {
                        if (currentRoute != null && !currentRoute.startsWith("player") && !currentRoute.startsWith("uplink")) {
                            NavigationBar(containerColor = Obsidian) {
                                NavigationItem.entries.forEach { item ->
                                    NavigationBarItem(
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        selected = currentRoute == item.route,
                                        onClick = {
                                            if (currentRoute != item.route) {
                                                navController.navigate(item.route) {
                                                    popUpTo(navController.graph.startDestinationId)
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = NebulaCyan,
                                            selectedTextColor = NebulaCyan,
                                            indicatorColor = Obsidian,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        NebulaNavGraph(navController = navController)
                    }
                }
            }
        }
    }
}

enum class NavigationItem(val route: String, val icon: ImageVector, val label: String) {
    Home("home", Icons.Default.Home, "Home"),
    Search("search", Icons.Default.Search, "Search"),
    Movies("movies", Icons.Default.Movie, "Movies"),
    TVShows("tvshows", Icons.Default.Tv, "TV"),
    Dramas("dramas", Icons.Default.TheaterComedy, "Dramas"),
    Library("library", Icons.Default.LibraryBooks, "Library")
}
