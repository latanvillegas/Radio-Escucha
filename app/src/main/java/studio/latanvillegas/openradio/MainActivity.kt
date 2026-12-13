package studio.latanvillegas.openradio

import studio.latanvillegas.openradio.data.LanguagePacks
import studio.latanvillegas.openradio.ui.LocalLanguagePack
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import studio.latanvillegas.openradio.data.AppUpdateCoordinator
import studio.latanvillegas.openradio.ui.LocalAppUpdates
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import studio.latanvillegas.openradio.data.allowImages
import androidx.compose.runtime.remember


import androidx.compose.runtime.SideEffect

import android.content.Context
import studio.latanvillegas.openradio.data.AppLanguagePreferences

import androidx.compose.runtime.CompositionLocalProvider
import studio.latanvillegas.openradio.ui.components.LocalStationAnimationsEnabled

import android.os.Build
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import studio.latanvillegas.openradio.data.RadioDatabase
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.ui.RadioApp
import studio.latanvillegas.openradio.ui.RadioViewModel
import studio.latanvillegas.openradio.ui.RadioViewModelFactory
import studio.latanvillegas.openradio.ui.SettingsScreen
import studio.latanvillegas.openradio.ui.SettingsViewModel
import studio.latanvillegas.openradio.ui.SettingsViewModelFactory
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguagePreferences.localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLanguagePreferences.migrateLegacySelection(this)
        
        // Support edge-to-edge status & nav bar coloring natively
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        
        // Request Notification permission on Android 13+ (API 33) to prevent Foreground Service crashes
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        
        // Keep status bar and navigation bar visible with edge-to-edge transparency
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        
        // Instantiate SQLite persistence using singletons or standard builder patterns
        val database = RadioDatabase.getDatabase(applicationContext)
        val repository = RadioRepository(database.radioDao(), database.playbackHistoryDao())
        val radioFactory = RadioViewModelFactory(application, repository)
        val settingsFactory = SettingsViewModelFactory(application, repository)
        
        setContent {
            LaunchedEffect(Unit) { withContext(Dispatchers.IO) { LanguagePacks.initialize(applicationContext) } }
            val packs by LanguagePacks.state.collectAsStateWithLifecycle()
            val nativeDirection = LocalLayoutDirection.current
            val direction = packs.active?.let { if (it.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr } ?: nativeDirection
            val settingsViewModel: SettingsViewModel = viewModel(factory = settingsFactory)
            val advanced by settingsViewModel.advancedSettings.collectAsStateWithLifecycle()
            val radioViewModel: RadioViewModel = viewModel(factory = radioFactory)
            val updates = remember { AppUpdateCoordinator(applicationContext) }
            DisposableEffect(radioViewModel) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> radioViewModel.setAppVisible(true)
                        Lifecycle.Event.ON_STOP -> if (!isChangingConfigurations) radioViewModel.setAppVisible(false)
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }
            LaunchedEffect(updates) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { updates.whileVisible() }
            }
            val network by radioViewModel.networkDetails.collectAsStateWithLifecycle()
            val allowImages = remember(advanced, network) { advanced.allowImages(this@MainActivity) }
            val appTheme by settingsViewModel.appTheme.collectAsStateWithLifecycle()
            val appFontSize by settingsViewModel.appFontSize.collectAsStateWithLifecycle()
            val appIconSize by settingsViewModel.appIconSize.collectAsStateWithLifecycle()
            val stationAnimationsEnabled by settingsViewModel.stationAnimationsEnabled.collectAsStateWithLifecycle()
            
            SideEffect {
                windowInsetsController.isAppearanceLightStatusBars = appTheme.isLight
                windowInsetsController.isAppearanceLightNavigationBars = appTheme.isLight
            }

            CompositionLocalProvider(LocalLanguagePack provides packs.active, LocalLayoutDirection provides direction,
                LocalAppUpdates provides updates) {
                MyApplicationTheme(
                    appTheme = appTheme,
                    appFontSize = appFontSize,
                    appIconSize = appIconSize,
                    advanced = advanced,
                    allowImageDownloads = allowImages
                ) {
                    val navController = rememberNavController()
                
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            CompositionLocalProvider(LocalStationAnimationsEnabled provides stationAnimationsEnabled) {
                                RadioApp(
                                    viewModel = radioViewModel,
                                    onNavigateToSettings = { navController.navigate("settings") }
                                )
                            }
                        }
                        composable("settings") {
                            SettingsScreen(
                                viewModel = settingsViewModel,
                                radioViewModel = radioViewModel,
                                onBack = { navController.popBackStack() },
                                currentLanguage = AppLanguagePreferences.current(this@MainActivity),
                                onLanguageChange = { language ->
                                    if (AppLanguagePreferences.set(this@MainActivity, language)) recreate()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun Greeting(name: String, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    androidx.compose.material3.Text(text = "Hello $name!", modifier = modifier)
}

