package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.AccountProfile
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.OperationPanel

@Composable
internal fun AccountProfile.displayName(): String = name.ifBlank { stringResource(R.string.profile_default_name, number) }

@Composable
internal fun AccountProfileSection(viewModel: AppViewModel, onProfiles: () -> Unit) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val current = profiles.entries.firstOrNull { it.number == profiles.current } ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.current_profile), style = MaterialTheme.typography.titleMedium)
        Text(current.displayName(), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.private_key) + "  " + current.keyPreview)
        OutlinedButton(onClick = onProfiles) { Text(stringResource(R.string.switch_profile)) }
        ProfileFeedback(viewModel)
    }
}

@Composable
internal fun ProfileFeedback(viewModel: AppViewModel) {
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val error by viewModel.accountError.collectAsStateWithLifecycle()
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
