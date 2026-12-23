package com.pappt04.menzans.views.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pappt04.menzans.R
import com.pappt04.menzans.ui.theme.FieldColors
import com.pappt04.menzans.ui.theme.LocalFieldColors
import com.pappt04.menzans.ui.theme.displayFontFamily
import java.util.Locale

/** The layout of every screen: a coloured field on top, everything else on a sheet below it. */
@Composable
fun FieldScreen(
    header: @Composable RowScope.() -> Unit,
    padding: PaddingValues = PaddingValues(),
    colors: FieldColors = LocalFieldColors.current,
    field: @Composable ColumnScope.() -> Unit = {},
    sheet: @Composable ColumnScope.() -> Unit,
) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.content) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .padding(start = 24.dp, end = 12.dp, top = statusBar, bottom = 24.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = header,
                    )
                    // Header buttons carry 12dp of their own padding, the field does not.
                    Column(Modifier.padding(end = 12.dp), content = field)
                }
            }
            Box(Modifier.background(colors.background)) {
                Surface(
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        content = sheet,
                    )
                }
            }
        }
        // Keeps the status bar readable once the sheet scrolls under it.
        Box(Modifier.fillMaxWidth().height(statusBar).background(colors.background))
    }
}

@Composable
fun RowScope.HeaderTitle(text: String) {
    Text(
        text,
        color = LocalFieldColors.current.muted,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
    )
}

@Composable
fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick) { Icon(Icons.Outlined.Tune, stringResource(R.string.settings)) }
}

/** Display numbers are large enough already, so they do not grow with the system font size. */
@Composable
fun bigNumber(size: Dp) =
    with(LocalDensity.current) {
        TextStyle(
            fontFamily = displayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = size.toSp(),
            lineHeight = size.toSp(),
        )
    }

@Composable
fun BigButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    // Near-black on a light sheet, light blue on a dark one.
    val isLight = colors.surface.luminance() > 0.5f
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = if (isLight) {
            ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)
        } else {
            ButtonDefaults.buttonColors()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A sheet over the current screen, with a title and a close button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenzaSheet(
    title: String,
    onClose: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClose) { Text(stringResource(R.string.close), fontWeight = FontWeight.Bold) }
            }
            content()
        }
    }
}

/** The app language. Plain "sr" means Cyrillic to Android, but our Serbian texts are in Latin script. */
@Composable
@ReadOnlyComposable
fun appLocale(): Locale {
    val locale = LocalConfiguration.current.locales[0]
    return if (locale.language == "sr" && locale.script.isEmpty()) Locale.forLanguageTag("sr-Latn-RS") else locale
}
