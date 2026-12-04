package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.openwarpkit.warpscout.R

@Composable
internal fun OptionDialog(title: String, close: () -> Unit, description: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close) {
        Surface(modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(), shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column {
                Text(title, Modifier.padding(start = 24.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.titleLarge)
                if (description != null) {
                    Text(description, Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), contentAlignment = Alignment.CenterEnd) {
                    OutlinedButton(onClick = close) { Text(stringResource(R.string.cancel)) }
                }
            }
        }
    }
}
