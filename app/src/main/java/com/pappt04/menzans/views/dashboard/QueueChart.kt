package com.pappt04.menzans.views.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.models.QueueBar
import com.pappt04.menzans.models.formatMinute
import com.pappt04.menzans.ui.theme.FieldColors

/** Forecast for one meal, a bar per quarter of an hour. [now] is the bar for the current time, or -1. */
@Composable
fun QueueChart(bars: List<QueueBar>, now: Int, colors: FieldColors) {
    val peak = bars.maxByOrNull { it.busy } ?: return
    val description = stringResource(R.string.busiest_at, formatMinute(peak.startMinute))
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).clearAndSetSemantics { contentDescription = description }) {
        Row(Modifier.fillMaxWidth().height(96.dp), Arrangement.spacedBy(4.dp), Alignment.Bottom) {
            bars.forEachIndexed { i, bar ->
                val color = when {
                    i == now -> colors.content
                    i < now -> colors.chartPast
                    else -> colors.chartNext
                }
                // An empty quarter still shows a sliver, so the time axis stays readable.
                val height = (bar.busy / peak.busy.coerceAtLeast(1.0)).toFloat().coerceIn(0.03f, 1f)
                Box(Modifier.weight(1f).fillMaxHeight(height).background(color, RoundedCornerShape(3.dp)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            bars.groupBy { it.startMinute / 60 }.forEach { (hour, quarters) ->
                Text(
                    formatMinute(hour * 60),
                    color = colors.muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    modifier = Modifier.weight(quarters.size.toFloat()),
                )
            }
        }
    }
}
