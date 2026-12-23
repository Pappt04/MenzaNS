package com.pappt04.menzans.views.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pappt04.menzans.R
import com.pappt04.menzans.models.CardPreferences
import com.pappt04.menzans.views.common.BigButton
import com.pappt04.menzans.views.common.MenzaSheet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The card details by hand: for phones that cannot scan, and for what the card does not tell. */
@Composable
fun CardDetailsSheet(cardInfo: CardPreferences, onSave: (CardPreferences) -> Unit, onClose: () -> Unit) {
    var card by remember { mutableStateOf(cardInfo) }

    MenzaSheet(stringResource(R.string.edit_details), onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextFieldRow(R.string.surname, card.surname, Modifier.weight(1f)) { card = card.copy(surname = it) }
                TextFieldRow(R.string.name, card.name, Modifier.weight(1f)) { card = card.copy(name = it) }
            }
            TextFieldRow(R.string.studies_at, card.faculty) { card = card.copy(faculty = it) }
            TextFieldRow(R.string.index, card.index) { card = card.copy(index = it) }
            TextFieldRow(R.string.card_number, card.cardnumber) { card = card.copy(cardnumber = it) }
            TextFieldRow(R.string.isic_card_number, card.isicnumber) { card = card.copy(isicnumber = it) }
            DateFieldRow(R.string.date_of_birth, card.dateofbirth) { card = card.copy(dateofbirth = it) }
            DateFieldRow(R.string.issued_date, card.issued) { card = card.copy(issued = it) }
            DateFieldRow(R.string.valid_until, card.validuntil) { card = card.copy(validuntil = it) }
        }
        BigButton(stringResource(R.string.save), {
            onSave(card)
            onClose()
        })
    }
}

@Composable
private fun TextFieldRow(label: Int, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value,
        onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateFieldRow(label: Int, value: String, onChange: (String) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(stringResource(label)) },
        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
        enabled = false,
        colors = OutlinedTextFieldDefaults.colors(
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledBorderColor = MaterialTheme.colorScheme.outline,
            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth().clickable { picking = true },
    )
    if (picking) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { onChange(it.convertMillisToDate()) }
                    picking = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton({ picking = false }) { Text(stringResource(R.string.discard)) } },
        ) { DatePicker(state) }
    }
}

fun Long.convertMillisToDate(): String {
    val calendar =
        Calendar.getInstance().apply {
            timeInMillis = this@convertMillisToDate
            val zoneOffset = get(Calendar.ZONE_OFFSET)
            val dstOffset = get(Calendar.DST_OFFSET)
            add(Calendar.MILLISECOND, -(zoneOffset + dstOffset))
        }
    val sdf = SimpleDateFormat("yyyy MMM dd", Locale.ENGLISH)
    return sdf.format(calendar.time)
}
