package com.pappt04.menzans.views.card

import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contactless
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.models.CardPreferences
import com.pappt04.menzans.models.MealPreferences
import com.pappt04.menzans.models.daysValid
import com.pappt04.menzans.models.mealCounts
import com.pappt04.menzans.ui.theme.LocalFieldColors
import com.pappt04.menzans.viewmodels.CardViewModel
import com.pappt04.menzans.views.common.FieldScreen
import com.pappt04.menzans.views.common.HeaderTitle
import com.pappt04.menzans.views.common.SettingsButton
import com.pappt04.menzans.views.common.TokenCounts
import org.koin.androidx.compose.koinViewModel
import st.misa.menzomat.card.domain.model.NfcStatus

private const val EXPIRES_SOON_DAYS = 30

@Composable
fun CardScreen(
    padding: PaddingValues,
    nfc: NfcStatus,
    onSettings: () -> Unit,
    viewModel: CardViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val card by viewModel.cardInfo.collectAsState()
    val counts by viewModel.mealCounts.collectAsState()
    val breakfastWarning by viewModel.breakfastTokenWarning.collectAsState()
    val lunchWarning by viewModel.lunchTokenWarning.collectAsState()
    val dinnerWarning by viewModel.dinnerTokenWarning.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }

    CardContent(
        card = card,
        counts = counts,
        warnAt = listOf(breakfastWarning, lunchWarning, dinnerWarning),
        nfc = nfc,
        padding = padding,
        onSettings = onSettings,
        onShare = { context.startActivity(viewModel.shareCard(card)) },
        onNfcSettings = { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) },
        onEdit = { editing = true },
    )
    if (editing) CardDetailsSheet(card, viewModel::saveCardInfo) { editing = false }
}

@Composable
internal fun CardContent(
    card: CardPreferences,
    counts: MealPreferences,
    warnAt: List<Int>,
    nfc: NfcStatus,
    padding: PaddingValues,
    onSettings: () -> Unit,
    onShare: () -> Unit,
    onNfcSettings: () -> Unit,
    onEdit: () -> Unit,
) {
    val name = "${card.name} ${card.surname}".trim()
    FieldScreen(
        padding = padding,
        header = {
            HeaderTitle(stringResource(R.string.card))
            if (name.isNotEmpty()) {
                IconButton(onShare) { Icon(Icons.Outlined.Share, stringResource(R.string.share)) }
            }
            SettingsButton(onSettings)
        },
        field = {
            Text(
                name.ifEmpty { stringResource(R.string.your_card) },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            listOf(card.faculty, card.index).filter { it.isNotBlank() }.forEach {
                Text(it, color = LocalFieldColors.current.muted, style = MaterialTheme.typography.titleMedium)
            }
        },
    ) {
        card.daysValid()?.let { days ->
            when {
                days < 0 -> Notice(pluralStringResource(R.plurals.card_expired, -days, -days))
                days == 0 -> Notice(stringResource(R.string.card_expires_today))
                days <= EXPIRES_SOON_DAYS -> Notice(pluralStringResource(R.plurals.card_expires_in, days, days))
            }
        }
        if (nfc != NfcStatus.Unavailable) ScanBox(nfc == NfcStatus.Ready, card.lastread, onNfcSettings)
        TokenCounts(counts, warnAt)
        if (card.expiredmeals > 0) Notice(pluralStringResource(R.plurals.meals_expired, card.expiredmeals, card.expiredmeals))
        Column {
            if (card.lasttransaction.isNotEmpty() || card.lastmeals.isNotEmpty()) {
                val meals = mealsText(card.lastmeals) ?: stringResource(R.string.purchase)
                Fact(R.string.last_transaction, listOf(card.lasttransaction, meals).filter { it.isNotEmpty() }.joinToString("\n"))
            }
            Fact(R.string.menza_xp, card.xp)
            Fact(R.string.left_to_buy, mealsText(card.lefttobuy).orEmpty())
            Fact(R.string.for_next_month, mealsText(card.nextmonth).orEmpty())
            Fact(R.string.card_number, card.cardnumber)
            Fact(R.string.isic_card_number, card.isicnumber)
            Fact(R.string.date_of_birth, card.dateofbirth)
            Fact(R.string.issued_date, card.issued)
            Fact(R.string.valid_until, card.validuntil)
        }
        OutlinedButton(onEdit, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.edit_details)) }
    }
}

/** "Lunch ×1", or null when there are none. */
@Composable
private fun mealsText(stored: String): String? =
    mealCounts(stored)
        ?.zip(listOf(R.string.breakfast, R.string.lunch, R.string.dinner))
        ?.filter { (count, _) -> count > 0 }
        ?.map { (count, label) -> "${stringResource(label)} ×$count" }
        ?.joinToString("\n")

@Composable
private fun Notice(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, colors.errorContainer, colors.onErrorContainer) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Icon(Icons.Outlined.EventBusy, null)
            Text(text, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ScanBox(isOn: Boolean, lastRead: Long, onNfcSettings: () -> Unit) {
    val content: @Composable () -> Unit = {
        Row(Modifier.padding(22.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
            Icon(Icons.Outlined.Contactless, null, Modifier.size(44.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(if (isOn) R.string.hold_card else R.string.nfc_off),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(if (isOn) R.string.hold_card_hint else R.string.nfc_off_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (lastRead > 0) {
                    val time = DateUtils.getRelativeDateTimeString(
                        LocalContext.current, lastRead, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0,
                    )
                    Text(
                        stringResource(R.string.last_read, time),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    if (isOn) {
        Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, colors.primaryContainer, colors.primary, content = content)
    } else {
        Surface(
            onNfcSettings, Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large, color = colors.primaryContainer, contentColor = colors.primary, content = content,
        )
    }
}

@Composable
private fun Fact(label: Int, value: String) {
    if (value.isBlank()) return
    HorizontalDivider()
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.spacedBy(16.dp)) {
        Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}
