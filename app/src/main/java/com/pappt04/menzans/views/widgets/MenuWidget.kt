package com.pappt04.menzans.views.widgets

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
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
import com.pappt04.menzans.repository.SettingsRepository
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
    private val settingsRepository: SettingsRepository by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val period = currentOrNextPeriod()
        val menu = loadWeek(context)?.get(dayOfNextMeal().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
        // Bread, tea and salad come with every meal, so the few lines there is room for go to the dishes.
        val dishes = menu?.let(period::itemsFrom).orEmpty().map { it.trimEnd('.', ' ') }.sortedBy { it.startsWith("-") }

        provideContent {
            val tokens by mealRepository.getMealCounts().collectAsState(MealPreferences())
            WidgetCard(settingsRepository.getSettings()) { field ->
                Row(
                    GlanceModifier.fillMaxWidth().background(field.background).padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(context.getString(period.labelRes), style = TextStyle(field.content, 20.sp, FontWeight.Bold), maxLines = 1)
                        Text(
                            "${formatMinute(period.minuteStart())}–${formatMinute(period.minuteEnd())}",
                            style = TextStyle(field.muted, 14.sp),
                        )
                    }
                    val left = tokens.count(period.ordinal)
                    Text("$left", style = bigNumber(field.content))
                    Text(
                        context.resources.getQuantityString(R.plurals.widget_tokens_left, left),
                        GlanceModifier.padding(start = 6.dp),
                        TextStyle(field.muted, 14.sp),
                    )
                }
                LazyColumn(GlanceModifier.fillMaxSize().padding(horizontal = 18.dp)) {
                    items(dishes.ifEmpty { listOf(context.getString(R.string.no_meal_data)) }) { dish ->
                        // A list takes the taps itself, so every line opens the app too.
                        Row(openApp.fillMaxWidth().padding(vertical = 4.dp)) {
                            val number = dish.substringBefore(". ", "").takeIf { it.toIntOrNull() != null }
                            if (number != null) {
                                Text(number, GlanceModifier.width(20.dp), TextStyle(GlanceTheme.colors.primary, 15.sp, FontWeight.Bold))
                            }
                            Text(
                                if (number != null) dish.substringAfter(". ") else dish.removePrefix("- "),
                                GlanceModifier.defaultWeight(),
                                if (number != null) {
                                    TextStyle(GlanceTheme.colors.onBackground, 15.sp)
                                } else {
                                    TextStyle(GlanceTheme.colors.onSurfaceVariant, 14.sp)
                                },
                            )
                        }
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
