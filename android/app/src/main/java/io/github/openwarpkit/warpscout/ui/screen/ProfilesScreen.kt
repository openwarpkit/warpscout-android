package io.github.openwarpkit.warpscout.ui.screen

import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import io.github.openwarpkit.warpscout.ui.components.connectedShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Shape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.AccountProfile
import io.github.openwarpkit.warpscout.ui.AppViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfilesScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importAccount(context, uri)
    }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    val enabled = !operation.running

    RedesignScaffold(stringResource(R.string.warp_profiles), onBack, bottomBar = {
        ToolActions(stringResource(R.string.create_account), enabled, viewModel::registerAccount) {
            androidx.compose.material3.OutlinedIconButton(onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                enabled = enabled) { Icon(Icons.Outlined.UploadFile, stringResource(R.string.import_account)) }
        }
    }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                item {
                    GroupTitle(stringResource(R.string.current_profile))
                    ProfileFeedback(viewModel)
                }
                items(profiles.entries, key = { it.number }) { profile ->
                    if (editing == profile.number) {
                        RenameProfileRow(profile, enabled, onCancel = { editing = null }, onSave = { name ->
                            viewModel.renameProfile(profile.number, name)
                            editing = null
                        })
                    } else {
                        ProfileRow(profile, profiles.current == profile.number, enabled,
                            onSelect = {
                                if (profiles.current != profile.number) viewModel.selectProfile(profile.number)
                                onBack()
                            },
                            onRename = { editing = profile.number },
                            onDelete = { deleting = profile.number },
                            shape = connectedShape(profile == profiles.entries.first(), profile == profiles.entries.last())
                        )
                    }
                }
            }

        }
    }
    profiles.entries.firstOrNull { it.number == deleting }?.let { profile ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_profile_title, profile.displayName())) },
            text = { Text(stringResource(R.string.delete_profile_message)) },
            confirmButton = {
                Button(onClick = {
                    deleting = null
                    viewModel.removeProfile(profile.number)
                }, enabled = enabled, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError)) {
                    Text(stringResource(R.string.delete_profile))
                }
            },
            dismissButton = { OutlinedButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun RenameProfileRow(profile: AccountProfile, enabled: Boolean, onCancel: () -> Unit, onSave: (String) -> Unit) {
    val name = profile.displayName()
    var draft by rememberSaveable(profile.number) { mutableStateOf(name) }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            OutlinedTextField(
                draft, { draft = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.profile_name)) }
            )
            Row(Modifier.align(Alignment.End).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                Button(onClick = { onSave(draft) }, enabled = enabled && draft.isNotBlank()) {
                    Text(stringResource(R.string.save_profile))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileRow(
    profile: AccountProfile,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    shape: Shape = MaterialTheme.shapes.medium
) {
    val swipe = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    var openMenu by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    SwipeToDismissBox(
        state = swipe, gesturesEnabled = enabled,
        modifier = Modifier.fillMaxWidth().clip(shape),
        onDismiss = { direction ->
            scope.launch { swipe.reset() }
            if (enabled) when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> onRename()
                SwipeToDismissBoxValue.EndToStart -> onDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        backgroundContent = {
            val remove = swipe.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(
                Modifier.fillMaxSize().background(if (remove) colors.errorContainer else colors.secondaryContainer).padding(horizontal = 20.dp),
                contentAlignment = if (remove) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Icon(if (remove) Icons.Outlined.Delete else Icons.Outlined.Edit, null,
                    tint = if (remove) colors.onErrorContainer else colors.onSecondaryContainer)
            }
        }
    ) {
        Row(
            Modifier.fillMaxWidth().background(if (selected) colors.secondaryContainer else colors.surfaceContainer)
                .heightIn(min = 76.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f).selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RadioButton(selected = selected, onClick = null, enabled = enabled)
                Column {
                    Text(profile.displayName(), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(profile.keyPreview, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Box {
                IconButton(onClick = { openMenu = true }, enabled = enabled) {
                    Icon(Icons.Outlined.MoreVert, stringResource(R.string.profile_actions))
                }
                if (openMenu) {
                    AlertDialog(
                        onDismissRequest = { openMenu = false },
                        title = { Text(stringResource(R.string.profile_actions)) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                GroupItem(stringResource(R.string.rename_profile), Icons.Outlined.Edit, first = true) {
                                    openMenu = false
                                    onRename()
                                }
                                GroupItem(stringResource(R.string.delete_profile), Icons.Outlined.Delete, last = true, danger = true) {
                                    openMenu = false
                                    onDelete()
                                }
                            }
                        },
                        confirmButton = { OutlinedButton(onClick = { openMenu = false }) { Text(stringResource(R.string.cancel)) } }
                    )
                }
            }
        }
    }
}
