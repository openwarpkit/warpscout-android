package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.ui.components.ExpressiveSwitch
import io.github.openwarpkit.warpscout.ui.components.RowLeadingIcon
import io.github.openwarpkit.warpscout.ui.components.IconTone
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
    checked: Boolean? = null, danger: Boolean = false, drawable: Int? = null,
    destination: Boolean = false, choice: Boolean = false, busy: Boolean = false,
    valueError: Boolean = false, trailingIcon: ImageVector? = null, actionLabel: String? = null,
    compactValue: Boolean = false, iconTone: IconTone? = null, onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val accent = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        danger -> colors.error
        destination -> colors.primary
        else -> colors.onSurfaceVariant
    }
    val action = when {
        checked != null && onClick != null -> Modifier.toggleable(checked, enabled = enabled, role = Role.Switch) { onClick() }
        onClick != null -> Modifier.clickable(enabled = enabled, onClickLabel = actionLabel,
            role = if (actionLabel != null) Role.Button else null, onClick = onClick)
        else -> Modifier
    }
    Surface(shape = connectedShape(first, last), color = colors.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().then(action).heightIn(min = 66.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (drawable == null) {
                RowLeadingIcon(icon, tonal = destination, tint = if (enabled) iconTone?.tint ?: accent else accent,
                    containerColor = iconTone?.container ?: colors.primaryContainer)
            } else {
                Icon(androidx.compose.ui.res.painterResource(drawable), null, Modifier.size(24.dp), tint = accent)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    color = if (!enabled) colors.onSurface.copy(alpha = 0.38f) else if (danger) colors.error else colors.onSurface)
                if (!value.isNullOrEmpty()) Text(
                    value, style = if (compactValue) MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.ContentOrLtr)
                        else MaterialTheme.typography.bodyMedium,
                    maxLines = if (compactValue) 1 else Int.MAX_VALUE,
                    overflow = if (compactValue) TextOverflow.MiddleEllipsis else TextOverflow.Clip,
                    color = if (valueError) colors.error else colors.onSurfaceVariant
                )
            }
            if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            else if (checked != null) ExpressiveSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
            else if (choice) Icon(Icons.Outlined.ExpandMore, null, tint = accent)
            else if (trailingIcon != null) Icon(trailingIcon, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
            else if (onClick != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = accent)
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
    close: () -> Unit, description: String? = null,
    leading: (@Composable (String) -> Unit)? = null,
    choose: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    OptionDialog(title, close, description) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (id, label) ->
                val active = id == selected
                Surface(shape = RoundedCornerShape(14.dp),
                    color = if (active) colors.primaryContainer else androidx.compose.ui.graphics.Color.Transparent) {
                    Row(Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) { choose(id) }
                        .heightIn(min = 49.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        leading?.invoke(id)
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        if (active) Icon(Icons.Outlined.Check, null, Modifier.size(20.dp), tint = colors.primary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ToolActions(label: String, enabled: Boolean, onAction: () -> Unit, secondary: @Composable (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                secondary?.invoke()
                Button(onClick = onAction, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = CircleShape) { Text(label) }
            }
        }
    }
}
