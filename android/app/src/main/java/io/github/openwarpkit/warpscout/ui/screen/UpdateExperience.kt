package io.github.openwarpkit.warpscout.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.OperationState
import io.github.openwarpkit.warpscout.data.DownloadPhase
import io.github.openwarpkit.warpscout.data.AvailableUpdate
import io.github.openwarpkit.warpscout.data.UpdateDownloadController
import io.github.openwarpkit.warpscout.data.UpdateDownloadState
import io.github.openwarpkit.warpscout.ui.components.UpdateEmblem
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateAvailableSheet(
    update: AvailableUpdate,
    operation: OperationState,
    onUpdate: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var confirmScan by rememberSaveable(update.version) { mutableStateOf<Long?>(null) }
    var showBusy by rememberSaveable(update.version) { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false, shouldDismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.update_available_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = stringResource(R.string.update_available_message, update.version),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    when {
                        !operation.running -> onUpdate(null)
                        operation.isScan -> confirmScan = operation.startedAt
                        else -> showBusy = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.update_now))
            }
        }
    }
    confirmScan?.let { startedAt ->
        AlertDialog(
            onDismissRequest = { confirmScan = null },
            title = { Text(stringResource(R.string.stop_scan_for_update_title)) },
            text = { Text(stringResource(R.string.stop_scan_for_update_message)) },
            dismissButton = {
                OutlinedButton(onClick = { confirmScan = null }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError), onClick = {
                    confirmScan = null
                    onUpdate(startedAt)
                }) { Text(stringResource(R.string.confirm_update_ok)) }
            }
        )
    }
    if (showBusy) {
        AlertDialog(
            onDismissRequest = { showBusy = false },
            text = { Text(stringResource(R.string.update_operation_in_progress)) },
            confirmButton = {
                OutlinedButton(onClick = { showBusy = false }) { Text(stringResource(R.string.dismiss)) }
            }
        )
    }
}

@Composable
fun UpdateWizardScreen(
    state: UpdateDownloadState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onInstall: () -> Unit,
    onOpenRelease: (String) -> Unit,
    onBack: () -> Unit
) {
    if (state is UpdateDownloadState.Idle) return
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (state) {
                                is UpdateDownloadState.Downloading -> OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.cancel_download))
                                }
                                is UpdateDownloadState.Ready -> {
                                    Button(onClick = onInstall, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.install_update)) }
                                }
                                is UpdateDownloadState.Failed -> {
                                    OutlinedButton(onClick = { onOpenRelease(state.update.releaseUrl) }, modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.open_release_page), textAlign = TextAlign.Center)
                                    }
                                    Button(onClick = onRetry, modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.retry_download), textAlign = TextAlign.Center)
                                    }
                                }
                                UpdateDownloadState.Idle -> Unit
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            val viewport = maxHeight
            AnimatedContent(
                targetState = state,
                contentKey = ::updateStateKey,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(90)) },
                label = "update stage"
            ) { stage ->
                Column(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .heightIn(min = viewport).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (stage) {
                        is UpdateDownloadState.Downloading -> {
                            UpdateEmblem(
                                progress = stage.progress?.takeUnless { stage.phase == DownloadPhase.Verifying },
                                moving = stage.phase == DownloadPhase.Receiving || stage.phase == DownloadPhase.Verifying
                            )
                            Spacer(Modifier.height(24.dp))
                            UpdateHeading(
                                stringResource(when (stage.phase) {
                                    DownloadPhase.Queued -> R.string.update_queued
                                    DownloadPhase.Receiving -> R.string.downloading_update
                                    DownloadPhase.Paused -> R.string.update_download_paused
                                    DownloadPhase.Verifying -> R.string.update_verifying_file
                                }),
                                if (stage.phase == DownloadPhase.Receiving) {
                                    stringResource(R.string.downloading_update_message, stage.update.version)
                                } else null
                            )
                            Spacer(Modifier.height(16.dp))
                            val progressText = downloadProgressText(stage.downloadedBytes, stage.totalBytes)
                            val percent = stage.progress?.let { NumberFormat.getPercentInstance().format(it) }
                            val phaseIcon = when (stage.phase) {
                                DownloadPhase.Queued -> Icons.Outlined.Schedule
                                DownloadPhase.Paused -> Icons.Outlined.PauseCircle
                                DownloadPhase.Verifying -> Icons.Outlined.VerifiedUser
                                DownloadPhase.Receiving -> null
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (phaseIcon != null) Icon(phaseIcon, null, Modifier.size(20.dp))
                                Text(
                                    listOfNotNull(percent, progressText).joinToString(" · "),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        is UpdateDownloadState.Ready -> {
                            StatusMark(Icons.Outlined.CheckCircle, MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(24.dp))
                            UpdateHeading(stringResource(R.string.update_ready_title), stringResource(R.string.update_ready_message, stage.update.version))
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.install_permission_hint), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        is UpdateDownloadState.Failed -> {
                            StatusMark(Icons.Outlined.ErrorOutline, MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(24.dp))
                            UpdateHeading(stringResource(R.string.update_download_failed_title), stringResource(failureMessage(stage.reason)))
                        }
                        UpdateDownloadState.Idle -> Unit
                    }
                }
            }
        }
    }
}


@Composable
private fun UpdateHeading(title: String, description: String?) {
    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    if (description == null) return
    Spacer(Modifier.height(10.dp))
    Text(
        text = description,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StatusMark(icon: ImageVector, tint: androidx.compose.ui.graphics.Color) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(104.dp), tint = tint)
}

@Composable
private fun downloadProgressText(downloaded: Long, total: Long): String {
    val downloadedMb = downloaded.coerceAtLeast(0) / 1_048_576f
    return if (total > 0) {
        stringResource(R.string.update_download_progress, downloadedMb, total / 1_048_576f)
    } else {
        stringResource(R.string.update_download_progress_unknown, downloadedMb)
    }
}

private fun failureMessage(reason: String): Int = when (reason) {
    UpdateDownloadController.FAILURE_AUTOMATIC_UNAVAILABLE -> R.string.update_failure_automatic_download_unavailable
    UpdateDownloadController.FAILURE_FILE -> R.string.update_failure_update_file_invalid
    UpdateDownloadController.FAILURE_DIGEST -> R.string.update_failure_update_digest_invalid
    UpdateDownloadController.FAILURE_PACKAGE -> R.string.update_failure_update_package_invalid
    UpdateDownloadController.FAILURE_VERSION -> R.string.update_failure_update_version_invalid
    UpdateDownloadController.FAILURE_SIGNATURE -> R.string.update_failure_update_signature_invalid
    else -> R.string.update_failure_update_download_failed
}

private fun updateStateKey(state: UpdateDownloadState): Int = when (state) {
    UpdateDownloadState.Idle -> 0
    is UpdateDownloadState.Downloading -> 1
    is UpdateDownloadState.Ready -> 2
    is UpdateDownloadState.Failed -> 3
}
