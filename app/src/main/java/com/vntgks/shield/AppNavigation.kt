package com.vntgks.shield

import androidx.compose.runtime.Composable
import androidx.navigation.compose.*
import androidx.navigation.NavHostController

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {

        composable("home") {
            HomeScreen(navController)
        }

        composable("contacts") {
            ContactsScreen(navController)
        }
        composable("about") {
            AboutScreen(navController)
        }

    }
}
