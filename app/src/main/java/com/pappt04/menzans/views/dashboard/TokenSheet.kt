package com.pappt04.menzans.views.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.models.MealData
import com.pappt04.menzans.models.formatMinute
import com.pappt04.menzans.views.common.BigButton
import com.pappt04.menzans.views.common.MenzaSheet
import com.pappt04.menzans.views.common.bigNumber

private val TITLES = listOf(R.string.tokens_breakfast, R.string.tokens_lunch, R.string.tokens_dinner)

/** Keeps the counts by hand, for phones that cannot scan the card. */
@Composable
fun TokenSheet(
    meal: MealData,
    index: Int,
    count: Int,
    balance: Int,
    onChange: (Int) -> Unit,
    onUse: () -> Unit,
    onClose: () -> Unit,
) {
    MenzaSheet(
        title = stringResource(TITLES[index]),
        subtitle = stringResource(
            R.string.token_hours_price,
            formatMinute(meal.start_hour * 60 + meal.start_minute),
            formatMinute(meal.end_hour * 60 + meal.end_minute),
            meal.price,
        ),
        onClose = onClose,
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Step(Icons.Outlined.Remove, stringResource(R.string.token_return, meal.price), count > 0) { onChange(-1) }
            Text("$count", style = bigNumber(96.dp))
            Step(Icons.Outlined.Add, stringResource(R.string.token_buy, meal.price)) { onChange(1) }
        }
        BigButton(stringResource(USE_TOKEN[index]), onUse, enabled = count > 0)
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(stringResource(R.string.balance), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$balance ${stringResource(R.string.rsd)}", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Step(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton(onClick, Modifier.size(72.dp), enabled) { Icon(icon, label, Modifier.size(30.dp)) }
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
