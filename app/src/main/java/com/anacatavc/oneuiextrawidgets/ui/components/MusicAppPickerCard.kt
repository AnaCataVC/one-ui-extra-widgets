package com.anacatavc.oneuiextrawidgets.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.anacatavc.oneuiextrawidgets.R
import com.anacatavc.oneuiextrawidgets.data.media.LaunchableApp
import com.anacatavc.oneuiextrawidgets.data.media.MusicAppCatalog
import com.anacatavc.oneuiextrawidgets.data.preferences.AppPreferences
import com.anacatavc.oneuiextrawidgets.widgets.music.RetroMusicWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val APP_ICON_PX = 96

/**
 * Global setting for the retro players' Play button: which app opens when nothing is playing.
 */
@Composable
fun MusicAppPickerCard(openPickerOnStart: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferredPackage by AppPreferences.observePreferredMusicApp(context).collectAsState(initial = null)
    // rememberSaveable so dismissing the dialog sticks across rotation instead of reopening it.
    var showDialog by rememberSaveable { mutableStateOf(openPickerOnStart) }
    val selectedLabel = preferredPackage?.let { MusicAppCatalog.appLabel(context.packageManager, it) }

    OneUiCard(title = stringResource(R.string.music_app_picker_title)) {
        Text(
            text = stringResource(R.string.music_app_picker_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.size(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            preferredPackage?.let { AppIcon(packageName = it) }
            Spacer(modifier = Modifier.width(if (preferredPackage != null) 10.dp else 0.dp))
            Text(
                text = selectedLabel ?: stringResource(R.string.music_app_picker_none),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FilledTonalButton(onClick = { showDialog = true }) {
                Text(stringResource(R.string.music_app_picker_choose))
            }
        }
    }

    if (showDialog) {
        MusicAppPickerDialog(
            selectedPackage = preferredPackage,
            onDismiss = { showDialog = false },
            onSelect = { pkg ->
                showDialog = false
                scope.launch {
                    AppPreferences.savePreferredMusicApp(context, pkg)
                    RetroMusicWidgetUpdater.updateAllMusicWidgets(context.applicationContext)
                }
            }
        )
    }
}

@Composable
private fun MusicAppPickerDialog(
    selectedPackage: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<LaunchableApp>?>(null) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { MusicAppCatalog.loadLaunchableApps(context) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.music_app_picker_title)) },
        text = {
            val loaded = apps
            if (loaded == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    item {
                        AppChoiceRow(
                            packageName = null,
                            label = stringResource(R.string.music_app_picker_none),
                            selected = selectedPackage == null,
                            onClick = { onSelect(null) }
                        )
                    }
                    items(loaded, key = { it.packageName }) { app ->
                        AppChoiceRow(
                            packageName = app.packageName,
                            label = app.label,
                            selected = app.packageName == selectedPackage,
                            onClick = { onSelect(app.packageName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.music_app_picker_cancel)) }
        }
    )
}

@Composable
private fun AppChoiceRow(
    packageName: String?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        if (packageName != null) {
            AppIcon(packageName = packageName)
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        MusicAppCatalog.appIcon(context.packageManager, packageName)
            ?.toBitmap(APP_ICON_PX, APP_ICON_PX)
            ?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(28.dp))
    }
}
