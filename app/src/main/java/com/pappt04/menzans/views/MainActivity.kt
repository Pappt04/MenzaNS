package com.pappt04.menzans.views

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.pappt04.menzacard.MenzaCardReader
import com.pappt04.menzans.views.navigation.MenzaScaffold
import com.pappt04.menzans.data.consts.PermissionData
import com.pappt04.menzans.geolocation.GeofenceManager
import com.pappt04.menzans.notifications.createChannel
import com.pappt04.menzans.repository.SettingsRepository
import com.pappt04.menzans.ui.theme.MenzaNSTheme
import com.pappt04.menzans.viewmodels.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {
    private val FOREGROUND_PERMISSIONS = 1010
    private val BACKGROUND_LOCATION_PERMISSION = 1011

    private val mainViewModel: MainViewModel by viewModel()
    private val cardReader: MenzaCardReader by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val geofenceManager: GeofenceManager by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // The coloured field sits behind the status bar in both themes, so its icons stay light.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))

        mainViewModel.initialize()
        val splashStartTime = SystemClock.elapsedRealtime()
        splashScreen.setKeepOnScreenCondition {
            !mainViewModel.uiState.value.isLoaded ||
              SystemClock.elapsedRealtime() - splashStartTime < 500L
        }

        lifecycleScope.launch {
            // Also runs after a permission dialog or the system settings, where location may have been granted.
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                settingsRepository.getSettings()
                    .distinctUntilChangedBy { it.geofenceEnabled to it.geofenceRadius }
                    .collect { geofenceManager.sync() }
            }
        }

        setContent {
            val context = LocalContext.current
            val state by mainViewModel.uiState.collectAsState()

            // Request permissions only after the tutorial/walkthrough is complete.
            // On first launch, WelcomeScreen handles permissions via its own launcher.
            LaunchedEffect(state.isLoaded, state.isFirstWelcome) {
                if (state.isLoaded && !state.isFirstWelcome) {
                    requestAllPermissions()
                }
            }

            SideEffect {
                // The theme is chosen in the app, so it can differ from the system's.
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !state.darkTheme
            }

            MenzaNSTheme(darkTheme = state.darkTheme, dynamicColor = state.materialYouTheme) {
                createChannel(context)

                if (state.isLoaded) {
                    MenzaScaffold(mainViewModel)
                } else {
                    // Splash screen API keeps the system splash visible until isLoaded is true
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cardReader.enable(this)
    }

    override fun onPause() {
        cardReader.disable(this)
        super.onPause()
    }

    private fun requestAllPermissions() {
        // One request, because Android drops a second one while the first is open. On Android 11+
        // ACCESS_BACKGROUND_LOCATION must come separately, after the user has granted foreground location.
        ActivityCompat.requestPermissions(
            this,
            (PermissionData.permissionsNeeded - Manifest.permission.ACCESS_BACKGROUND_LOCATION).toTypedArray(),
            FOREGROUND_PERMISSIONS,
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == FOREGROUND_PERMISSIONS &&
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                BACKGROUND_LOCATION_PERMISSION,
            )
        }
    }
}
