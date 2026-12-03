package io.github.openwarpkit.warpscout.ui.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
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
    isChoice: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val foreground = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = colors.secondaryContainer) {
            Icon(icon, null, Modifier.padding(9.dp).size(20.dp), tint = colors.onSecondaryContainer)
        }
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
        AlertDialog(
            onDismissRequest = { open = false },
            title = { HelpLabel(title, help, MaterialTheme.typography.headlineSmall) },
            text = {
                Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                    options.forEach { (id, name) ->
                        val active = selected == id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) {
                                    onSelect(id)
                                    open = false
                                }.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(active, onClick = null)
                                Spacer(Modifier.width(14.dp))
                                Text(name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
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
internal fun ScanSwitch(@StringRes label: Int, checked: Boolean, @StringRes help: Int? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 62.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HelpLabel(stringResource(label), help, MaterialTheme.typography.titleMedium, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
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
    lines: Int = 1
) {
    val supporting = error ?: hint
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(label) }, isError = error != null,
        trailingIcon = if (help != null || (enabled && value.isNotEmpty())) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (enabled && value.isNotEmpty()) {
                        IconButton(onClick = { onChange("") }) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.scan_clear))
                        }
                    }
                    if (help != null) HelpIcon(label, stringResource(help))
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
