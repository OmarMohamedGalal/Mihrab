package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ProvideAppLocalization
import com.example.navigation.AppNavigation
import com.example.presentation.MainViewModel
import com.example.presentation.dhikr.DhikrViewModel
import com.example.presentation.quran.QuranViewModel
import com.example.ui.theme.MihrabTheme
import com.example.ui.theme.ThemeMode
import com.example.widgets.WidgetDestinations

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { (application as MihrabApplication).container }

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application, appContainer)
    }

    private val quranViewModel: QuranViewModel by viewModels {
        QuranViewModel.Factory(appContainer)
    }

    private val dhikrViewModel: DhikrViewModel by viewModels {
        DhikrViewModel.Factory(appContainer)
    }

    private val requestedWidgetDestination = mutableStateOf<String?>(null)
    private val widgetRequestNonce = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            mainViewModel.loadedPreferences.value == null
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
        }
        consumeWidgetIntent(intent)

        setContent {
            val loadedPrefs by mainViewModel.loadedPreferences.collectAsStateWithLifecycle()
            val prefs = loadedPrefs
            if (prefs == null) {
                Box(modifier = Modifier.fillMaxSize())
                return@setContent
            }

            val isDark = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
            }

            val widgetTarget by requestedWidgetDestination
            val requestNonce by widgetRequestNonce

            MihrabTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor,
                amoledDark = prefs.amoledDark,
                palette = prefs.palette,
                isArabic = prefs.language == AppLanguage.ARABIC
            ) {
                ProvideAppLocalization(language = prefs.language) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavigation(
                            mainViewModel = mainViewModel,
                            quranViewModel = quranViewModel,
                            dhikrViewModel = dhikrViewModel,
                            widgetDestination = widgetTarget,
                            widgetRequestNonce = requestNonce
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
    }

    private fun consumeWidgetIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(WidgetDestinations.EXTRA_WIDGET_DESTINATION)
        if (!dest.isNullOrBlank()) {
            requestedWidgetDestination.value = dest
            widgetRequestNonce.intValue += 1
        }
    }
}
