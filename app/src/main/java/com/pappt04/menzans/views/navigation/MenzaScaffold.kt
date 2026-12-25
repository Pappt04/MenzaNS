package com.pappt04.menzans.views.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pappt04.menzacard.CardScan
import com.pappt04.menzans.R
import com.pappt04.menzans.viewmodels.MainViewModel
import com.pappt04.menzans.views.card.CardScreen
import com.pappt04.menzans.views.dashboard.DashboardScreen
import com.pappt04.menzans.views.menu.MenuScreen
import com.pappt04.menzans.views.settings.SettingsScreen
import com.pappt04.menzans.views.statistics.StatisticsScreen
import com.pappt04.menzans.views.welcome.WelcomeScreen
import kotlinx.coroutines.launch
import st.misa.menzomat.card.domain.model.CardReadError
import st.misa.menzomat.card.domain.model.NfcStatus

@Composable
fun MenzaScaffold(mainViewModel: MainViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val state by mainViewModel.uiState.collectAsState()
    val nfc by mainViewModel.nfcStatus.collectAsState()
    val canScan = nfc != NfcStatus.Unavailable
    val resources = LocalResources.current

    LaunchedEffect(mainViewModel) {
        mainViewModel.cardScans.collect { scan ->
            val message = when (scan) {
                CardScan.Reading -> return@collect
                is CardScan.Read -> R.string.card_scan_done
                is CardScan.Failed -> when (scan.error) {
                    CardReadError.TagLost, is CardReadError.Communication -> R.string.card_scan_moved
                    CardReadError.NotDesfire, CardReadError.NoApplications, CardReadError.NotStudentCard -> R.string.card_scan_unknown
                }
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            launch { snackbarHostState.showSnackbar(resources.getString(message)) }
        }
    }

    if (state.isFirstWelcome) {
        WelcomeScreen(onCompleted = mainViewModel::setFirstWelcomeComplete)
        return
    }

    val openSettings = { navController.navigate(Screen.SettingsScreen.route) { launchSingleTop = true } }

    Scaffold(
        // Every screen draws behind the status bar itself.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.fillMaxWidth()) },
        bottomBar = {
            AnimatedVisibility(
                visible = route != Screen.SettingsScreen.route,
                enter = slideInVertically(screenMotion) { it },
                exit = slideOutVertically(screenMotion) { it },
            ) { MenzaBottomNavigation(navController, route) }
        },
    ) { padding ->
        // Switching tabs can count as going back too, so both ways use the same transitions.
        NavHost(
            navController,
            startDestination = Screen.DashboardScreen.route,
            enterTransition = { screenEnter() },
            exitTransition = { screenExit() },
            popEnterTransition = { screenEnter() },
            popExitTransition = { screenExit() },
        ) {
            composable(Screen.DashboardScreen.route) {
                DashboardScreen(padding, snackbarHostState, canScan, openSettings)
            }
            composable(Screen.MenuScreen.route) { MenuScreen(padding, openSettings) }
            composable(Screen.StatisticsScreen.route) { StatisticsScreen(padding, canScan, openSettings) }
            composable(Screen.CardScreen.route) { CardScreen(padding, nfc, openSettings) }
            composable(Screen.SettingsScreen.route) {
                SettingsScreen(mainViewModel, onDone = { navController.popBackStack() })
            }
        }
    }
}
