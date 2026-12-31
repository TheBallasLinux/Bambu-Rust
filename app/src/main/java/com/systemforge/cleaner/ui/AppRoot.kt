package com.systemforge.cleaner.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.systemforge.cleaner.MainViewModel
import com.systemforge.cleaner.R
import com.systemforge.cleaner.ui.screens.CleanerScreen
import com.systemforge.cleaner.ui.screens.ConsoleScreen
import com.systemforge.cleaner.ui.screens.DebloatScreen
import com.systemforge.cleaner.ui.screens.OverviewScreen
import com.systemforge.cleaner.ui.screens.ProcessesScreen
import com.systemforge.cleaner.ui.theme.SfColors
import kotlinx.coroutines.launch

enum class AppTab(val title: String, @DrawableRes val icon: Int) {
    OVERVIEW("Обзор", R.drawable.ic_tab_overview),
    DEBLOAT("Деблоат", R.drawable.ic_tab_debloat),
    CLEANER("Очистка", R.drawable.ic_tab_clean),
    PROCESSES("Процессы", R.drawable.ic_tab_processes),
    CONSOLE("Консоль", R.drawable.ic_tab_console)
}

@Composable
fun AppRoot(
    viewModel: MainViewModel,
    onRequestShizukuPermission: () -> Unit
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.OVERVIEW) }
    val context = LocalContext.current

    val pickSafFolder = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.onSafTreePicked(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = SfColors.Background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SfColors.Surface3,
                    contentColor = SfColors.TextPrimary,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = SfColors.Border, thickness = 1.dp)
                NavigationBar(
                    containerColor = SfColors.Surface1,
                    tonalElevation = 0.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    painter = painterResource(id = tab.icon),
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SfColors.Mint,
                                selectedTextColor = SfColors.Mint,
                                indicatorColor = SfColors.MintContainer,
                                unselectedIconColor = SfColors.TextTertiary,
                                unselectedTextColor = SfColors.TextTertiary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.OVERVIEW -> OverviewScreen(
                    ui = ui,
                    onRefreshEngine = { viewModel.refreshEngine(forceRootProbe = true) },
                    onRequestShizuku = onRequestShizukuPermission,
                    onRefreshDevice = viewModel::refreshDevice,
                    onOptimize = viewModel::quickOptimize,
                    onOpenTab = { tab -> selectedTab = tab }
                )

                AppTab.DEBLOAT -> DebloatScreen(
                    ui = ui,
                    onRefresh = viewModel::loadDebloat,
                    onToggle = viewModel::toggleSelection,
                    onSelectSafe = viewModel::selectSafePackages,
                    onClearSelection = viewModel::clearSelection,
                    onUninstall = viewModel::uninstallSelected,
                    onDisable = viewModel::disableSelected,
                    onRestore = viewModel::restorePackage
                )

                AppTab.CLEANER -> CleanerScreen(
                    ui = ui,
                    onScanStorage = viewModel::scanStorage,
                    onCleanCaches = viewModel::cleanCaches,
                    onCleanEmpty = viewModel::cleanEmptyDirs,
                    onCleanOrphans = viewModel::cleanOrphans,
                    onCleanResidual = viewModel::cleanResidualFiles,
                    onCleanAll = viewModel::cleanAllStorage,
                    onPickSafFolder = { pickSafFolder.launch(null) },
                    onScanSaf = viewModel::scanSaf,
                    onCleanSaf = viewModel::cleanSaf,
                    onClearSafTree = viewModel::clearSafTree
                )

                AppTab.PROCESSES -> ProcessesScreen(
                    ui = ui,
                    onLoadProcesses = viewModel::loadProcesses,
                    onLoadBackground = viewModel::loadBackgroundApps,
                    onKill = viewModel::forceStopProcess,
                    onSetRestricted = viewModel::setBackgroundRestricted,
                    onOpenAppInfo = viewModel::openAppInfo
                )

                AppTab.CONSOLE -> ConsoleScreen(
                    ui = ui,
                    logs = logs,
                    onClearLog = viewModel::clearLog
                )
            }
        }
    }
}
