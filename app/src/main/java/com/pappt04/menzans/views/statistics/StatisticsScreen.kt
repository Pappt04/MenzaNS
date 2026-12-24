package com.pappt04.menzans.views.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.data.consts.MealSample
import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.models.EatingStatisticsData
import com.pappt04.menzans.ui.theme.LocalFieldColors
import com.pappt04.menzans.viewmodels.StatisticsViewModel
import com.pappt04.menzans.views.common.FieldScreen
import com.pappt04.menzans.views.common.SettingsButton
import com.pappt04.menzans.views.common.appLocale
import com.pappt04.menzans.views.common.bigNumber
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

private val MEALS = listOf(R.string.breakfast, R.string.lunch, R.string.dinner)

@Composable
fun StatisticsScreen(
    padding: PaddingValues,
    canScan: Boolean,
    onSettings: () -> Unit,
    viewModel: StatisticsViewModel = koinViewModel(),
) {
    var month by rememberSaveable { mutableStateOf(YearMonth.now()) }
    val meals by viewModel.statistics.collectAsState()
    val previous by viewModel.previousMonth.collectAsState()
    val onBudget by viewModel.onBudgetPricing.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(month) { viewModel.loadStatistics(month) }

    StatisticsContent(month, meals, previous, onBudget, isLoading, padding, onSettings, onMonth = { month = it }) {
        CalendarMonthView(month, meals, canAdd = !canScan, viewModel)
    }
}

@Composable
internal fun StatisticsContent(
    month: YearMonth,
    meals: List<EatingStatisticsData>,
    previous: List<EatingStatisticsData>,
    onBudget: Boolean,
    isLoading: Boolean,
    padding: PaddingValues,
    onSettings: () -> Unit,
    onMonth: (YearMonth) -> Unit,
    calendar: @Composable () -> Unit,
) {
    val totals = remember(meals) { countPerMeal(meals) }
    val spent = MealSample.getMeals(onBudget).zip(totals) { meal, count -> meal.price * count }.sum()

    FieldScreen(
        padding = padding,
        header = {
            MonthPicker(month, onMonth)
            Spacer(Modifier.weight(1f))
            SettingsButton(onSettings)
        },
        field = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${totals.sum()}", style = bigNumber(84.dp), modifier = Modifier.alignByBaseline())
                Text(
                    stringResource(R.string.meals),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Text(
                stringResource(R.string.rsd_spent, NumberFormat.getIntegerInstance(appLocale()).format(spent)),
                color = LocalFieldColors.current.muted,
                style = MaterialTheme.typography.titleMedium,
            )
        },
    ) {
        val scheme = MaterialTheme.colorScheme
        val colors = listOf(scheme.tertiaryContainer, scheme.primary, scheme.onSurface)
        if (meals.isNotEmpty()) {
            Text(stringResource(R.string.meals_by_week), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            WeeksChart(remember(month, meals) { mealsByWeek(month, meals) }, colors)
            Column {
                MEALS.forEachIndexed { i, label ->
                    HorizontalDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        Arrangement.spacedBy(12.dp),
                        Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).background(colors[i], CircleShape))
                        Text(stringResource(label), Modifier.weight(1f))
                        usualTime(meals, i)?.let {
                            Text(stringResource(R.string.usually_at, "$it"), color = scheme.onSurfaceVariant)
                        }
                        Text("${totals[i]}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Habits(month, meals, previous, saved = if (onBudget) savedOnBudget(totals) else null)
        } else if (!isLoading) {
            Text(stringResource(R.string.no_meals), color = scheme.onSurfaceVariant)
        }
        calendar()
    }
}

@Composable
private fun Habits(month: YearMonth, meals: List<EatingStatisticsData>, previous: List<EatingStatisticsData>, saved: Int?) {
    val locale = appLocale()

    @Composable
    fun Stat(label: Int, value: String) {
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Text(stringResource(label), Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }

    Text(stringResource(R.string.your_habits), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Column {
        changeFrom(previous, meals, month)?.let {
            Stat(R.string.stat_change, if (it == 0) "0" else "%+d".format(locale, it))
        }
        Stat(R.string.stat_days, "${meals.distinctBy { it.date }.size}")
        usualVisitMinutes(meals)?.let { Stat(R.string.stat_visit, "$it ${stringResource(R.string.min_unit)}") }
        favoriteWeekday(meals)?.let {
            Stat(R.string.stat_weekday, it.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { c -> c.titlecase(locale) })
        }
        saved?.let {
            Stat(R.string.stat_saved, "${NumberFormat.getIntegerInstance(locale).format(it)} ${stringResource(R.string.rsd)}")
        }
    }
}

@Composable
private fun MonthPicker(selected: YearMonth, onSelect: (YearMonth) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val locale = appLocale()
    fun name(month: Month) = month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }
    val color = LocalFieldColors.current.muted
    Box {
        TextButton({ open = true }, contentPadding = PaddingValues(0.dp)) {
            Text(name(selected.month), color = color, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Outlined.ArrowDropDown, null, tint = color)
        }
        DropdownMenu(open, { open = false }) {
            // The statistics cover the last twelve months.
            (0L..11L).map(YearMonth.now()::minusMonths).forEach { month ->
                DropdownMenuItem(
                    text = { Text("${name(month.month)} ${month.year}") },
                    onClick = {
                        onSelect(month)
                        open = false
                    },
                )
            }
        }
    }
}

/** A stacked column per calendar week: breakfast at the bottom, dinner on top. */
@Composable
private fun WeeksChart(weeks: List<Week>, colors: List<Color>) {
    val unit = 180.dp / (weeks.maxOf { it.meals.sum() }).coerceAtLeast(10)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.Bottom) {
        weeks.forEach { week ->
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {},
                Arrangement.spacedBy(3.dp),
                Alignment.CenterHorizontally,
            ) {
                Text("${week.meals.sum()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                for (meal in 2 downTo 0) {
                    if (week.meals[meal] == 0) continue
                    Box(Modifier.fillMaxWidth().height(unit * week.meals[meal]).background(colors[meal], RoundedCornerShape(5.dp)))
                }
                Text(
                    if (week.first == week.last) "${week.first}" else "${week.first}–${week.last}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** Days [first] to [last] of a month, and how many breakfasts, lunches and dinners were eaten in them. */
internal data class Week(val first: Int, val last: Int, val meals: List<Int>)

private val mealIndex by lazy { MealSampleBudget.withIndex().associate { (i, meal) -> meal.name to i } }

internal fun countPerMeal(meals: List<EatingStatisticsData>): List<Int> {
    val counts = IntArray(3)
    meals.forEach { meal -> mealIndex[meal.tokentype]?.let { counts[it]++ } }
    return counts.asList()
}

/** Weeks run Monday to Sunday and are cut off at the ends of the month. */
internal fun mealsByWeek(month: YearMonth, meals: List<EatingStatisticsData>): List<Week> =
    (1..month.lengthOfMonth())
        .groupBy { day -> (day + month.atDay(1).dayOfWeek.value - 2) / 7 }
        .values
        .map { days ->
            Week(days.first(), days.last(), countPerMeal(meals.filter { YearMonth.from(it.date) == month && it.date.dayOfMonth in days }))
        }
