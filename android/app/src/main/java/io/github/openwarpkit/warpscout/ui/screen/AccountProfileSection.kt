package io.github.openwarpkit.warpscout.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.AccountProfile
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.OperationPanel

@Composable
private fun AccountProfile.displayName(): String = name.ifBlank { stringResource(R.string.profile_default_name, number) }

@Composable
internal fun AccountProfileSection(viewModel: AppViewModel) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val error by viewModel.accountError.collectAsStateWithLifecycle()
    val current = profiles.entries.firstOrNull { it.number == profiles.current } ?: return
    val context = LocalContext.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable(current.number) { mutableStateOf<String?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importAccount(context, uri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.current_profile), style = MaterialTheme.typography.titleMedium)
        Text(current.displayName(), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.private_key) + "  " + current.keyPreview)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { choosing = true }, enabled = !operation.running) {
                Text(stringResource(R.string.switch_profile))
            }
            val name = current.displayName()
            TextButton(onClick = { newName = name }, enabled = !operation.running) {
                Text(stringResource(R.string.rename_profile))
            }
        }
        if (operation.operation == "register") OperationPanel(operation, viewModel::stop, viewModel::dismissOperation)
        error?.let {
            val label = when (it) {
                "duplicate_account" -> R.string.duplicate_account
                "invalid_account" -> R.string.invalid_account
                else -> R.string.operation_failed
            }
            Text(stringResource(label), color = MaterialTheme.colorScheme.error)
        }
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.switch_profile)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.selectableGroup()) {
                        profiles.entries.forEach { profile ->
                            val selected = profile.number == current.number
                            Row(
                                Modifier.fillMaxWidth().selectable(selected, enabled = !operation.running, role = Role.RadioButton) {
                                    viewModel.selectProfile(profile.number)
                                    choosing = false
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected, onClick = null)
                                Column(Modifier.weight(1f)) {
                                    Text(profile.displayName())
                                    Text(profile.keyPreview, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Button(onClick = { choosing = false; viewModel.registerAccount() }, enabled = !operation.running) {
                        Text(stringResource(R.string.create_account))
                    }
                    OutlinedButton(onClick = {
                        choosing = false
                        importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                    }, enabled = !operation.running) { Text(stringResource(R.string.import_account)) }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    newName?.let { name ->
        AlertDialog(
            onDismissRequest = { newName = null },
            title = { Text(stringResource(R.string.rename_profile)) },
            text = {
                OutlinedTextField(name, { newName = it }, label = { Text(stringResource(R.string.profile_name)) }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameProfile(current.number, name)
                    newName = null
                }, enabled = name.isNotBlank() && !operation.running) { Text(stringResource(R.string.save_profile)) }
            },
            dismissButton = { TextButton(onClick = { newName = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
