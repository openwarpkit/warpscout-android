package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
internal fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = {
            Icon(if (checked) Icons.Outlined.Check else Icons.Outlined.Close, null, Modifier.size(SwitchDefaults.IconSize))
        }
    )
}

@Composable
internal fun RowLeadingIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tonal: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    if (tonal) {
        Surface(modifier.size(40.dp), shape = RoundedCornerShape(14.dp), color = containerColor) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(21.dp), tint = tint)
            }
        }
    } else {
        Icon(icon, null, modifier.size(24.dp), tint = tint)
    }
}
