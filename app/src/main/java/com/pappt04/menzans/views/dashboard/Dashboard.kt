package com.pappt04.menzans.views.dashboard

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pappt04.menzans.R
import com.pappt04.menzans.models.DayMenu
import com.pappt04.menzans.models.MealPeriod
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.models.QueueBar
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.models.UiState
import com.pappt04.menzans.models.currentOrNextPeriod
import com.pappt04.menzans.models.formatMinute
import com.pappt04.menzans.models.indexAt
import com.pappt04.menzans.models.itemsFrom
import com.pappt04.menzans.models.nowMinutesBelgrade
import com.pappt04.menzans.models.queueBars
import com.pappt04.menzans.models.QueueLevel
import com.pappt04.menzans.models.queueLevel
import com.pappt04.menzans.models.quietFrom
import com.pappt04.menzans.notifications.sendTopUpReminder
import com.pappt04.menzans.ui.theme.FieldColors
import com.pappt04.menzans.ui.theme.LocalBusyFieldColors
import com.pappt04.menzans.ui.theme.LocalFieldColors
import com.pappt04.menzans.viewmodels.DashboardViewModel
import com.pappt04.menzans.viewmodels.MenuViewModel
import com.pappt04.menzans.viewmodels.WaitState
import com.pappt04.menzans.views.common.BigButton
import com.pappt04.menzans.views.common.FieldScreen
import com.pappt04.menzans.views.common.HeaderTitle
import com.pappt04.menzans.views.common.SettingsButton
import com.pappt04.menzans.views.common.TokenCounts
import com.pappt04.menzans.views.common.appLocale
import com.pappt04.menzans.views.common.bigNumber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

/** What the home screen needs to draw the queue and the menu. */
internal data class HomeState(
    val period: MealPeriod,
    val nowMinute: Int,
    val wait: WaitState,
    val bars: List<QueueBar>,
    /** Index of the day the forecast is for, Monday is 0. -1 until it has loaded. */
    val forecastDay: Int,
    val today: Int,
    val menu: DayMenu?,
    val menuMessage: String?,
) {
    // The canteen is closed on a day whose forecast is empty, and then the forecast is for a later day.
    val isToday = (forecastDay == -1 || forecastDay == today) && nowMinute < MealPeriod.DINNER.minuteEnd()
    val isOpen = isToday && nowMinute >= period.minuteStart()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    padding: PaddingValues,
    snackbar: SnackbarHostState,
    canScan: Boolean,
    onSettings: () -> Unit,
    viewModel: DashboardViewModel = koinViewModel(),
    menuViewModel: MenuViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val meals by viewModel.meals.collectAsState()
    val counts by viewModel.mealCounts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val wait by viewModel.wait.collectAsState()
    val graph by viewModel.graphState.collectAsState()
    val forecastDay by viewModel.forecastDay.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val menu by menuViewModel.menu.collectAsState()
    val menuLoading by menuViewModel.isLoading.collectAsState()
    val menuError by menuViewModel.error.collectAsState()

    var nowMinute by remember { mutableIntStateOf(nowMinutesBelgrade()) }
    val period = remember(nowMinute) { currentOrNextPeriod() }

    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                nowMinute = nowMinutesBelgrade()
                viewModel.fetchWait()
                delay(60_000L)
            }
        }
    }
    LaunchedEffect(period) {
        viewModel.fetchGraphData()
        menuViewModel.fetchTodayMenu()
    }
    LaunchedEffect(Unit) {
        val notifications = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        viewModel.tokenWarningEvent.collect { (meal, left) -> notifications.sendTopUpReminder(context, meal, left) }
    }

    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var reporting by rememberSaveable { mutableStateOf(false) }
    var addingBalance by rememberSaveable { mutableStateOf(false) }

    fun say(message: Int) = scope.launch {
        snackbar.currentSnackbarData?.dismiss()
        snackbar.showSnackbar(resources.getString(message))
    }
    fun useToken(meal: Int) {
        viewModel.useToken(meal)
        say(R.string.token_used)
    }

    val home = HomeState(
        period = period,
        nowMinute = nowMinute,
        wait = wait,
        bars = remember(graph, period) { (graph as? UiState.Success)?.let { queueBars(it.data, period) }.orEmpty() },
        forecastDay = forecastDay,
        today = LocalDate.now().dayOfWeek.value - 1,
        menu = menu,
        menuMessage = when {
            menuLoading -> stringResource(R.string.menu_loading)
            else -> menuError?.asString(context)
        },
    )

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            viewModel.refresh()
            menuViewModel.fetchTodayMenu()
        },
    ) {
        HomeContent(
            state = home,
            counts = counts,
            settings = settings,
            padding = padding,
            onSettings = onSettings,
            onShare = wait.minutes?.let { minutes ->
                {
                    val text = if (wait.isUsual) {
                        "Hej! Na menzu se u ovo doba obično čeka oko $minutes minuta."
                    } else {
                        "Hej! Video sam da $minutes minuta treba čekati na menzu."
                    }
                    val send = Intent(Intent.ACTION_SEND)
                        .putExtra(Intent.EXTRA_TEXT, text)
                        .setType("text/plain")
                    context.startActivity(Intent.createChooser(send, null))
                }
            },
            onReport = { reporting = true },
            onUse = ::useToken,
            onEdit = if (canScan) null else { meal -> editing = meal },
            onBalance = if (canScan) null else { -> addingBalance = true },
        )
    }

    editing?.let { meal ->
        TokenSheet(
            meal = meals[meal],
            count = counts.count(meal),
            balance = counts.balance,
            index = meal,
            onChange = { by ->
                if (by > 0 && counts.balance < meals[meal].price) say(R.string.not_enough_funds) else viewModel.changeTokens(meal, by)
            },
            onUse = {
                editing = null
                useToken(meal)
            },
            onClose = { editing = null },
        )
    }
    if (reporting) {
        ReportWaitSheet(
            onClose = { reporting = false },
            onSubmitted = { sent -> say(if (sent) R.string.wait_time_submitted else R.string.wait_time_submit_failed) },
        )
    }
    if (addingBalance) {
        BalanceDialog(balance = counts.balance, onAdd = viewModel::addToBalance, onDismissRequest = { addingBalance = false })
    }
}

/** @param onEdit null when the card can be scanned: tapping a count then only picks the meal to use. */
@Composable
internal fun HomeContent(
    state: HomeState,
    counts: MealPreferences,
    settings: SettingsPreferences,
    padding: PaddingValues,
    onSettings: () -> Unit,
    onShare: (() -> Unit)?,
    onReport: () -> Unit,
    onUse: (Int) -> Unit,
    onEdit: ((Int) -> Unit)?,
    onBalance: (() -> Unit)?,
) {
    val current = state.period.ordinal
    var picked by rememberSaveable(current) { mutableStateOf(current) }

    val now = if (state.isOpen) state.bars.indexAt(state.nowMinute) else -1
    val level = state.wait.minutes?.takeIf { state.isOpen }?.let { minutes ->
        val busyAbove = settings.run { listOf(breakfastNotifyThreshold, lunchNotifyThreshold, dinnerNotifyThreshold) }[current]
        queueLevel(minutes, state.bars.getOrNull(now)?.busy, busyAbove)
            .let { if (state.wait.isUsual && it == QueueLevel.LONG) QueueLevel.USUALLY_BUSY else it }
    }
    val target = if (level?.busy == true) LocalBusyFieldColors.current else LocalFieldColors.current
    val background by animateColorAsState(target.background, label = "field")
    val colors = target.copy(background = background)
    val meal = stringResource(state.period.labelRes)

    FieldScreen(
        padding = padding,
        colors = colors,
        header = {
            Text(
                when {
                    state.isOpen -> stringResource(R.string.meal_until, meal, formatMinute(state.period.minuteEnd()))
                    state.isToday || state.forecastDay == -1 -> stringResource(R.string.next_meal, meal)
                    else -> stringResource(R.string.next_meal, meal) + ", " +
                        DayOfWeek.of(state.forecastDay + 1).getDisplayName(TextStyle.FULL, appLocale())
                },
                color = colors.muted,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (onShare != null && state.isOpen) {
                IconButton(onShare) { Icon(Icons.Outlined.Share, stringResource(R.string.share)) }
            }
            SettingsButton(onSettings)
        },
        field = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(
                        when {
                            !state.isOpen -> R.string.opens_at
                            level != null -> level.titleRes
                            state.wait.isLoading -> R.string.wait_time
                            else -> R.string.no_live_wait
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                if (state.isOpen) {
                    OutlinedButton(
                        onReport,
                        border = BorderStroke(2.dp, colors.chartNext),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.report_wait), color = colors.content, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            BigWait(state)
            WaitNote(state, colors)
            QueueChart(state.bars, now, colors)
            if (state.bars.isNotEmpty()) {
                Text(
                    stringResource(R.string.typical_week),
                    color = colors.muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        },
    ) {
        val warnAt = settings.run { listOf(breakfastTokenWarning, lunchTokenWarning, dinnerTokenWarning) }
        TokenCounts(
            counts,
            warnAt,
            selected = picked,
            onMeal = { if (onEdit != null) onEdit(it) else picked = it },
            onBalance = onBalance,
        )
        BigButton(stringResource(USE_TOKEN[picked]), { onUse(picked) }, enabled = counts.count(picked) > 0)
        TodayMenu(state)
    }
}

internal val USE_TOKEN = listOf(R.string.use_token_breakfast, R.string.use_token_lunch, R.string.use_token_dinner)

@Composable
private fun BigWait(state: HomeState) {
    val minutes = state.wait.minutes
    when {
        !state.isOpen -> Text(formatMinute(state.period.minuteStart()), style = bigNumber(104.dp), maxLines = 1)
        minutes != null -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (state.wait.isUsual) "~$minutes" else "$minutes", style = bigNumber(120.dp), modifier = Modifier.alignByBaseline())
            Text(
                stringResource(R.string.min_wait),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.alignByBaseline(),
            )
        }
        state.wait.isLoading -> CircularProgressIndicator(
            color = LocalFieldColors.current.content,
            modifier = Modifier.padding(vertical = 36.dp).size(48.dp),
        )
        else -> Text("–", style = bigNumber(120.dp))
    }
}

@Composable
private fun WaitNote(state: HomeState, colors: FieldColors) {
    if (!state.isOpen) return
    val trend = state.wait.trend
    val note = listOfNotNull(
        if (state.wait.isUsual) stringResource(R.string.usual_wait_note) else null,
        if (trend < 0) stringResource(R.string.trend_shorter) else if (trend > 0) stringResource(R.string.trend_longer) else null,
        quietFrom(state.bars, state.nowMinute)?.let { stringResource(R.string.quiet_from, formatMinute(it)) },
    ).joinToString(" ")
    if (note.isEmpty()) return
    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        if (trend != 0) {
            Icon(
                if (trend < 0) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(note, color = colors.muted, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TodayMenu(state: HomeState) {
    // Only today's menu is loaded here. The menu tab has the other days.
    if (!state.isToday) return
    val items = state.menu?.let(state.period::itemsFrom)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.on_the_menu), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val lines = when {
            items == null -> listOfNotNull(state.menuMessage)
            items.isEmpty() -> listOf(stringResource(R.string.no_meal_data))
            else -> items
        }
        lines.forEach { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
