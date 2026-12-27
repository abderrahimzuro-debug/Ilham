package com.ilham.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ilham.app.ui.screens.AzkarScreen
import com.ilham.app.ui.screens.HadithFiqhScreen
import com.ilham.app.ui.screens.HomeScreen
import com.ilham.app.ui.screens.QuranScreen
import com.ilham.app.ui.screens.SettingsScreen
import com.ilham.app.ui.theme.IlhamTheme

sealed class IlhamRoute(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector
) {
    data object Home : IlhamRoute("home", "الرئيسية", "Home", Icons.Rounded.Home)
    data object Quran : IlhamRoute("quran", "القرآن", "Quran", Icons.Rounded.MenuBook)
    data object Hadith : IlhamRoute("hadith", "الحديث", "Hadith", Icons.Rounded.AutoStories)
    data object Azkar : IlhamRoute("azkar", "الأذكار", "Adhkar", Icons.Rounded.SelfImprovement)
    data object Settings : IlhamRoute("settings", "الإعدادات", "Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IlhamApp()
        }
    }
}

@Composable
fun IlhamApp() {
    // Multilingual applies to UI/settings only, never to Mushaf or Hadith Arabic texts.
    var uiLanguage by remember { mutableStateOf("ar") }
    var darkTheme by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: IlhamRoute.Home.route

    val tabs = listOf(
        IlhamRoute.Home,
        IlhamRoute.Quran,
        IlhamRoute.Hadith,
        IlhamRoute.Azkar,
        IlhamRoute.Settings
    )

    IlhamTheme(darkTheme = darkTheme) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(if (uiLanguage == "ar") tab.labelAr else tab.labelEn) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = IlhamRoute.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(IlhamRoute.Home.route) {
                    HomeScreen(
                        isArabic = uiLanguage == "ar",
                        onNavigate = { target -> navController.navigate(target) }
                    )
                }
                composable(IlhamRoute.Quran.route) {
                    QuranScreen(isArabic = uiLanguage == "ar")
                }
                composable(IlhamRoute.Hadith.route) {
                    HadithFiqhScreen(isArabic = uiLanguage == "ar")
                }
                composable(IlhamRoute.Azkar.route) {
                    AzkarScreen(isArabic = uiLanguage == "ar")
                }
                composable(IlhamRoute.Settings.route) {
                    SettingsScreen(
                        isArabic = uiLanguage == "ar",
                        darkTheme = darkTheme,
                        onToggleLanguage = {
                            uiLanguage = if (uiLanguage == "ar") "en" else "ar"
                        },
                        onToggleTheme = { darkTheme = !darkTheme }
                    )
                }
            }
        }
    }
}
