package com.pappt04.menzans.data.consts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestaurantMenu
import com.pappt04.menzans.R
import com.pappt04.menzans.models.NavigationItem
import com.pappt04.menzans.models.Uitext
import com.pappt04.menzans.views.navigation.Screen

object NavigationConstants {
    val navItems =
        listOf(
            NavigationItem(
                title = Uitext.StringResource(R.string.dashboard),
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                route = Screen.DashboardScreen.route,
            ),
            NavigationItem(
                title = Uitext.StringResource(R.string.menu_description),
                selectedIcon = Icons.Filled.RestaurantMenu,
                unselectedIcon = Icons.Outlined.RestaurantMenu,
                route = Screen.MenuScreen.route,
            ),
            NavigationItem(
                title = Uitext.StringResource(R.string.statistics),
                selectedIcon = Icons.Filled.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                route = Screen.StatisticsScreen.route,
            ),
            NavigationItem(
                title = Uitext.StringResource(R.string.card),
                selectedIcon = Icons.Filled.CreditCard,
                unselectedIcon = Icons.Outlined.CreditCard,
                route = Screen.CardScreen.route,
            ),
        )
}
