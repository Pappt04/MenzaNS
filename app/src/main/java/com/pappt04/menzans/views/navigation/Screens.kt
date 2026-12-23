package com.pappt04.menzans.views.navigation

sealed class Screen(
    val route: String,
) {
    data object DashboardScreen : Screen("DashboardScreen")

    data object StatisticsScreen : Screen("StatisticsScreen")

    data object MenuScreen : Screen("MenuScreen")

    data object CardScreen : Screen("CardScreen")

    data object SettingsScreen : Screen("SettingsScreen")
}
