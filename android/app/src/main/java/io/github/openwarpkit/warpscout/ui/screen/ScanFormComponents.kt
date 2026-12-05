package io.github.openwarpkit.warpscout.ui.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.ui.components.ExpressiveSwitch
import io.github.openwarpkit.warpscout.ui.components.RowLeadingIcon
import io.github.openwarpkit.warpscout.ui.components.connectedShape

@Composable
internal fun ScanGroup(
    first: Boolean = true,
    last: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = connectedShape(first, last),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(content = content)
    }
}

@Composable
internal fun ScanHeading(@StringRes label: Int) {
    Text(
        stringResource(label),
        modifier = Modifier.padding(start = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
internal fun ScanRow(
    title: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isChoice: Boolean = false,
    tonalIcon: Boolean = !isChoice,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainer: Color = MaterialTheme.colorScheme.primaryContainer
) {
    val colors = MaterialTheme.colorScheme
    val foreground = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RowLeadingIcon(icon, tonal = tonalIcon, tint = when {
            !enabled -> foreground
            !tonalIcon -> colors.onSurfaceVariant
            else -> iconTint
        }, containerColor = iconContainer)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = foreground)
            Text(value, style = MaterialTheme.typography.bodySmall, color = if (enabled) colors.onSurfaceVariant else foreground)
        }
        Icon(
            if (isChoice) Icons.Outlined.ExpandMore else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            null, tint = foreground
        )
    }
}

@Composable
internal fun ScanChoice(
    @StringRes label: Int,
    options: List<Pair<String, String>>,
    selected: String,
    icon: ImageVector,
    enabled: Boolean = true,
    @StringRes help: Int? = null,
    onSelect: (String) -> Unit
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(label)
    ScanRow(title, options.firstOrNull { it.first == selected }?.second ?: selected, icon, { open = true }, enabled, true)
    if (open && enabled) {
        SingleChoiceDialog(title, options, selected, close = { open = false },
            description = help?.let { stringResource(it) },
            leading = { RowLeadingIcon(icon, tonal = false, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        ) {
            onSelect(it)
            open = false
        }
    }
}

@Composable
internal fun ScanSegments(options: List<String>, selected: Int, enabled: Boolean = true, onSelect: (Int) -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.fillMaxWidth().selectableGroup().padding(3.dp)) {
            options.forEachIndexed { index, name ->
                val active = selected == index
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Box(
                        Modifier.selectable(active, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(index) })
                            .heightIn(min = 46.dp).padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(name, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ScanSwitch(
    @StringRes label: Int, checked: Boolean, icon: ImageVector,
    @StringRes description: Int, enabled: Boolean, onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 62.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val contentAlpha = if (enabled) 1f else 0.38f
        RowLeadingIcon(icon, Modifier.alpha(contentAlpha), tonal = false, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        HelpLabel(stringResource(label), description, MaterialTheme.typography.titleMedium, Modifier.weight(1f).alpha(contentAlpha))
        ExpressiveSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun FieldStack(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
}

@Composable
internal fun ScanField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    numeric: Boolean = false,
    enabled: Boolean = true,
    hint: String? = null,
    error: String? = null,
    @StringRes help: Int? = null,
    lines: Int = 1,
    icon: ImageVector? = null
) {
    val supporting = error ?: hint ?: help?.let { stringResource(it) }
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(label) }, isError = error != null,
        leadingIcon = icon?.let { { Icon(it, null, Modifier.size(21.dp)) } },
        trailingIcon = if (enabled && value.isNotEmpty()) {
            {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.scan_clear))
                }
            }
        } else null,
        textStyle = if (lines > 1) {
            MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        } else MaterialTheme.typography.bodyLarge,
        maxLines = if (lines > 1) 4 else 1,
        supportingText = supporting?.let { { Text(it) } }, singleLine = lines == 1, minLines = lines,
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text)
    )
}
