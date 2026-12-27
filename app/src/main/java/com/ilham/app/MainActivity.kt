package com.ilham.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ilham.app.adhan.AdhanScheduler
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.i18n.IlhamLanguageRegistry
import com.ilham.app.ui.components.IlhamNavMotion
import com.ilham.app.ui.components.IlhamSplashOverlay
import com.ilham.app.ui.screens.AzkarScreen
import com.ilham.app.ui.screens.HadithFiqhScreen
import com.ilham.app.ui.screens.HomeScreen
import com.ilham.app.ui.screens.IlhamMoreHubScreen
import com.ilham.app.ui.screens.PrayerGuideScreen
import com.ilham.app.ui.screens.QuranScreen
import com.ilham.app.ui.screens.SettingsScreen
import com.ilham.app.ui.screens.SmartChallengesScreen
import com.ilham.app.ui.theme.IlhamColors
import com.ilham.app.ui.theme.IlhamTheme
import com.ilham.app.update.AppUpdateInfo
import com.ilham.app.update.IlhamUpdatePromptDialog
import com.ilham.app.update.InAppUpdateManager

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
    data object More : IlhamRoute("more", "المزيد", "More", Icons.Rounded.GridView)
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
    val context = LocalContext.current
    val prefs = remember { IlhamPreferences(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    // Multilingual applies to UI/settings only, never to Mushaf or Hadith Arabic texts.
    var uiLanguage by remember { mutableStateOf(prefs.uiLanguage) }
    var darkTheme by remember { mutableStateOf(prefs.darkTheme) }
    var methodId by remember { mutableStateOf(prefs.calculationMethodId) }
    var cityId by remember { mutableStateOf(prefs.cityId) }
    var reciterId by remember { mutableStateOf(prefs.reciterId) }
    var hanafiAsr by remember { mutableStateOf(prefs.hanafiAsr) }
    var minuteOffset by remember { mutableIntStateOf(prefs.prayerMinuteOffset) }
    var showSplash by remember { mutableStateOf(true) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val uiStrings = remember(uiLanguage) { IlhamLanguageRegistry.stringsFor(uiLanguage) }

    LaunchedEffect(Unit) {
        // (Re)arm today's remaining adhan alarms on every launch; PendingIntent
        // identities are stable, so this replaces rather than duplicates alarms.
        AdhanScheduler.scheduleAllUpcoming(context)
        // Ask for notification permission at most once, and only when it is
        // not already granted. (The system normally suppresses repeat prompts
        // after a denial, but launching on every cold start/rotation is noisy
        // and surprising; Settings offers a manual re-enable path.)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !prefs.notificationPermissionAsked
        ) {
            prefs.notificationPermissionAsked = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val update = InAppUpdateManager.checkForUpdate(context)
        if (update != null && update.isNewer) {
            availableUpdate = update
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: IlhamRoute.Home.route

    val tabs = listOf(
        IlhamRoute.Home,
        IlhamRoute.Quran,
        IlhamRoute.Hadith,
        IlhamRoute.Azkar,
        IlhamRoute.More
    )

    val subRoutes = remember { setOf("challenges", "prayer_guide", "settings") }
    val selectedTabRoute = if (currentRoute in subRoutes) IlhamRoute.More.route else currentRoute

    fun tabLabel(tab: IlhamRoute): String = when (tab) {
        IlhamRoute.Home -> uiStrings.home
        IlhamRoute.Quran -> uiStrings.quran
        IlhamRoute.Hadith -> uiStrings.hadith
        IlhamRoute.Azkar -> uiStrings.azkar
        IlhamRoute.More -> if (uiLanguage == "ar") tab.labelAr else tab.labelEn
    }

    fun navigateToTab(route: String) {
        if (route in subRoutes) {
            navController.navigate(route) { launchSingleTop = true }
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    IlhamTheme(darkTheme = darkTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTabRoute == tab.route,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tabLabel(tab)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (darkTheme) IlhamColors.EmeraldDeep else IlhamColors.EmeraldPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (darkTheme) IlhamColors.GoldLight else IlhamColors.GoldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = IlhamRoute.Home.route,
                    modifier = Modifier.padding(innerPadding),
                    enterTransition = { IlhamNavMotion.enterTab },
                    exitTransition = { IlhamNavMotion.exitTab }
                ) {
                    composable(IlhamRoute.Home.route) {
                        HomeScreen(
                            isArabic = uiLanguage == "ar",
                            prefs = prefs,
                            methodId = methodId,
                            cityId = cityId,
                            hanafiAsr = hanafiAsr,
                            minuteOffset = minuteOffset,
                            onNavigate = { target -> navigateToTab(target) }
                        )
                    }
                    composable(IlhamRoute.Quran.route) {
                        QuranScreen(
                            isArabic = uiLanguage == "ar",
                            prefs = prefs,
                            reciterId = reciterId
                        )
                    }
                    composable(IlhamRoute.Hadith.route) {
                        HadithFiqhScreen(isArabic = uiLanguage == "ar")
                    }
                    composable(IlhamRoute.Azkar.route) {
                        AzkarScreen(
                            isArabic = uiLanguage == "ar",
                            prefs = prefs
                        )
                    }
                    composable(IlhamRoute.More.route) {
                        IlhamMoreHubScreen(
                            isArabic = uiLanguage == "ar",
                            cityId = cityId,
                            onNavigate = { target -> navigateToTab(target) }
                        )
                    }
                    composable(
                        route = "challenges",
                        enterTransition = { IlhamNavMotion.enterSubScreen },
                        exitTransition = { IlhamNavMotion.exitSubScreen },
                        popEnterTransition = { IlhamNavMotion.popEnterSubScreen },
                        popExitTransition = { IlhamNavMotion.popExitSubScreen }
                    ) {
                        SmartChallengesScreen(
                            isArabic = uiLanguage == "ar",
                            prefs = prefs,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = "prayer_guide",
                        enterTransition = { IlhamNavMotion.enterSubScreen },
                        exitTransition = { IlhamNavMotion.exitSubScreen },
                        popEnterTransition = { IlhamNavMotion.popEnterSubScreen },
                        popExitTransition = { IlhamNavMotion.popExitSubScreen }
                    ) {
                        PrayerGuideScreen(isArabic = uiLanguage == "ar")
                    }
                    composable(
                        route = "settings",
                        enterTransition = { IlhamNavMotion.enterSubScreen },
                        exitTransition = { IlhamNavMotion.exitSubScreen },
                        popEnterTransition = { IlhamNavMotion.popEnterSubScreen },
                        popExitTransition = { IlhamNavMotion.popExitSubScreen }
                    ) {
                        SettingsScreen(
                            isArabic = uiLanguage == "ar",
                            darkTheme = darkTheme,
                            methodId = methodId,
                            cityId = cityId,
                            reciterId = reciterId,
                            hanafiAsr = hanafiAsr,
                            minuteOffset = minuteOffset,
                            onToggleLanguage = {
                                val next = if (uiLanguage == "ar") "en" else "ar"
                                uiLanguage = next
                                prefs.uiLanguage = next
                            },
                            onToggleTheme = {
                                val next = !darkTheme
                                darkTheme = next
                                prefs.darkTheme = next
                            },
                            onToggleHanafiAsr = {
                                val next = !hanafiAsr
                                hanafiAsr = next
                                prefs.hanafiAsr = next
                                AdhanScheduler.scheduleAllUpcoming(context)
                            },
                            onMinuteOffsetChanged = { next ->
                                minuteOffset = next
                                prefs.prayerMinuteOffset = next
                                AdhanScheduler.scheduleAllUpcoming(context)
                            },
                            onMethodChanged = { next ->
                                methodId = next
                                prefs.calculationMethodId = next
                                AdhanScheduler.scheduleAllUpcoming(context)
                            },
                            onCityChanged = { next ->
                                cityId = next
                                prefs.cityId = next
                                AdhanScheduler.scheduleAllUpcoming(context)
                            },
                            onReciterChanged = { next ->
                                reciterId = next
                                prefs.reciterId = next
                            },
                            selectedLanguageCode = uiLanguage,
                            onLanguageSelected = { code ->
                                uiLanguage = code
                                prefs.uiLanguage = code
                            },
                            onOpenPrayerGuide = { navigateToTab("prayer_guide") }
                        )
                    }
                }
            }

            availableUpdate?.let { update ->
                IlhamUpdatePromptDialog(
                    updateInfo = update,
                    isArabic = uiLanguage == "ar",
                    onApproveDownload = {
                        availableUpdate = null
                        InAppUpdateManager.openDownloadUrl(context, update.downloadUrl)
                    },
                    onDismissLater = {
                        InAppUpdateManager.dismissVersion(context, update.latestVersion)
                        availableUpdate = null
                    }
                )
            }

            IlhamSplashOverlay(
                visible = showSplash,
                onFinished = { showSplash = false }
            )
        }
    }
}
