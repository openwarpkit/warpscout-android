package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.ui.components.connectedShape

@Composable
internal fun GroupTitle(title: String) {
    Text(title, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun GroupItem(
    title: String, icon: ImageVector, value: String? = null,
    first: Boolean = false, last: Boolean = false, enabled: Boolean = true,
    checked: Boolean? = null, danger: Boolean = false, drawable: Int? = null, onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (danger) colors.error else colors.primary
    val action = when {
        checked != null && onClick != null -> Modifier.toggleable(checked, enabled = enabled, role = Role.Switch) { onClick() }
        onClick != null -> Modifier.clickable(enabled = enabled, onClick = onClick)
        else -> Modifier
    }
    Surface(shape = connectedShape(first, last), color = colors.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().then(action).heightIn(min = 66.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = if (danger) colors.errorContainer else colors.secondaryContainer) {
                Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    if (drawable == null) Icon(icon, null, Modifier.size(20.dp), tint = accent)
                    else Icon(androidx.compose.ui.res.painterResource(drawable), null, Modifier.size(24.dp), tint = accent)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    color = if (!enabled) colors.onSurface.copy(alpha = 0.38f) else if (danger) colors.error else colors.onSurface)
                if (value != null) Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            if (checked != null) Switch(checked = checked, onCheckedChange = null, enabled = enabled)
            else if (onClick != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun GroupFields(first: Boolean, last: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = connectedShape(first, last), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun SingleChoiceDialog(
    title: String, options: List<Pair<String, String>>, selected: String,
    close: () -> Unit, choose: (String) -> Unit
) {
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (id, label) ->
                Surface(shape = RoundedCornerShape(16.dp), color = if (id == selected)
                    MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(Modifier.fillMaxWidth().selectable(id == selected, role = Role.RadioButton) { choose(id) }
                        .heightIn(min = 52.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f))
                        RadioButton(selected = id == selected, onClick = null)
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } })
}

@Composable
internal fun ToolActions(label: String, enabled: Boolean, onAction: () -> Unit, secondary: @Composable (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            secondary?.invoke()
            Button(onClick = onAction, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = CircleShape) { Text(label) }
        }
    }
}
