package com.pappt04.menzans.views.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.pappt04.menzans.R
import com.pappt04.menzans.models.Dish
import com.pappt04.menzans.views.common.MenzaSheet

@Composable
internal fun RateSheet(dishes: List<Dish>, failed: Boolean, enabled: Boolean, onVote: (String, Int) -> Unit, onClose: () -> Unit) {
    MenzaSheet(stringResource(R.string.rate_dishes), onClose, stringResource(R.string.rate_dishes_hint)) {
        dishes.forEach { dish ->
            DishRow(dish) {
                VoteButton(dish, -1, stringResource(R.string.dish_bad, dish.dish), enabled, onVote)
                VoteButton(dish, 1, stringResource(R.string.dish_good, dish.dish), enabled, onVote)
            }
        }
        if (failed) Text(stringResource(R.string.vote_failed), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun RankingSheet(ranking: List<Dish>, onClose: () -> Unit) {
    MenzaSheet(stringResource(R.string.dish_ranking), onClose, stringResource(R.string.dish_ranking_hint)) {
        if (ranking.isEmpty()) Text(stringResource(R.string.dish_ranking_empty))
        ranking.forEach { dish ->
            DishRow(dish) { Text("${dish.score}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun DishRow(dish: Dish, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(dish.dish, fontWeight = FontWeight.SemiBold)
            Text(
                pluralStringResource(R.plurals.dish_votes, dish.votes, dish.votes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        trailing()
    }
}

/** Tapping the current vote takes it back. */
@Composable
private fun VoteButton(
    dish: Dish,
    vote: Int,
    label: String,
    enabled: Boolean,
    onVote: (String, Int) -> Unit,
) {
    val isMine = dish.mine == vote
    IconToggleButton(isMine, { onVote(dish.dish, if (it) vote else 0) }, enabled = enabled) {
        VoteArrow(vote, isMine, label)
    }
}

private val upvoted = Color(0xFFFF4500)
private val downvoted = Color(0xFF5A75E6)

/** The arrows people know from Reddit: outlined, and filled in orange or blue once voted. */
@Composable
internal fun VoteArrow(vote: Int, isMine: Boolean, label: String?) {
    Icon(
        if (isMine) Icons.AutoMirrored.Filled.Forward else Icons.AutoMirrored.Outlined.Forward,
        label,
        // The icon points right.
        Modifier.rotate(-90f * vote),
        tint = when {
            !isMine -> MaterialTheme.colorScheme.onSurfaceVariant
            vote > 0 -> upvoted
            else -> downvoted
        },
    )
}
