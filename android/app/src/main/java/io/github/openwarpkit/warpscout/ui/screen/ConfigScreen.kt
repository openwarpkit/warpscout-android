package io.github.openwarpkit.warpscout.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.ConfigDocument
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import kotlinx.coroutines.CancellationException

internal object CreateConfigFile : ActivityResultContract<String, Uri?>() {
    private val plain = ActivityResultContracts.CreateDocument("text/plain")
    private val json = ActivityResultContracts.CreateDocument("application/json")

    override fun createIntent(context: Context, input: String): Intent =
        (if (input.endsWith(".json")) json else plain).createIntent(context, input)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = plain.parseResult(resultCode, intent)
}

@Composable
fun ConfigScreen(
    viewModel: AppViewModel,
    historyId: Long,
    format: String,
    onBack: () -> Unit,
    endpoint: String? = null
) {
    val snapshot by viewModel.historySnapshot.collectAsStateWithLifecycle()
    val item = snapshot.items.firstOrNull { it.id == historyId }
    val result by produceState<Result<ConfigDocument>?>(null, item, format, endpoint) {
        value = null
        if (item != null) {
            value = try {
                Result.success(viewModel.renderConfig(item, format, endpoint))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    val document = result?.getOrNull()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val message = stringResource(R.string.config_unavailable)
    val createDocument = rememberLauncherForActivityResult(CreateConfigFile) { uri ->
        if (uri != null) viewModel.saveReportConfig(historyId, format, endpoint, uri, message)
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(exportError) {
        exportError?.let {
            snackbar.showSnackbar(it)
            viewModel.clearExportError()
        }
    }
    RedesignScaffold(stringResource(configTitleResource(format)), onBack = onBack, bottomBar = {
        if (document != null) {
            ReportFileActions(onShare = { viewModel.shareConfig(document) }, onDownload = { createDocument.launch(document.fileName) })
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !snapshot.loaded || (item != null && result == null) -> Column(
                    Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.loading_config))
                }
                document == null -> Text(
                    result?.exceptionOrNull()?.message ?: message,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    textAlign = TextAlign.Center
                )
                else -> Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.config_preview), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
                                    Text(document.fileName, style = MaterialTheme.typography.titleMedium)
                                }
                                SelectionContainer {
                                    Text(document.content, Modifier.horizontalScroll(rememberScrollState()), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
internal fun ReportFileActions(
    onShare: () -> Unit,
    onDownload: () -> Unit,
    enabled: Boolean = true,
    downloadLabel: Int = R.string.download,
    shareLabel: Int = R.string.share,
    modifier: Modifier = Modifier
) {
    ReportActionBar(shareLabel, Icons.Outlined.Share, onShare, downloadLabel, Icons.Outlined.Download, onDownload, enabled, modifier)
}

@Composable
internal fun ReportActionBar(
    secondary: Int? = null, secondaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = null, secondaryClick: () -> Unit = {},
    primary: Int, primaryIcon: androidx.compose.ui.graphics.vector.ImageVector, primaryClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                if (secondary != null && secondaryIcon != null) {
                    OutlinedButton(onClick = secondaryClick, enabled = enabled, modifier = Modifier.width(66.dp).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(25.dp), contentPadding = PaddingValues(0.dp)) {
                        Icon(secondaryIcon, stringResource(secondary), Modifier.size(23.dp))
                    }
                }
                Button(onClick = primaryClick, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = RoundedCornerShape(25.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)) {
                    Icon(primaryIcon, null, Modifier.size(22.dp))
                    Text(stringResource(primary), Modifier.padding(start = 8.dp), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

internal fun configTitleResource(format: String): Int = when (format) {
    "wireguard" -> R.string.wireguard_config
    "amneziawg" -> R.string.amneziawg_config
    "usque" -> R.string.usque_config
    "mihomo" -> R.string.mihomo_config
    else -> R.string.config_preview
}
