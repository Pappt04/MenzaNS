package com.pappt04.menzans.views.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.pappt04.menzans.R
import com.pappt04.menzans.models.MealPeriod
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.models.currentOrNextPeriod
import com.pappt04.menzans.repository.MealRepository
import com.pappt04.menzans.repository.SettingsRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** The tokens for the current or next meal, then the other two and the balance. */
object TokensWidget : GlanceAppWidget(), KoinComponent {
    private val mealRepository: MealRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val next = currentOrNextPeriod()
        provideContent {
            val tokens by mealRepository.getMealCounts().collectAsState(MealPreferences())
            WidgetCard(settingsRepository.getSettings()) { field ->
                Column(
                    GlanceModifier.fillMaxWidth().defaultWeight().background(field.background).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${tokens.count(next.ordinal)}", style = bigNumber(field.content, 34.sp))
                    Text(context.getString(next.labelRes), style = TextStyle(field.muted, 15.sp, FontWeight.Medium), maxLines = 1)
                }
                Column(GlanceModifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    (MealPeriod.entries - next).forEach { AmountRow(context.getString(it.labelRes), tokens.count(it.ordinal)) }
                    AmountRow(context.getString(R.string.rsd), tokens.balance)
                }
            }
        }
    }
}

@Composable
private fun AmountRow(label: String, amount: Int) {
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, GlanceModifier.defaultWeight(), TextStyle(GlanceTheme.colors.onSurfaceVariant, 14.sp), maxLines = 1)
        Text("$amount", style = TextStyle(GlanceTheme.colors.onBackground, 15.sp, FontWeight.Bold), maxLines = 1)
    }
}

class TokensWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TokensWidget
}
