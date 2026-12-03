package io.github.openwarpkit.warpscout.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.outlined.*
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.UpdateDownloadState
import io.github.openwarpkit.warpscout.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: AppViewModel, onAbout: () -> Unit, onProfiles: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateResult.collectAsStateWithLifecycle()
    val updateChecking by viewModel.updateChecking.collectAsStateWithLifecycle()
    val storedUpdate by viewModel.storedUpdate.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    var relayUrl by remember(settings.relayUrl) { mutableStateOf(settings.relayUrl) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdates by rememberSaveable { mutableStateOf(false) }
    BackHandler(showUpdates) { showUpdates = false }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(exportError) {
        val message = exportError ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.clearExportError()
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.clear_data_confirm_title)) },
            text = { Text(stringResource(R.string.clear_data_confirm_message)) },
            confirmButton = {
                Button(
                    enabled = !operation.running,
                    onClick = {
                        showClearDialog = false
                        viewModel.clearApplicationData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
                ) {
                    Text(stringResource(R.string.confirm_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    key(showUpdates) {
        RedesignScaffold(
            stringResource(if (showUpdates) R.string.android_updates else R.string.settings_title),
            if (showUpdates) ({ showUpdates = false }) else null
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showUpdates) {
                        GroupTitle(stringResource(R.string.android_version))
                        GroupItem(stringResource(R.string.android_version), Icons.Outlined.Android,
                            io.github.openwarpkit.warpscout.BuildConfig.VERSION_NAME, first = true)
                        GroupFields(first = false, last = true) {
                            OutlinedButton(
                                onClick = viewModel::checkUpdates,
                                enabled = !updateChecking && updateDownloadState is UpdateDownloadState.Idle,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (updateChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(stringResource(R.string.checking_updates), modifier = Modifier.padding(start = 10.dp))
                                } else {
                                    Text(stringResource(R.string.check_updates))
                                }
                            }
                            updateResult?.fold(
                                onSuccess = { result ->
                                    if (!result.updateAvailable && storedUpdate.availableUpdate == null) {
                                        Text(
                                            if (!result.releaseFound) {
                                                stringResource(R.string.no_android_releases)
                                            } else {
                                                stringResource(R.string.update_current)
                                            },
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                onFailure = { Text(it.message ?: stringResource(R.string.operation_failed), color = MaterialTheme.colorScheme.error) }
                            )
                            storedUpdate.availableUpdate?.let { update ->
                                Text(
                                    text = stringResource(R.string.update_available, update.version),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = viewModel::showUpdatePrompt,
                                    enabled = updateDownloadState is UpdateDownloadState.Idle,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.update_now))
                                }
                            }
                        }
                    } else {
                        AccountProfileSection(viewModel, onProfiles)
                        GroupTitle(stringResource(R.string.secondary_general))
                        GroupItem(stringResource(R.string.relay), Icons.Outlined.Hub, first = true,
                            checked = settings.relayEnabled) { viewModel.setRelayEnabled(!settings.relayEnabled) }
                        if (settings.relayEnabled) {
                            GroupFields(first = false, last = false) {
                                OutlinedTextField(
                                    value = relayUrl, onValueChange = { relayUrl = it; viewModel.setRelayUrl(it) },
                                    label = { Text(stringResource(R.string.relay_url)) }, modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }
                        GroupItem(stringResource(R.string.dynamic_color), Icons.Outlined.Palette,
                            checked = settings.dynamicColor) { viewModel.setDynamicColor(!settings.dynamicColor) }
                        LanguageSelector()
                        GroupItem(stringResource(R.string.android_updates), Icons.Outlined.SystemUpdate) { showUpdates = true }
                        GroupItem(stringResource(R.string.about), Icons.Outlined.Info) { onAbout() }
                        GroupItem(stringResource(R.string.clear_app_data), Icons.Outlined.DeleteForever, last = true,
                            enabled = !operation.running, danger = true) { showClearDialog = true }
                    }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun LanguageSelector() {
    var open by rememberSaveable { mutableStateOf(false) }
    val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
    val options = listOf("" to stringResource(R.string.language_system),
        "ru" to stringResource(R.string.language_russian), "en" to stringResource(R.string.language_english))
    val label = options.firstOrNull { it.first == tag }?.second ?: options.first().second
    GroupItem(stringResource(R.string.language), Icons.Outlined.Language, label) { open = true }
    if (open) SingleChoiceDialog(
        stringResource(R.string.language),
        options.map { (id, name) -> id to when(id) { "ru" -> "🇷🇺  $name"; "en" -> "🇬🇧  $name"; else -> name } },
        tag, { open = false }
    ) {
        open = false
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it))
    }
}
