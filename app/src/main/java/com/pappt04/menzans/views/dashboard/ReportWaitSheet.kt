package com.pappt04.menzans.views.dashboard

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.pappt04.menzans.R
import com.pappt04.menzans.repository.UserRepository
import com.pappt04.menzans.repository.WaitTimeRepository
import com.pappt04.menzans.views.common.BigButton
import com.pappt04.menzans.views.common.MenzaSheet
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun ReportWaitSheet(onClose: () -> Unit, onSubmitted: (Boolean) -> Unit) {
    val waitTimeRepository: WaitTimeRepository = koinInject()
    val userRepository: UserRepository = koinInject()
    val scope = rememberCoroutineScope()
    var minutes by rememberSaveable { mutableStateOf("") }
    var people by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    MenzaSheet(stringResource(R.string.report_wait), onClose, stringResource(R.string.report_wait_hint)) {
        NumberField(stringResource(R.string.wait_time_minutes), minutes) { minutes = it }
        NumberField(stringResource(R.string.queue_size), people) { people = it }
        BigButton(
            stringResource(R.string.submit),
            enabled = !sending && (minutes.toIntOrNull() != null || people.toIntOrNull() != null),
            onClick = {
                sending = true
                scope.launch {
                    val sent = waitTimeRepository
                        .submitWaitTime(userRepository.getUserId(), minutes.toIntOrNull(), people.toIntOrNull())
                        .isSuccess
                    onClose()
                    onSubmitted(sent)
                }
            },
        )
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value,
        { onChange(it.filter(Char::isDigit)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
}
