package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.AccountProfile
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.OperationPanel
import io.github.openwarpkit.warpscout.ui.components.IconTone

@Composable
internal fun AccountProfile.displayName(): String = name.ifBlank { stringResource(R.string.profile_default_name, number) }

@Composable
internal fun AccountProfileSection(viewModel: AppViewModel, onProfiles: () -> Unit) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val current = profiles.entries.firstOrNull { it.number == profiles.current } ?: return
    GroupTitle(stringResource(R.string.warp_profiles))
    GroupItem(stringResource(R.string.current_profile), Icons.Outlined.Person, current.displayName(),
        first = true, last = true, destination = true, iconTone = IconTone.Indigo, onClick = onProfiles)
    ProfileFeedback(viewModel)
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
