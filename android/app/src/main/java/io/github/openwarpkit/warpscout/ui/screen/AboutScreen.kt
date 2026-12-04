package io.github.openwarpkit.warpscout.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.BuildConfig
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import kotlinx.coroutines.launch

private data class CreditLink(val label: String, val url: String, val description: Int)
private data class Dependency(val name: String, val author: String, val license: String, val url: String)
private val dependencies = listOf(
    Dependency("WARPSCOUT CLI", "Nikita S.", "MIT", "https://github.com/vernette/warpscout"),
    Dependency("amneziawg-go", "Amnezia / WireGuard", "MIT", "https://github.com/amnezia-vpn/amneziawg-go"),
    Dependency("usque", "Diniboy1123", "MIT", "https://github.com/Diniboy1123/usque"),
    Dependency("Go Mobile", "The Go Authors", "BSD 3-Clause", "https://github.com/golang/mobile"),
    Dependency("WireGuard Go", "WireGuard", "MIT", "https://github.com/WireGuard/wireguard-go"),
    Dependency("gVisor", "gVisor", "Apache License 2.0", "https://github.com/google/gvisor"),
    Dependency("Bubble Tea", "Charmbracelet", "MIT", "https://github.com/charmbracelet/bubbletea"),
    Dependency("Lip Gloss", "Charmbracelet", "MIT", "https://github.com/charmbracelet/lipgloss"),
    Dependency("Cobra", "Steve Francia", "Apache License 2.0", "https://github.com/spf13/cobra"),
    Dependency("Kotlin", "JetBrains", "Apache License 2.0", "https://github.com/JetBrains/kotlin"),
    Dependency("Kotlin Coroutines", "JetBrains", "Apache License 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    Dependency("Jetpack Compose", "AndroidX", "Apache License 2.0", "https://github.com/androidx/androidx"),
    Dependency("AndroidX Navigation", "AndroidX", "Apache License 2.0", "https://github.com/androidx/androidx"),
    Dependency("AndroidX Room", "AndroidX", "Apache License 2.0", "https://github.com/androidx/androidx"),
    Dependency("AndroidX DataStore", "AndroidX", "Apache License 2.0", "https://github.com/androidx/androidx"),
    Dependency("Dagger and Hilt", "Google", "Apache License 2.0", "https://github.com/google/dagger")
)

private val credits = listOf(
    CreditLink("openwarpkit/warpscout-android", "https://github.com/openwarpkit/warpscout-android", R.string.credit_android),
    CreditLink("vernette/warpscout", "https://github.com/vernette/warpscout", R.string.credit_warpscout),
    CreditLink("Cloudflare", "https://one.one.one.one/", R.string.credit_cloudflare),
    CreditLink("puzige/CloudflareWarpSpeedTest", "https://github.com/puzige/CloudflareWarpSpeedTest", R.string.credit_speed_test),
    CreditLink("ampetelin/warp-endpoint-checker", "https://github.com/ampetelin/warp-endpoint-checker", R.string.credit_ipv4),
    CreditLink("TheyCallMeSecond/WARP-Endpoint-IP", "https://github.com/TheyCallMeSecond/WARP-Endpoint-IP", R.string.credit_ipv6),
    CreditLink("SagePtr/mini_quic_generator", "https://github.com/SagePtr/mini_quic_generator", R.string.credit_quic),
    CreditLink("Diniboy1123/usque", "https://github.com/Diniboy1123/usque", R.string.credit_usque),
    CreditLink("nellimonix/base-relay", "https://github.com/nellimonix/base-relay", R.string.credit_relay),
    CreditLink("amnezia-vpn/amneziawg-go", "https://github.com/amnezia-vpn/amneziawg-go", R.string.credit_amnezia),
    CreditLink("charmbracelet/bubbletea", "https://github.com/charmbracelet/bubbletea", R.string.credit_bubbletea)
)


@Composable
fun AboutScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(R.string.about) }
    val back = { if (page == R.string.about) onBack() else page = R.string.about }
    BackHandler(enabled = page != R.string.about) { back() }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copied = stringResource(R.string.upstream_commit_copied)
    val versionLabel = stringResource(R.string.upstream_version)
    key(page) {
        RedesignScaffold(stringResource(page), back) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    when (page) {
                        R.string.project_dependencies -> {
                            GroupTitle(stringResource(R.string.secondary_general))
                            GroupItem("THIRD_PARTY_NOTICES.md", Icons.Outlined.Description, "android-v1.7.0", true, true) {
                                openUrl(context, "https://github.com/openwarpkit/warpscout-android/releases/download/android-v1.7.0/THIRD_PARTY_NOTICES.md")
                            }
                            GroupTitle(stringResource(R.string.credit_project))
                            dependencies.forEachIndexed { index, dep ->
                                GroupItem(dep.name, Icons.Outlined.Layers, "${dep.author} • ${dep.license}",
                                    index == 0, index == dependencies.lastIndex) { openUrl(context, dep.url) }
                            }
                        }
                        R.string.credits -> {
                            HelpLabel(stringResource(R.string.about_title), R.string.independent_notice, MaterialTheme.typography.titleLarge)
                            GroupTitle(stringResource(R.string.credit_project))
                            credits.forEachIndexed { index, item ->
                                GroupItem(item.label, Icons.Outlined.Link, stringResource(item.description),
                                    index == 0, index == credits.lastIndex) { openUrl(context, item.url) }
                            }
                        }
                        else -> {
                            Spacer(Modifier.height(20.dp))
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                    Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                                        Image(painterResource(R.drawable.warpscout_cloud), null, Modifier.size(74.dp))
                                    }
                                }
                                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                                Text("Android · ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            GroupTitle(stringResource(R.string.credit_project))
                            GroupItem(stringResource(R.string.project_author), Icons.Outlined.Person, "llimonix", first = true)
                            GroupItem(stringResource(R.string.link_channel), Icons.Outlined.Send, "Telegram", drawable = R.drawable.ic_telegram_outline) {
                                openUrl(context, "https://t.me/+Yr77WgKrgu01Y2Ni")
                            }
                            GroupItem(stringResource(R.string.link_donate), Icons.Outlined.FavoriteBorder, "CloudTips") {
                                openUrl(context, "https://pay.cloudtips.ru/p/205564c3")
                            }
                            GroupItem(stringResource(R.string.link_github), Icons.Outlined.Code, "openwarpkit/warpscout-android",
                                drawable = R.drawable.ic_github_outline) { openUrl(context, "https://github.com/openwarpkit/warpscout-android") }
                            GroupItem(stringResource(R.string.project_dependencies), Icons.Outlined.Layers, dependencies.size.toString(), last = true, destination = true) {
                                page = R.string.project_dependencies
                            }
                            GroupTitle(stringResource(R.string.secondary_general))
                            GroupItem(stringResource(R.string.core_version), Icons.Outlined.Code, viewModel.coreBridge.coreVersion(), first = true)
                            GroupItem(versionLabel, Icons.Outlined.History, upstreamBaseDisplay(BuildConfig.UPSTREAM_TAG, BuildConfig.UPSTREAM_COMMIT)) {
                                copyToClipboard(context, versionLabel, BuildConfig.UPSTREAM_COMMIT)
                                scope.launch { snackbar.showSnackbar(copied) }
                            }
                            GroupItem(stringResource(R.string.credits), Icons.Outlined.Person, destination = true) { page = R.string.credits }
                            GroupItem(stringResource(R.string.link_chat), Icons.Outlined.Chat, "Telegram", last = true) {
                                openUrl(context, "https://t.me/+uP82UlLX6Ls3ZDdi")
                            }
                        }
                    }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

internal fun upstreamBaseDisplay(tag: String, commit: String): String {
    val normalizedTag = tag.trim()
    val shortCommit = commit.trim().take(7)
    return when {
        normalizedTag.isEmpty() -> shortCommit
        shortCommit.isEmpty() -> normalizedTag
        else -> "$normalizedTag ($shortCommit)"
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        .setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun openUrl(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}
