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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

internal enum class IconTone(
    private val lightTint: Color, private val lightContainer: Color,
    private val darkTint: Color, private val darkContainer: Color
) {
    Blue(Color(0xFF1956A3), Color(0xFFD8E7FF), Color(0xFFA9C7FF), Color(0xFF174780)),
    Green(Color(0xFF146448), Color(0xFFD4EDDF), Color(0xFF9BD9B6), Color(0xFF203E34)),
    Violet(Color(0xFF56358A), Color(0xFFECDCFF), Color(0xFFD7B9FF), Color(0xFF392952)),
    Pink(Color(0xFF80365C), Color(0xFFFFD9E8), Color(0xFFF3B1CF), Color(0xFF50263C)),
    Teal(Color(0xFF006568), Color(0xFFBDEDEF), Color(0xFF83D6D8), Color(0xFF103D40)),
    Amber(Color(0xFF805313), Color(0xFFFFE5BD), Color(0xFFF6C985), Color(0xFF45351D)),
    Indigo(Color(0xFF414790), Color(0xFFDFE1FF), Color(0xFFBCC2FF), Color(0xFF2B315E)),
    Red(Color(0xFF973237), Color(0xFFFFDADB), Color(0xFFFFB3B7), Color(0xFF54272C));

    val tint: Color
        @Composable get() = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) darkTint else lightTint
    val container: Color
        @Composable get() = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) darkContainer else lightContainer
}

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
        colors = SwitchDefaults.colors(
            disabledCheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledCheckedThumbColor = MaterialTheme.colorScheme.outline,
            disabledCheckedIconColor = MaterialTheme.colorScheme.surface,
            disabledCheckedBorderColor = Color.Transparent
        ),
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
