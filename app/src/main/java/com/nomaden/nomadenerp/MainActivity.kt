package com.nomaden.nomadenerp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nomaden.nomadenerp.ui.theme.NOMADENERPTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NOMADENERPTheme {
                AppNavigation()
            }
        }
    }
}

// Judul sesuai mode yang dipilih di menu STOCK
fun stockModeTitle(mode: String): String =
    if (mode == "on") "STOCK BBC DB ON" else "STOCK BBC DB OFF"

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onRegisterClick = { navController.navigate("register") }
            )
        }
        composable("register") {
            RegisterScreen(onBack = { navController.popBackStack() })
        }
        composable("home") {
            HomeScreen(
                onModuleClick = { name ->
                    if (name == "STOCK") {
                        navController.navigate("stock_menu")
                    } else {
                        navController.navigate("module/$name")
                    }
                }
            )
        }
        composable("stock_menu") {
            StockMenuScreen(
                onOptionClick = { mode -> navController.navigate("stock/$mode") },
                onTotalClick = { navController.navigate("total_bbc") },
                onBack = { navController.popBackStack() }
            )
        }
        composable("total_bbc") {
            TotalBbcScreen(onBack = { navController.popBackStack() })
        }
        composable("stock/{mode}") { entry ->
            val mode = entry.arguments?.getString("mode") ?: "on"
            ServerGroupScreen(
                title = stockModeTitle(mode),
                onGroupClick = { code -> navController.navigate("stock/$mode/$code") },
                onBack = { navController.popBackStack() }
            )
        }
        composable("stock/{mode}/{server}") { entry ->
            val mode = entry.arguments?.getString("mode") ?: "on"
            val server = entry.arguments?.getString("server")?.toIntOrNull() ?: 0
            StockScreen(
                title = stockModeTitle(mode),
                serverCode = server,
                onBack = { navController.popBackStack() }
            )
        }
        composable("module/{name}") { entry ->
            ModuleScreen(
                name = entry.arguments?.getString("name") ?: "",
                onBack = { navController.popBackStack() }
            )
        }
    }
}