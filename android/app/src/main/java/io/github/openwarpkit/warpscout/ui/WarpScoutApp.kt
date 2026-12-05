package io.github.openwarpkit.warpscout.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Build
import io.github.openwarpkit.warpscout.ui.components.ScanGlyph
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavHostController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.OperationState
import io.github.openwarpkit.warpscout.data.UpdateDownloadState
import io.github.openwarpkit.warpscout.ui.components.ScanProgressScreen
import io.github.openwarpkit.warpscout.ui.components.LocalNavigationOverlayHeight
import io.github.openwarpkit.warpscout.ui.screen.AboutScreen
import io.github.openwarpkit.warpscout.ui.screen.ConfigScreen
import io.github.openwarpkit.warpscout.ui.screen.HistoryScreen
import io.github.openwarpkit.warpscout.ui.screen.OnboardingScreen
import io.github.openwarpkit.warpscout.ui.screen.ProfilesScreen
import io.github.openwarpkit.warpscout.ui.screen.ReportScreen
import io.github.openwarpkit.warpscout.ui.screen.ScanScreen
import io.github.openwarpkit.warpscout.ui.screen.SettingsScreen
import io.github.openwarpkit.warpscout.ui.screen.ToolsScreen
import io.github.openwarpkit.warpscout.ui.screen.UpdateAvailableSheet
import io.github.openwarpkit.warpscout.ui.screen.UpdateWizardScreen
import io.github.openwarpkit.warpscout.ui.theme.WarpScoutTheme

private data class Destination(
    val route: String,
    val label: Int,
    val icon: ImageVector
)

private val destinations = listOf(
    Destination("scan", R.string.nav_scan, ScanGlyph),
    Destination("history", R.string.nav_history, Icons.Outlined.History),
    Destination("tools", R.string.nav_tools, Icons.Outlined.Build),
    Destination("settings", R.string.nav_settings, Icons.Outlined.Settings)
)

internal enum class ScanControlAction { Start, Stop, Unavailable }

internal fun scanControlAction(state: OperationState): ScanControlAction = when {
    !state.running -> ScanControlAction.Start
    state.isScan || state.operation == "socks" -> ScanControlAction.Stop
    else -> ScanControlAction.Unavailable
}

@Composable
fun WarpScoutApp(viewModel: AppViewModel = hiltViewModel()) {
    val hasAccount by viewModel.hasAccount.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val updatePrompt by viewModel.updatePrompt.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    WarpScoutTheme(dynamicColor = settings.dynamicColor) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Box(Modifier.fillMaxSize()) {
                when (hasAccount) {
                    null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    false -> OnboardingScreen(viewModel)
                    true -> MainNavigation(viewModel)
                }
                if (updateDownloadState is UpdateDownloadState.Idle) {
                    updatePrompt?.let { update ->
                        UpdateAvailableSheet(
                            update = update,
                            operation = operation,
                            onUpdate = viewModel::startUpdate,
                            onDismiss = viewModel::dismissUpdatePrompt
                        )
                    }
                }
                UpdateWizardScreen(
                    state = updateDownloadState,
                    onCancel = viewModel::cancelUpdate,
                    onRetry = viewModel::retryUpdate,
                    onInstall = { viewModel.installUpdate(context) },
                    onOpenRelease = { url ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                        }
                    },
                    onBack = { context.findActivity()?.moveTaskToBack(true) }
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun MainNavigation(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    var scanAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val registerScanAction = remember { { action: (() -> Unit)? -> scanAction = action } }
    var pendingStart by remember { mutableStateOf(false) }
    var shownScan by rememberSaveable { mutableLongStateOf(-1L) }

    LaunchedEffect(route, pendingStart, scanAction) {
        if (route == SCAN_ROUTE && pendingStart && scanAction != null) {
            pendingStart = false
            if (!viewModel.operation.value.running) scanAction?.invoke()
        }
    }
    LaunchedEffect(operation.operation, operation.startedAt, operation.running) {
        if (operation.running && operation.operation == "scan" && shownScan != operation.startedAt) {
            shownScan = operation.startedAt
            navController.navigate("scan-progress") { launchSingleTop = true }
        }
    }
    val startOrStop = {
        val current = viewModel.operation.value
        when (scanControlAction(current)) {
            ScanControlAction.Stop -> viewModel.stop()
            ScanControlAction.Start -> {
                pendingStart = true
                if (route != SCAN_ROUTE) navController.navigatePrimary(SCAN_ROUTE)
            }
            ScanControlAction.Unavailable -> Unit
        }
    }
    val navigate: (String) -> Unit = { target ->
        pendingStart = false
        if (target == SCAN_ROUTE && operation.operation == "scan" && operation.running) {
            if (navController.currentDestination?.route != "scan-progress") {
                navController.navigate("scan-progress") { launchSingleTop = true }
            }
        } else {
            navController.navigatePrimary(target)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        val detailOpen = entry?.savedStateHandle?.getStateFlow(DETAIL_OPEN, false)?.collectAsStateWithLifecycle()?.value == true
        val showBar = !detailOpen && (destinations.any { it.route == route } || route == "scan-progress" || route == REPORT_ROUTE)
        val floating = !wide && showBar
        val bottomSpace = if (floating) {
            CompactBarHeight + CompactBarVerticalMargin * 2 + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        } else 0.dp
        CompositionLocalProvider(LocalNavigationOverlayHeight provides bottomSpace) {
            Row(Modifier.fillMaxSize()) {
                if (wide && showBar) {
                    NavigationRail(header = { ScanControl(operation, startOrStop) }) {
                        destinations.forEach { destination ->
                            NavigationRailItem(
                                selected = primaryRouteFor(route) == destination.route,
                                onClick = { navigate(destination.route) },
                                icon = { Icon(destination.icon, null) },
                                label = { Text(stringResource(destination.label)) }
                            )
                        }
                    }
                }
                AppNavHost(viewModel, navController, registerScanAction)
            }
        }
        if (floating) {
            CompactNavigation(primaryRouteFor(route), operation, navigate, startOrStop, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun CompactNavigation(
    selectedRoute: String?,
    operation: OperationState,
    navigate: (String) -> Unit,
    startOrStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = CompactBarVerticalMargin),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().height(CompactBarHeight).padding(horizontal = 6.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            destinations.forEachIndexed { index, destination ->
                if (index == 2) ScanControl(operation, startOrStop)
                val selected = selectedRoute == destination.route
                Box(
                    Modifier.weight(1f).fillMaxHeight().selectable(selected = selected, role = Role.Tab,
                        interactionSource = null, indication = null) { navigate(destination.route) },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ) {
                        Box(Modifier.size(48.dp, 38.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                destination.icon, stringResource(destination.label), Modifier.size(18.dp),
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanControl(operation: OperationState, onClick: () -> Unit) {
    val action = scanControlAction(operation)
    FilledIconButton(
        onClick = onClick,
        enabled = action != ScanControlAction.Unavailable,
        modifier = Modifier.size(50.dp),
        shape = CircleShape
    ) {
        if (action == ScanControlAction.Stop) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(35.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Icon(Icons.Filled.Stop, stringResource(R.string.stop_operation), Modifier.size(18.dp))
            }
        } else {
            Icon(Icons.Filled.PlayArrow, stringResource(R.string.start_scan), Modifier.size(24.dp))
        }
    }
}

@Composable
private fun AppNavHost(
    viewModel: AppViewModel,
    navController: androidx.navigation.NavHostController,
    registerScanAction: ((() -> Unit)?) -> Unit
) {
    NavHost(
        navController = navController, startDestination = SCAN_ROUTE, modifier = Modifier.fillMaxSize(),
        enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None }, popExitTransition = { ExitTransition.None }
    ) {
        screen(navController, SCAN_ROUTE) { entry ->
            ScanScreen(viewModel, registerScanAction, onDetailChanged = entry.onDetailChanged())
        }
        screen(navController, "scan-progress") {
            val state by viewModel.operation.collectAsStateWithLifecycle()
            val history by viewModel.history.collectAsStateWithLifecycle()
            val item = history.firstOrNull { it.id == state.historyId }
            if (state.operation != "scan") {
                LaunchedEffect(Unit) { navController.navigatePrimary(SCAN_ROUTE) }
                return@screen
            }
            ScanProgressScreen(
                state = state,
                item = item,
                onBack = { navController.navigatePrimary(SCAN_ROUTE) },
                onOpenReport = { state.historyId?.let { navController.navigate("report/$it") } }
            )
        }

        screen(navController, "history") {
            HistoryScreen(
                viewModel = viewModel,
                onOpenReport = { historyId -> navController.navigate("report/$historyId") }
            )
        }
        screen(navController, "tools") { entry ->
            ToolsScreen(
                viewModel = viewModel,
                onOpenScan = { navController.navigatePrimary("scan") },
                onDetailVisibilityChange = entry.onDetailChanged()
            )
        }
        screen(navController, "settings") { entry ->
            SettingsScreen(
                viewModel, onAbout = { navController.navigate("about") },
                onProfiles = { navController.navigate("profiles") }, onDetailChanged = entry.onDetailChanged()
            )
        }
        screen(navController, "profiles") { ProfilesScreen(viewModel, onBack = { navController.popBackStack() }) }
        screen(navController, "about") { AboutScreen(viewModel, onBack = { navController.popBackStack() }) }
        screen(navController, REPORT_ROUTE) { entry ->
            val historyId = entry.arguments?.getString("historyId")?.toLongOrNull()
            if (historyId != null) {
                ReportScreen(
                    viewModel = viewModel,
                    historyId = historyId,
                    onBack = { navController.popBackStack() },
                    onUseForScan = { navController.navigatePrimary(SCAN_ROUTE) },
                    onDetailChanged = entry.onDetailChanged(),
                    onViewConfig = { format, endpoint -> navController.navigate("config/$historyId/$format?endpoint=${Uri.encode(endpoint)}") }
                )
            }
        }
        screen(
            navController,
            "config/{historyId}/{format}?endpoint={endpoint}",
            arguments = listOf(navArgument("endpoint") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { entry ->
            val historyId = entry.arguments?.getString("historyId")?.toLongOrNull()
            val format = entry.arguments?.getString("format")
            if (historyId != null && format != null) {
                ConfigScreen(
                    viewModel = viewModel,
                    historyId = historyId,
                    format = format,
                    endpoint = entry.arguments?.getString("endpoint"),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

private fun NavGraphBuilder.screen(
    controller: NavHostController,
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(route, arguments = arguments) { entry ->
        val current by controller.currentBackStackEntryAsState()
        val state = rememberSaveableStateHolder()
        if (current == entry) {
            state.SaveableStateProvider("screen") { content(entry) }
        }
    }
}

private const val DETAIL_OPEN = "detailOpen"
private val CompactBarHeight = 60.dp
private val CompactBarVerticalMargin = 6.dp
private const val REPORT_ROUTE = "report/{historyId}"

@Composable
private fun NavBackStackEntry.onDetailChanged(): (Boolean) -> Unit {
    val handle = savedStateHandle
    return remember(handle) { { open -> handle[DETAIL_OPEN] = open } }
}

private fun primaryRouteFor(route: String?): String? = when {
    route == SCAN_ROUTE || route == "scan-progress" -> SCAN_ROUTE
    route == "history" -> "history"
    route == "tools" -> "tools"
    route == "settings" -> "settings"
    route == "about" || route == "profiles" -> "settings"
    route?.startsWith("report/") == true -> "history"
    route?.startsWith("config/") == true -> "history"
    else -> null
}

private fun androidx.navigation.NavHostController.navigatePrimary(route: String) {
    if (currentDestination?.route == route) return
    val options = primaryNavigationOptions(route)
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = options.savePoppedState }
        launchSingleTop = true
        restoreState = options.restoreState
    }
}
