package com.pappt04.menzans.views.widgets

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pappt04.menzans.R
import com.pappt04.menzans.models.DayMenu
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.models.currentOrNextPeriod
import com.pappt04.menzans.models.dayOfNextMeal
import com.pappt04.menzans.models.formatMinute
import com.pappt04.menzans.models.itemsFrom
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.MenuRepository
import com.pappt04.menzans.views.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.time.format.DateTimeFormatter

/** The dishes of the current or next meal and how many tokens are left for it. */
object MenuWidget : GlanceAppWidget(), KoinComponent {
    private val menuRepository: MenuRepository by inject()
    private val mealRepository: MealRepository by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val period = currentOrNextPeriod()
        val menu = loadWeek(context)?.get(dayOfNextMeal().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
        val lines = menu?.let(period::itemsFrom).orEmpty().ifEmpty { listOf(context.getString(R.string.no_meal_data)) }
        val tokenLabel = listOf(R.string.tokens_breakfast, R.string.tokens_lunch, R.string.tokens_dinner)[period.ordinal]

        provideContent {
            val tokens by mealRepository.getMealCounts().collectAsState(MealPreferences())
            GlanceTheme {
                val text = TextStyle(GlanceTheme.colors.onSurface, 14.sp)
                val open = GlanceModifier.clickable(actionStartActivity<MainActivity>())
                Scaffold(
                    modifier = open,
                    titleBar = {
                        Column(GlanceModifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 6.dp)) {
                            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    context.getString(period.labelRes),
                                    style = text.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                )
                                Spacer(GlanceModifier.defaultWeight())
                                Text("${formatMinute(period.minuteStart())}–${formatMinute(period.minuteEnd())}", style = text)
                            }
                            Text(
                                "${context.getString(tokenLabel)}: ${tokens.count(period.ordinal)}",
                                style = text.copy(GlanceTheme.colors.primary, fontWeight = FontWeight.Bold),
                            )
                        }
                    },
                    backgroundColor = GlanceTheme.colors.widgetBackground,
                    horizontalPadding = 16.dp,
                ) {
                    LazyColumn(GlanceModifier.fillMaxSize()) {
                        // A list takes the taps itself, so every line opens the app too.
                        items(lines) { Text(it, open.fillMaxWidth().padding(vertical = 3.dp), text) }
                    }
                }
            }
        }
    }

    /** Falls back to the last menu that was loaded, so the widget keeps working offline. */
    private suspend fun loadWeek(context: Context): Map<String, DayMenu>? =
        withContext(Dispatchers.IO) {
            val saved = File(context.cacheDir, "widget_menu.json")
            menuRepository.getWeekMenu().getOrNull()?.also { week -> runCatching { saved.writeText(Gson().toJson(week)) } }
                ?: runCatching {
                    Gson().fromJson(saved.readText(), object : TypeToken<Map<String, DayMenu>>() {})
                }.getOrNull()
        }
}

class MenuWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = MenuWidget
}
