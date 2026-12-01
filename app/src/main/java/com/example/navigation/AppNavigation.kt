package com.example.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.i18n.LocalStrings
import com.example.presentation.MainViewModel
import com.example.presentation.calendar.HijriCalendarScreen
import com.example.presentation.components.CityPickerSheet
import com.example.presentation.dhikr.DhikrScreen
import com.example.presentation.dhikr.DhikrViewModel
import com.example.presentation.home.HomeDashboardScreen
import com.example.presentation.qibla.QiblaScreen
import com.example.presentation.quran.QuranScreen
import com.example.presentation.quran.QuranViewModel
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.settings.WidgetsPreviewScreen
import com.example.widgets.WidgetDestinations
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable object PrayerRoute
@Serializable object QiblaRoute
@Serializable object QuranRoute
@Serializable object DhikrRoute
@Serializable object SettingsRoute
@Serializable object CalendarRoute
@Serializable object WidgetsPreviewRoute

@Composable
fun AppNavigation(
    mainViewModel: MainViewModel,
    quranViewModel: QuranViewModel,
    dhikrViewModel: DhikrViewModel,
    widgetDestination: String? = null,
    widgetRequestNonce: Int = 0
) {
    val strings = LocalStrings.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isQuranReaderActive by remember(quranViewModel) {
        quranViewModel.uiState
            .map { it.selectedSurahNumber != null || it.selectedMushafPage != null }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    var showCityPicker by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            mainViewModel.detectGpsLocation()
        }
    }

    val navItems = remember(strings) {
        listOf(
            SliderNavItem(PrayerRoute, strings.navPrayer, Icons.Filled.Mosque, Icons.Outlined.Mosque, "nav_prayer"),
            SliderNavItem(QiblaRoute, strings.navQibla, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_qibla"),
            SliderNavItem(QuranRoute, strings.navQuran, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_quran"),
            SliderNavItem(DhikrRoute, strings.navDhikr, Icons.Filled.RadioButtonChecked, Icons.Outlined.RadioButtonChecked, "nav_dhikr"),
            SliderNavItem(SettingsRoute, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    // Reading-first: hide the app bottom bar / rail while the mushaf reader is open so the
    // page owns the whole screen; leaving the reader (back) restores navigation.
    val isQuranReaderOpen = currentDest?.hasRoute<QuranRoute>() == true && isQuranReaderActive
    val isFullScreenSubRoute = currentDest?.hasRoute<CalendarRoute>() == true ||
        currentDest?.hasRoute<WidgetsPreviewRoute>() == true ||
        isQuranReaderOpen
    val selectedIndex = navItems.indexOfFirst { currentDest?.hasRoute(it.route::class) == true }
        .let { if (it >= 0) it else 0 }

    fun navigateTopLevel(route: Any) {
        if (currentDest?.hasRoute(route::class) == true) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    var handledWidgetNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(widgetDestination, widgetRequestNonce, currentDest) {
        if (currentDest != null && widgetRequestNonce > handledWidgetNonce && !widgetDestination.isNullOrBlank()) {
            handledWidgetNonce = widgetRequestNonce
            when (widgetDestination) {
                WidgetDestinations.QIBLA -> navigateTopLevel(QiblaRoute)
                WidgetDestinations.PRAYER -> navigateTopLevel(PrayerRoute)
                WidgetDestinations.CALENDAR -> {
                    navController.navigate(CalendarRoute) {
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !isFullScreenSubRoute) {
                    ExpressiveSliderBottomBar(
                        items = navItems,
                        selectedIndex = selectedIndex,
                        onSelectIndex = { idx ->
                            if (idx != selectedIndex) {
                                navItems.getOrNull(idx)?.let { navigateTopLevel(it.route) }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isFullScreenSubRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { if (!selected) navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = PrayerRoute,
                    enterTransition = {
                        val fromOrder = tabOrderFor(initialState.destination)
                        val toOrder = tabOrderFor(targetState.destination)
                        val dir = if (toOrder >= fromOrder) 1 else -1
                        slideInHorizontally(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> (dir * fullWidth) / 14 }
                        ) + fadeIn(animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        val fromOrder = tabOrderFor(initialState.destination)
                        val toOrder = tabOrderFor(targetState.destination)
                        val dir = if (toOrder >= fromOrder) 1 else -1
                        slideOutHorizontally(
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> (-dir * fullWidth) / 18 }
                        ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing))
                    },
                    popEnterTransition = {
                        slideInHorizontally(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> -fullWidth / 14 }
                        ) + fadeIn(animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> fullWidth / 12 }
                        ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    composable<PrayerRoute> {
                        val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                        HomeDashboardScreen(
                            uiState = mainUiState,
                            onOpenCityPicker = { showCityPicker = true },
                            onRequestGps = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            onTogglePrayerDone = { mainViewModel.togglePrayerCompleted(it) },
                            onOpenCalendar = { navController.navigate(CalendarRoute) }
                        )
                    }
                    composable<QiblaRoute> {
                        val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                        val compassState by mainViewModel.compassState.collectAsStateWithLifecycle()
                        QiblaScreen(
                            uiState = mainUiState,
                            compassState = compassState
                        )
                    }
                    composable<QuranRoute> {
                        val quranUiState by quranViewModel.uiState.collectAsStateWithLifecycle()
                        QuranScreen(
                            uiState = quranUiState,
                            viewModel = quranViewModel
                        )
                    }
                    composable<DhikrRoute> {
                        val dhikrUiState by dhikrViewModel.uiState.collectAsStateWithLifecycle()
                        DhikrScreen(
                            uiState = dhikrUiState,
                            viewModel = dhikrViewModel
                        )
                    }
                    composable<SettingsRoute> {
                        val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                        val compassState by mainViewModel.compassState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            uiState = mainUiState,
                            viewModel = mainViewModel,
                            compassState = compassState,
                            onOpenCityPicker = { showCityPicker = true },
                            onOpenWidgets = {
                                navController.navigate(WidgetsPreviewRoute) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable<WidgetsPreviewRoute> {
                        val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                        WidgetsPreviewScreen(
                            uiState = mainUiState,
                            viewModel = mainViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<CalendarRoute> {
                        val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
                        HijriCalendarScreen(
                            uiState = mainUiState,
                            onCalculateDayPrayers = { mainViewModel.calculateDayPrayers(it) },
                            onCalculateMonthPrayers = { y, m -> mainViewModel.calculateMonthPrayers(y, m) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        val isDetectingGps by mainViewModel.isDetectingGpsState.collectAsStateWithLifecycle()
        val gpsError by mainViewModel.gpsMessageState.collectAsStateWithLifecycle()
        CityPickerSheet(
            isDetectingGps = isDetectingGps,
            gpsError = gpsError,
            onDetectGps = {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onSelectCity = { city ->
                mainViewModel.clearGpsMessage()
                mainViewModel.selectCity(city)
            },
            onDismiss = {
                mainViewModel.clearGpsMessage()
                showCityPicker = false
            }
        )
    }
}

private fun tabOrderFor(destination: NavDestination): Int = when {
    destination.hasRoute<PrayerRoute>() -> 0
    destination.hasRoute<QiblaRoute>() -> 1
    destination.hasRoute<QuranRoute>() -> 2
    destination.hasRoute<DhikrRoute>() -> 3
    destination.hasRoute<SettingsRoute>() -> 4
    else -> 5
}
