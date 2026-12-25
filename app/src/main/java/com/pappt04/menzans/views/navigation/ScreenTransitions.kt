package com.pappt04.menzans.views.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import com.pappt04.menzans.data.consts.NavigationConstants

private typealias Change = AnimatedContentTransitionScope<NavBackStackEntry>

/** Starts fast and settles slowly, like Material's emphasized motion. */
internal val screenMotion = tween<IntOffset>(400, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))

private val NavBackStackEntry.isSettings get() = destination.route == Screen.SettingsScreen.route

private fun tab(entry: NavBackStackEntry) = NavigationConstants.navItems.indexOfFirst { it.route == entry.destination.route }

/** 1 when the new tab is to the right of the old one in the bottom bar, otherwise -1. */
private fun Change.direction() = if (tab(targetState) > tab(initialState)) 1 else -1

/** Tabs lie side by side. Settings comes up from below, and the screen under it moves along a little. */
internal fun Change.screenEnter(): EnterTransition = when {
    targetState.isSettings -> slideInVertically(screenMotion) { it }
    initialState.isSettings -> slideInVertically(screenMotion) { -it / 6 }
    else -> direction().let { side -> slideInHorizontally(screenMotion) { it * side } }
}

internal fun Change.screenExit(): ExitTransition = when {
    targetState.isSettings -> slideOutVertically(screenMotion) { -it / 6 }
    initialState.isSettings -> slideOutVertically(screenMotion) { it }
    else -> direction().let { side -> slideOutHorizontally(screenMotion) { -it * side } }
}
