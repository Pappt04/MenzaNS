package com.pappt04.menzans.views.widgets

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.fillMaxSize
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.pappt04.menzans.models.SettingsPreferences
import com.pappt04.menzans.ui.theme.darkField
import com.pappt04.menzans.ui.theme.darkScheme
import com.pappt04.menzans.ui.theme.lightField
import com.pappt04.menzans.ui.theme.lightScheme
import com.pappt04.menzans.views.MainActivity
import kotlinx.coroutines.flow.Flow

internal data class WidgetField(val background: ColorProvider, val content: ColorProvider, val muted: ColorProvider)

internal val openApp get() = GlanceModifier.clickable(actionStartActivity<MainActivity>())

internal fun bigNumber(color: ColorProvider, size: TextUnit = 40.sp) = TextStyle(color, size, FontWeight.Bold)

suspend fun updateWidgets(context: Context) {
    MenuWidget.updateAll(context)
    TokensWidget.updateAll(context)
    WaitTimeWidget.updateAll(context)
}

/** A rounded card in the app's colours, or in the phone's when the user chose those. Tapping it opens the app. */
@Composable
internal fun WidgetCard(settings: Flow<SettingsPreferences>, content: @Composable ColumnScope.(WidgetField) -> Unit) {
    val prefs by settings.collectAsState(SettingsPreferences())
    val phoneColors = prefs.materialyoutheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val field = if (prefs.darktheme) darkField else lightField
    GlanceTheme(
        if (phoneColors) GlanceTheme.colors else ColorProviders(if (prefs.darktheme) darkScheme else lightScheme, darkScheme),
    ) {
        val colors = GlanceTheme.colors
        Column(
            openApp.fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(24.dp)
                .background(colors.background),
        ) {
            content(
                if (phoneColors) {
                    WidgetField(colors.primaryContainer, colors.onPrimaryContainer, colors.onPrimaryContainer)
                } else {
                    WidgetField(
                        ColorProvider(field.background, darkField.background),
                        ColorProvider(field.content, darkField.content),
                        ColorProvider(field.muted, darkField.muted),
                    )
                },
            )
        }
    }
}
