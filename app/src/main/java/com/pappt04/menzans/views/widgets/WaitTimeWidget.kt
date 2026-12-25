package com.pappt04.menzans.views.widgets

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.pappt04.menzans.R
import com.pappt04.menzans.repository.SettingsRepository
import com.pappt04.menzans.repository.WaitTimeRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object WaitTimeWidget : GlanceAppWidget(), KoinComponent {
    private val waitTimeRepository: WaitTimeRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val wait = waitTimeRepository.getWaitTime().getOrNull()
        val minutes = wait?.waittime?.toIntOrNull()
        val note = when {
            minutes == null -> null
            wait.isUsual -> context.getString(R.string.usual_wait_note)
            wait.linelength.isNullOrEmpty() -> null
            else -> "${context.getString(R.string.queue_size)}: ${wait.linelength}"
        }

        provideContent {
            WidgetCard(settingsRepository.getSettings()) { field ->
                Column(
                    GlanceModifier.fillMaxSize().background(field.background).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (minutes == null) "—" else if (wait.isUsual) "~$minutes" else "$minutes", style = bigNumber(field.content))
                    Text(
                        context.getString(if (minutes == null) R.string.no_live_wait else R.string.min_wait),
                        style = TextStyle(field.content, 15.sp, FontWeight.Medium),
                    )
                    if (note != null) Text(note, GlanceModifier.padding(top = 6.dp), TextStyle(field.muted, 13.sp))
                }
            }
        }
    }
}

class WaitTimeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WaitTimeWidget
}
