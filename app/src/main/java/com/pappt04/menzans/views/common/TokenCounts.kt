package com.pappt04.menzans.views.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.models.MealPreferences
import java.text.NumberFormat

/**
 * Tokens left per meal, and the cash balance.
 *
 * @param warnAt a count at or below this is shown in red, per meal
 * @param selected this meal stands out. Null gives all three the same weight.
 */
@Composable
fun TokenCounts(
    counts: MealPreferences,
    warnAt: List<Int>,
    selected: Int? = null,
    onMeal: ((Int) -> Unit)? = null,
    onBalance: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
        listOf(R.string.breakfast, R.string.lunch, R.string.dinner).forEachIndexed { meal, label ->
            val strong = selected == null || selected == meal
            val color = when {
                counts.count(meal) <= warnAt[meal] -> colors.error
                strong -> colors.onSurface
                else -> colors.onSurfaceVariant
            }
            Column(if (onMeal == null) Modifier else Modifier.clickable(role = Role.Button) { onMeal(meal) }) {
                AnimatedContent(counts.count(meal), label = "tokens") {
                    Text("$it", color = color, style = bigNumber(if (selected == null) 44.dp else if (strong) 52.dp else 36.dp))
                }
                Text(
                    stringResource(label),
                    color = if (strong && selected != null) colors.onSurface else colors.onSurfaceVariant,
                    fontWeight = if (strong && selected != null) FontWeight.Bold else FontWeight.Medium,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Column(
            if (onBalance == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onBalance),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                NumberFormat.getIntegerInstance(appLocale()).format(counts.balance),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(R.string.rsd), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
