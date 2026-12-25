package com.pappt04.menzans.views.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import com.pappt04.menzans.R
import com.pappt04.menzans.data.consts.PermissionData
import com.pappt04.menzans.data.consts.UsefulLinks
import com.pappt04.menzans.models.AppPermission
import com.pappt04.menzans.ui.theme.LocalFieldColors
import com.pappt04.menzans.viewmodels.MainUiState
import com.pappt04.menzans.viewmodels.MainViewModel
import com.pappt04.menzans.views.common.FieldScreen
import com.pappt04.menzans.views.common.MenzaSheet
import kotlin.math.roundToInt

private enum class Detail { LANGUAGE, PRICES, TOKENS, BUSY, DETECTION, PERMISSIONS, LINKS }

@Composable
fun SettingsScreen(viewModel: MainViewModel, onDone: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var detail by rememberSaveable { mutableStateOf<Detail?>(null) }

    SettingsContent(
        state = state,
        onDone = onDone,
        onDarkTheme = viewModel::updateDarkTheme,
        onMaterialYou = viewModel::updateMaterialYou,
        onGeofence = viewModel::updateGeofenceEnabled,
        onAutoDeduct = viewModel::updateAutoDeduct,
        onDetail = { detail = Detail.valueOf(it) },
    )

    val close = { detail = null }
    when (detail) {
        Detail.LANGUAGE -> LanguageSheet(close)
        Detail.PRICES -> MenzaSheet(stringResource(R.string.prices), close) {
            Column {
                Choice(stringResource(R.string.budget), state.onBudgetPricing) { viewModel.updateBudgetPricing(true) }
                Choice(stringResource(R.string.self_financing), !state.onBudgetPricing) { viewModel.updateBudgetPricing(false) }
            }
        }
        Detail.TOKENS -> MenzaSheet(stringResource(R.string.warn_low_tokens), close) {
            NumberSlider(R.string.breakfast, state.breakfastTokenWarning, 0..10, onSet = viewModel::updateBreakfastTokenWarning)
            NumberSlider(R.string.lunch, state.lunchTokenWarning, 0..10, onSet = viewModel::updateLunchTokenWarning)
            NumberSlider(R.string.dinner, state.dinnerTokenWarning, 0..10, onSet = viewModel::updateDinnerTokenWarning)
        }
        Detail.BUSY -> MenzaSheet(stringResource(R.string.busy_above), close, stringResource(R.string.busy_above_hint)) {
            NumberSlider(R.string.breakfast, state.breakfastNotifyThreshold, 10..100, 5, "%", viewModel::updateBreakfastNotifyThreshold)
            NumberSlider(R.string.lunch, state.lunchNotifyThreshold, 10..100, 5, "%", viewModel::updateLunchNotifyThreshold)
            NumberSlider(R.string.dinner, state.dinnerNotifyThreshold, 10..100, 5, "%", viewModel::updateDinnerNotifyThreshold)
        }
        Detail.DETECTION -> MenzaSheet(stringResource(R.string.detection_details), close) {
            NumberSlider(
                R.string.geofence_radius, state.geofenceRadius.roundToInt(), 25..100, 5,
                unit = " " + stringResource(R.string.m_unit), onSet = { viewModel.updateGeofenceRadius(it.toFloat()) },
            )
            NumberSlider(
                R.string.eating_threshold_desc, state.eatingSpeedThreshold, 5..30,
                unit = " " + stringResource(R.string.min_unit), onSet = viewModel::updateEatingSpeedThreshold,
            )
        }
        Detail.PERMISSIONS -> MenzaSheet(stringResource(R.string.settings_section_permissions), close) {
            PermissionData.permissionsNeeded.zip(PermissionData.permissionExplanations).forEach { (type, texts) ->
                PermissionRow(type, texts)
            }
        }
        Detail.LINKS -> LinksSheet(state.contactId, viewModel, close)
        null -> {}
    }
}

@Composable
internal fun SettingsContent(
    state: MainUiState,
    onDone: () -> Unit,
    onDarkTheme: (Boolean) -> Unit,
    onMaterialYou: (Boolean) -> Unit,
    onGeofence: (Boolean) -> Unit,
    onAutoDeduct: (Boolean) -> Unit,
    onDetail: (String) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    fun open(detail: Detail) = { onDetail(detail.name) }
    FieldScreen(
        header = {
            Text(
                stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(onDone) {
                Text(stringResource(R.string.done), color = LocalFieldColors.current.content, fontWeight = FontWeight.Bold)
            }
        },
    ) {
        Section(R.string.settings_section_appearance) {
            LinkRow(R.string.change_your_language, stringResource(R.string.language), open(Detail.LANGUAGE))
            SwitchRow(R.string.use_dark_theme, state.darkTheme, onDarkTheme)
            SwitchRow(R.string.use_materialyou_theme, state.materialYouTheme, onMaterialYou)
        }
        Section(R.string.settings_section_price_tokens) {
            val tokens = listOf(state.breakfastTokenWarning, state.lunchTokenWarning, state.dinnerTokenWarning)
            val busy = listOf(state.breakfastNotifyThreshold, state.lunchNotifyThreshold, state.dinnerNotifyThreshold)
            LinkRow(R.string.prices, stringResource(if (state.onBudgetPricing) R.string.budget else R.string.self_financing), open(Detail.PRICES))
            LinkRow(R.string.warn_low_tokens, stringResource(R.string.tokens_left, summary(tokens)), open(Detail.TOKENS))
            LinkRow(R.string.busy_above, summary(busy) + "%", open(Detail.BUSY))
        }
        Section(R.string.settings_section_detection) {
            SwitchRow(R.string.enable_auto_detection, state.geofenceEnabled, onGeofence)
            SwitchRow(R.string.auto_deduct_token, state.autoDeduct, onAutoDeduct)
            LinkRow(R.string.detection_details, "", open(Detail.DETECTION))
        }
        Section(R.string.settings_section_more) {
            LinkRow(R.string.settings_section_permissions, "", open(Detail.PERMISSIONS))
            LinkRow(R.string.menzans_website, "") { uriHandler.openUri(UsefulLinks.WEBSITE) }
            LinkRow(R.string.links, "", open(Detail.LINKS))
        }
        Text(
            stringResource(R.string.disclaimer_this_is_a_student_project_with_no_affiliation_with_the_university_of_novi_sad),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

/** One number when all three meals share it, otherwise breakfast/lunch/dinner. */
private fun summary(perMeal: List<Int>) = perMeal.distinct().singleOrNull()?.toString() ?: perMeal.joinToString("/")

@Composable
private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            stringResource(title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        content()
    }
}

@Composable
private fun SettingRow(label: String, modifier: Modifier, end: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        Arrangement.spacedBy(6.dp),
        Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        end()
    }
}

@Composable
private fun LinkRow(label: Int, value: String, onClick: () -> Unit) {
    SettingRow(stringResource(label), Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(stringResource(label), Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    SettingRow(label, Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)) {
        RadioButton(selected, onClick = null)
    }
}

@Composable
private fun NumberSlider(label: Int, value: Int, range: IntRange, step: Int = 1, unit: String = "", onSet: (Int) -> Unit) {
    var position by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val name = stringResource(label)
    Column {
        Row {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text("${position.roundToInt()}$unit", fontWeight = FontWeight.Bold)
        }
        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = { onSet(position.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1,
            modifier = Modifier.semantics { contentDescription = name },
        )
    }
}

@Composable
private fun LanguageSheet(onClose: () -> Unit) {
    val current = stringResource(R.string.language)
    MenzaSheet(stringResource(R.string.change_your_language), onClose) {
        Column {
            listOf(R.string.en to "en", R.string.hu to "hu", R.string.sr to "sr").forEach { (name, tag) ->
                Choice(stringResource(name), stringResource(name) == current) {
                    onClose()
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(type: String, texts: AppPermission) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, type) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    Column {
        SettingRow(
            texts.name.asString(context),
            Modifier.toggleable(granted, role = Role.Switch) { wanted ->
                if (wanted) {
                    launcher.launch(type)
                } else {
                    // Android does not let apps give up a permission, so the user does it in the system settings.
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }
            },
        ) { Switch(granted, onCheckedChange = null) }
        Text(
            texts.explanation.asString(context),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LinksSheet(contactId: String, viewModel: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var confirming by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    @Composable
    fun Links(links: List<UsefulLinks.LinkContainer>) = links.forEach { link ->
        SettingRow(link.name.asString(context), Modifier.clickable(role = Role.Button) { uriHandler.openUri(link.link) }) {}
    }
    MenzaSheet(stringResource(R.string.links), onClose) {
        Column { Links(UsefulLinks.usefulLinks) }
        Section(R.string.faculty_sites) { Links(UsefulLinks.allUnsAcRswebsites) }
        HorizontalDivider()
        Column {
            Links(UsefulLinks.topbarLinks)
            SettingRow(
                stringResource(R.string.developer_contact),
                Modifier.clickable(role = Role.Button) { context.mailDeveloper(contactId, "") },
            ) {}
            SettingRow(
                stringResource(R.string.delete_my_data),
                Modifier.clickable(role = Role.Button) { confirming = true },
            ) {}
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.delete_my_data)) },
            text = { Text(stringResource(R.string.delete_my_data_explanation)) },
            dismissButton = { TextButton({ confirming = false }) { Text(stringResource(R.string.discard)) } },
            confirmButton = {
                TextButton({
                    confirming = false
                    viewModel.deleteMyData { isDeleted ->
                        // What is left has to be deleted by hand: everything, or an ID from before the tokens.
                        val remaining = viewModel.uiState.value.contactId
                        val message = if (isDeleted && remaining.isEmpty()) R.string.data_deleted else R.string.data_deletion_by_mail
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        if (remaining.isNotEmpty()) context.mailDeveloper(remaining, "Hello, please delete my data")
                    }
                }) { Text(stringResource(R.string.delete_my_data), color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

private fun Context.mailDeveloper(contactId: String, text: String) {
    val mail = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
        .putExtra(Intent.EXTRA_EMAIL, arrayOf("apollo4.labs@gmail.com"))
        .putExtra(Intent.EXTRA_SUBJECT, "Contact from $contactId")
        .putExtra(Intent.EXTRA_TEXT, text)
    try {
        startActivity(mail)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
