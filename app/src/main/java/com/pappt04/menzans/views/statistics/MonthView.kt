package com.pappt04.menzans.views.statistics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pappt04.menzans.data.consts.CalendarData.mealNames
import java.time.LocalDate
import java.time.YearMonth

import androidx.compose.ui.res.stringResource
import com.pappt04.menzans.models.EatingStatisticsData
import com.pappt04.menzans.R
import com.pappt04.menzans.data.consts.MealSample.MealSampleBudget
import com.pappt04.menzans.geolocation.findEngMeal
import com.pappt04.menzans.viewmodels.StatisticsViewModel
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import com.pappt04.menzans.views.common.appLocale

@Composable
fun CalendarMonthView(
    yearMonth: YearMonth,
    data: List<EatingStatisticsData>,
    canAdd: Boolean,
    viewModel: StatisticsViewModel
) {
    val monthName = yearMonth.month.name
    val startOfMonth = yearMonth.atDay(1)
    val totalDays = yearMonth.lengthOfMonth()
    val startDayOfWeekIndex = startOfMonth.dayOfWeek.value - 1
    val today = LocalDate.now()

    // Get localized names for days of the week
    val locale = appLocale()
    val daysOfWeek = remember(locale) {
        DayOfWeek.entries.map { dayOfWeek ->
            dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
        }
    }

    // Generate the list of days
    val days = (1..totalDays).map { day -> yearMonth.atDay(day) }

    val selectedDay = remember(yearMonth) {
        mutableStateOf(if (YearMonth.from(today) == yearMonth) today else startOfMonth)
    }

    val showDialog = remember { mutableStateOf(false) }
    val eatenOn = remember(data) { data.mapTo(HashSet()) { it.date } }

    Column {
        HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Day Headers using localized day names
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Absolute.SpaceEvenly
            ) {
                daysOfWeek.forEach { day ->
                    Text(
                        text = day,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                }
            }

            // Calendar Days
            val calendarRows = mutableListOf<List<LocalDate?>>()
            val tempRow = mutableListOf<LocalDate?>()

            // Fill the initial gap days
            repeat(startDayOfWeekIndex) {
                tempRow.add(null)
            }

            // Fill calendar with actual days
            for (day in days) {
                if (tempRow.size == 7) {
                    calendarRows.add(tempRow.toList())
                    tempRow.clear()
                }
                tempRow.add(day)
            }
            // Add the last row
            if (tempRow.isNotEmpty()) {
                while (tempRow.size < 7) {
                    tempRow.add(null) // Fill remaining days with nulls
                }
                calendarRows.add(tempRow)
            }

            // Display rows
            calendarRows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    week.forEach { day ->
                        if (day != null) {
                            val isToday = day == today
                            val isSelected = day == selectedDay.value
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable { selectedDay.value = day },
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else if (isToday || day in eatenOn) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            selectedDay.value.dayOfMonth != 0,
            modifier =
            Modifier.run {
                animateContentSize(
                    animationSpec =
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        ) {
            Column {
                HorizontalDivider(modifier = Modifier.padding(10.dp))

                ConsumedMealsDay(monthName, selectedDay, data, viewModel)

                if (canAdd) Button(
                    onClick = { showDialog.value = true },
                    modifier =
                    Modifier
                        .padding(10.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(),
                ) { Text(stringResource(R.string.add_meal)) }
                if (showDialog.value)
                    AddMealDialog(
                        onDismissRequest = { showDialog.value = false },
                        context = LocalContext.current,
                        selectedDay,
                        viewModel,
                        monthName
                    )
            }
        }
    }
}


@Composable
fun ConsumedMealsDay(
    monthName: String,
    day: MutableState<LocalDate>,
    data: List<EatingStatisticsData>,
    viewModel: StatisticsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp)
    ) {
        Text(
            text = day.value.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(appLocale())),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .fillMaxWidth()
        )
        for (d in data) {
            if (d.date == day.value)
                MealView(d, viewModel, monthName)
        }
    }
}

@Composable
fun MealView(
    mealEvent: EatingStatisticsData,
    viewModel: StatisticsViewModel,
    monthName: String
) {
    val scope = rememberCoroutineScope()

    var i = 0
    for (e in mealNames) {
        if (findEngMeal(mealEvent.tokentype) == e)
            break
        i++
    }

    val str = "${mealEvent.timeentered}-${mealEvent.timeexited} \t ${
        MealSampleBudget[i].name.asString(
            LocalContext.current
        )
    }"

    OutlinedTextField(
        value = str,
        textStyle = LocalTextStyle.current.copy(
            textAlign = TextAlign.Center,
            fontSize = 16.sp
        ),
        suffix = {
            Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = stringResource(R.string.remove_meal),
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        scope.launch {
                            viewModel.removeMealEvent(mealEvent, monthName)
                        }
                    }
                    .padding(12.dp)
            )
        },
        onValueChange = {},
        readOnly = true,
        modifier = Modifier
            .padding(4.dp)
            .fillMaxWidth()
    )
}
