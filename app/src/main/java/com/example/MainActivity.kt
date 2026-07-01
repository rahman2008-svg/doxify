package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppDatabase
import com.example.data.ScannerRepository
import com.example.ui.screens.CameraScanScreen
import com.example.ui.screens.CropScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DocDetailScreen
import com.example.ui.screens.FilterScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ScannerViewModel
import com.example.ui.viewmodel.ScannerViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize local Room database and repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ScannerRepository(database)

        setContent {
            MyApplicationTheme {
                // Shared ScannerViewModel across the navigation graph
                val scannerViewModel: ScannerViewModel = viewModel(
                    factory = ScannerViewModelFactory(repository)
                )

                DoxifyAppNavigation(viewModel = scannerViewModel)
            }
        }
    }
}

@Composable
fun DoxifyAppNavigation(viewModel: ScannerViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "dashboard",
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Main Dashboard Screen (Root of folders and documents)
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                onNavigateToScan = {
                    navController.navigate("camera")
                },
                onNavigateToDocDetail = { docId ->
                    navController.navigate("detail/$docId")
                }
            )
        }

        // 2. Custom Viewfinder Camera Scan Screen
        composable("camera") {
            CameraScanScreen(
                viewModel = viewModel,
                onNavigateToCrop = {
                    navController.navigate("crop")
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 3. Interactive Corner-point Crop Screen
        composable("crop") {
            CropScreen(
                viewModel = viewModel,
                onNavigateToFilter = {
                    navController.navigate("filter")
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 4. Offline Enhance Filters Screen
        composable("filter") {
            FilterScreen(
                viewModel = viewModel,
                onNavigateToDocDetail = { docId ->
                    navController.navigate("detail/$docId") {
                        // Pop camera, crop, filter screens off stack to clean nav history
                        popUpTo("dashboard") { inclusive = false }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 5. Document Detail and PDF Export/Share Screen
        composable(
            route = "detail/{documentId}",
            arguments = listOf(navArgument("documentId") { type = NavType.LongType })
        ) { backStackEntry ->
            val documentId = backStackEntry.arguments?.getLong("documentId") ?: 0L
            
            // Ensure ViewModel has active document set
            LaunchedEffect(documentId) {
                viewModel.setActiveDocument(documentId)
            }

            DocDetailScreen(
                viewModel = viewModel,
                onNavigateToAddPage = {
                    navController.navigate("camera")
                },
                onNavigateBack = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            )
        }
    }
}
