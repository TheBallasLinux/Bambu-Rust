package com.systemforge.cleaner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.systemforge.cleaner.data.model.AppUiState
import com.systemforge.cleaner.data.model.BackgroundApp
import com.systemforge.cleaner.data.model.ProcessItem
import com.systemforge.cleaner.data.model.ProcessesState
import com.systemforge.cleaner.ui.components.ButtonKind
import com.systemforge.cleaner.ui.components.ChoiceChip
import com.systemforge.cleaner.ui.components.EmptyState
import com.systemforge.cleaner.ui.components.InfoBanner
import com.systemforge.cleaner.ui.components.KeyValueRow
import com.systemforge.cleaner.ui.components.LoadingRow
import com.systemforge.cleaner.ui.components.ProgressLine
import com.systemforge.cleaner.ui.components.ScreenHeader
import com.systemforge.cleaner.ui.components.SectionCard
import com.systemforge.cleaner.ui.components.SfButton
import com.systemforge.cleaner.ui.components.StatusBadge
import com.systemforge.cleaner.ui.theme.SfColors
import com.systemforge.cleaner.util.formatBytes

@Composable
fun ProcessesScreen(
    ui: AppUiState,
    onLoadProcesses: () -> Unit,
    onLoadBackground: () -> Unit,
    onKill: (ProcessItem) -> Unit,
    onSetRestricted: (String, Boolean) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    val processes = ui.processes
    val hasAccess = ui.engine.hasPrivilegedAccess

    LaunchedEffect(ui.engine.active) {
        onLoadProcesses()
    }
    LaunchedEffect(subTab, ui.engine.active) {
        if (subTab == 1) onLoadBackground()
    }

    if (subTab == 0) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = "Процессы",
                    subtitle = "ОЗУ, принудительная остановка и ограничение фона"
                )
            }
            item(key = "tabs") {
                ProcessTabs(
                    selected = subTab,
                    processCount = processes.items.size,
                    backgroundCount = processes.bgApps.size,
                    onSelect = { subTab = it }
                )
            }

            if (!hasAccess) {
                item(key = "no-access") {
                    InfoBanner(
                        text = "Список процессов и управление фоном доступны только через Shizuku или Root. Без них приложение не может читать таблицу процессов и выполнять am force-stop.",
                        color = SfColors.Warning
                    )
                }
            } else {
                item(key = "summary") {
                    ProcessesSummaryCard(
                        processes = processes,
                        device = ui.device,
                        onRefresh = onLoadProcesses
                    )
                }
                processes.error?.let { error ->
                    item(key = "error") {
                        InfoBanner(text = "Не удалось получить список процессов: $error", color = SfColors.Error)
                    }
                }
                if (processes.loading && processes.items.isEmpty()) {
                    item(key = "loading") {
                        LoadingRow("Чтение таблицы процессов…", modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
                if (!processes.loading && processes.loaded && processes.error == null && processes.items.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = "Процессы не найдены",
                            text = "Команда ps не вернула ни одной строки. Попробуйте обновить список."
                        )
                    }
                }
                items(
                    items = processes.items,
                    key = { "proc-${it.pid}-${it.name}" }
                ) { item ->
                    ProcessRow(
                        item = item,
                        hasAccess = hasAccess,
                        actionBusy = processes.actionBusy,
                        onKill = { onKill(item) },
                        onOpenInfo = { item.packageName?.let(onOpenAppInfo) }
                    )
                }
                if (processes.items.isNotEmpty()) {
                    item(key = "footer") {
                        Text(
                            text = "Показаны ${processes.items.size} крупнейших процессов по ОЗУ из ${processes.totalCount}. Суммарный RSS всех процессов: ${formatBytes(processes.totalRssKb)}.",
                            color = SfColors.TextTertiary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = "Процессы",
                    subtitle = "ОЗУ, принудительная остановка и ограничение фона"
                )
            }
            item(key = "tabs") {
                ProcessTabs(
                    selected = subTab,
                    processCount = processes.items.size,
                    backgroundCount = processes.bgApps.size,
                    onSelect = { subTab = it }
                )
            }
            if (!hasAccess) {
                item(key = "no-access-bg") {
                    InfoBanner(
                        text = "Ограничение фона через AppOps доступно только через Shizuku или Root. Список приложений можно просмотреть, но кнопки ограничения неактивны.",
                        color = SfColors.Warning
                    )
                }
            }
            item(key = "bg-info") {
                SectionCard(title = "Фон и автозапуск") {
                    Text(
                        text = "Ограничение фона выставляет AppOps RUN_IN_BACKGROUND и RUN_ANY_IN_BACKGROUND в ignore и сразу останавливает приложение: оно не может работать в фоне и запускаться фоновыми триггерами. Для мессенджеров и будильников ограничение может отключить уведомления. На MIUI/HyperOS дополнительно отключите «Автозапуск» в настройках приложения.",
                        color = SfColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    SfButton(
                        text = "Обновить список",
                        onClick = onLoadBackground,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !processes.bgLoading && !processes.actionBusy,
                        kind = ButtonKind.SECONDARY,
                        loading = processes.bgLoading
                    )
                    if (processes.actionBusy) {
                        LoadingRow("Применение ограничения…")
                    }
                }
            }
            if (processes.bgLoading && processes.bgApps.isEmpty()) {
                item(key = "bg-loading") {
                    LoadingRow("Чтение списка приложений…", modifier = Modifier.padding(vertical = 12.dp))
                }
            }
            if (processes.bgLoaded && processes.bgApps.isEmpty() && !processes.bgLoading) {
                item(key = "bg-empty") {
                    EmptyState(
                        title = "Приложений не найдено",
                        text = "Не удалось получить список приложений с иконкой в лаунчере."
                    )
                }
            }
            items(
                items = processes.bgApps,
                key = { "bg-${it.packageName}" }
            ) { app ->
                BackgroundAppRow(
                    app = app,
                    hasAccess = hasAccess,
                    actionBusy = processes.actionBusy,
                    onSetRestricted = { restrict -> onSetRestricted(app.packageName, restrict) },
                    onOpenInfo = { onOpenAppInfo(app.packageName) }
                )
            }
        }
    }
}

@Composable
private fun ProcessTabs(
    selected: Int,
    processCount: Int,
    backgroundCount: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChoiceChip(
            label = "Процессы ($processCount)",
            selected = selected == 0,
            onClick = { onSelect(0) }
        )
        ChoiceChip(
            label = "Фон и автозапуск ($backgroundCount)",
            selected = selected == 1,
            onClick = { onSelect(1) }
        )
    }
}

@Composable
private fun ProcessesSummaryCard(
    processes: ProcessesState,
    device: com.systemforge.cleaner.data.model.DeviceInfo,
    onRefresh: () -> Unit
) {
    val ramFraction = if (device.totalRam > 0L) {
        device.ramUsed.toFloat() / device.totalRam.toFloat()
    } else {
        0f
    }
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Оперативная память",
                    color = SfColors.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "${formatBytes(device.ramUsed)} / ${formatBytes(device.totalRam)}",
                    color = SfColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            SfButton(
                text = "Обновить",
                onClick = onRefresh,
                enabled = !processes.loading && !processes.actionBusy,
                kind = ButtonKind.SECONDARY,
                loading = processes.loading
            )
        }
        ProgressLine(fraction = ramFraction)
        KeyValueRow(
            label = "Процессов",
            value = "${processes.totalCount} · сумма RSS ${formatBytes(processes.totalRssKb)}"
        )
        KeyValueRow(
            label = "В списке",
            value = "${processes.items.size} крупнейших"
        )
        if (processes.actionBusy) {
            LoadingRow("Выполнение команды…")
        }
    }
}

@Composable
private fun ProcessRow(
    item: ProcessItem,
    hasAccess: Boolean,
    actionBusy: Boolean,
    onKill: () -> Unit,
    onOpenInfo: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SfColors.Surface1,
        border = BorderStroke(1.dp, SfColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        color = SfColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "PID ${item.pid} · ${item.user}",
                        color = SfColors.TextTertiary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (item.packageName != null) {
                        Text(
                            text = item.packageName,
                            color = SfColors.TextTertiary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatBytes(item.rssBytes),
                        color = SfColors.Mint,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ОЗУ",
                        color = SfColors.TextTertiary,
                        fontSize = 10.sp
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SfButton(
                    text = "Остановить",
                    onClick = onKill,
                    enabled = hasAccess && !actionBusy,
                    kind = ButtonKind.DANGER
                )
                if (item.packageName != null) {
                    SfButton(
                        text = "Настройки",
                        onClick = onOpenInfo,
                        kind = ButtonKind.GHOST
                    )
                }
            }
        }
    }
}

@Composable
private fun BackgroundAppRow(
    app: BackgroundApp,
    hasAccess: Boolean,
    actionBusy: Boolean,
    onSetRestricted: (Boolean) -> Unit,
    onOpenInfo: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SfColors.Surface1,
        border = BorderStroke(1.dp, SfColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        color = SfColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        color = SfColors.TextTertiary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (app.running) {
                        StatusBadge(text = "Работает", color = SfColors.Mint)
                    }
                    if (app.restricted) {
                        StatusBadge(text = "Фон ограничен", color = SfColors.Warning)
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (app.restricted) {
                    SfButton(
                        text = "Снять ограничение",
                        onClick = { onSetRestricted(false) },
                        enabled = hasAccess && !actionBusy,
                        kind = ButtonKind.SECONDARY
                    )
                } else {
                    SfButton(
                        text = "Ограничить фон",
                        onClick = { onSetRestricted(true) },
                        enabled = hasAccess && !actionBusy,
                        kind = ButtonKind.SECONDARY
                    )
                }
                SfButton(
                    text = "Настройки",
                    onClick = onOpenInfo,
                    kind = ButtonKind.GHOST
                )
            }
        }
    }
}
