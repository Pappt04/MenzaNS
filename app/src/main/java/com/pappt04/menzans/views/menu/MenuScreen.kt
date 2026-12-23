package com.pappt04.menzans.views.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.models.DayMenu
import com.pappt04.menzans.models.MealPeriod
import com.pappt04.menzans.models.formatMinute
import com.pappt04.menzans.models.isActive
import com.pappt04.menzans.models.itemsFrom
import com.pappt04.menzans.ui.theme.LocalFieldColors
import com.pappt04.menzans.viewmodels.MenuViewModel
import com.pappt04.menzans.views.common.FieldScreen
import com.pappt04.menzans.views.common.HeaderTitle
import com.pappt04.menzans.views.common.SettingsButton
import com.pappt04.menzans.views.common.appLocale
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private const val DAYS_SHOWN = 7
private val menuDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")

private fun parseDate(key: String): LocalDate? = runCatching { LocalDate.parse(key, menuDate) }.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    padding: PaddingValues,
    onSettings: () -> Unit,
    viewModel: MenuViewModel = koinViewModel(),
) {
    val week by viewModel.weekMenu.collectAsState()
    val selected by viewModel.selectedDate.collectAsState()
    val isLoading by viewModel.weekLoading.collectAsState()
    val error by viewModel.weekError.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.fetchWeekMenu() }

    PullToRefreshBox(isRefreshing = isLoading, onRefresh = viewModel::refreshWeekMenu) {
        MenuContent(week.orEmpty(), selected, error?.asString(context), isLoading, padding, onSettings, viewModel::selectDate)
    }
}

@Composable
internal fun MenuContent(
    week: Map<String, DayMenu>,
    selected: String?,
    error: String?,
    isLoading: Boolean,
    padding: PaddingValues,
    onSettings: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val dates = remember(week) { week.keys.sortedWith(MenuViewModel.dateKeyComparator) }
    val date = selected?.let(::parseDate)
    val dayRow = rememberLazyListState()

    // The canteen publishes up to half a month, so start with the selected day in the middle.
    LaunchedEffect(dates, selected == null) {
        val index = dates.indexOf(selected)
        if (index >= 0) dayRow.scrollToItem((index - DAYS_SHOWN / 2).coerceAtLeast(0))
    }

    FieldScreen(
        padding = padding,
        header = {
            HeaderTitle(stringResource(R.string.menu_description))
            SettingsButton(onSettings)
        },
        field = {
            val locale = appLocale()
            Text(
                (date ?: LocalDate.now()).dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    .replaceFirstChar { it.titlecase(locale) },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            LazyRow(Modifier.fillMaxWidth().padding(top = 14.dp), dayRow) {
                items(dates) { key -> Day(key, key == selected, Modifier.fillParentMaxWidth(1f / DAYS_SHOWN)) { onSelect(key) } }
            }
        },
    ) {
        val menu = week[selected]
        when {
            error != null -> Text(error, color = MaterialTheme.colorScheme.error)
            menu != null -> MealPeriod.entries.forEachIndexed { i, period ->
                if (i > 0) HorizontalDivider()
                Meal(period, period.itemsFrom(menu), isNow = date == LocalDate.now() && period.isActive())
            }
            !isLoading -> Text(
                stringResource(R.string.menu_day_unavailable),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Day(key: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalFieldColors.current
    val date = parseDate(key)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) colors.content else Color.Transparent,
        contentColor = if (isSelected) colors.background else colors.content,
        modifier = modifier.selectable(isSelected, role = Role.Tab, onClick = onClick),
    ) {
        Column(
            Modifier.heightIn(min = 62.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                date?.dayOfWeek?.getDisplayName(TextStyle.SHORT_STANDALONE, appLocale()) ?: key,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
            if (date != null) {
                Text("${date.dayOfMonth}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Meal(period: MealPeriod, items: List<String>, isNow: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(period.icon, null, Modifier.size(22.dp), tint = if (isNow) colors.primary else colors.onSurfaceVariant)
            Text(stringResource(period.labelRes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (isNow) {
                Surface(shape = MaterialTheme.shapes.small, color = colors.primaryContainer) {
                    Text(
                        stringResource(R.string.now_badge),
                        color = colors.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                "${formatMinute(period.minuteStart())}–${formatMinute(period.minuteEnd())}",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
        items.ifEmpty { listOf(stringResource(R.string.no_meal_data)) }.forEach { Text(it, color = colors.onSurfaceVariant) }
    }
}
