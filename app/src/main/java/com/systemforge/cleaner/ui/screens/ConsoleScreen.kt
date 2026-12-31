package com.systemforge.cleaner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.systemforge.cleaner.data.AdbScriptBuilder
import com.systemforge.cleaner.data.DebloatCatalog
import com.systemforge.cleaner.data.LogEntry
import com.systemforge.cleaner.data.LogStatus
import com.systemforge.cleaner.data.model.AppUiState
import com.systemforge.cleaner.data.model.PackageStatus
import com.systemforge.cleaner.data.model.RiskLevel
import com.systemforge.cleaner.ui.components.ButtonKind
import com.systemforge.cleaner.ui.components.EmptyState
import com.systemforge.cleaner.ui.components.LoadingRow
import com.systemforge.cleaner.ui.components.ScreenHeader
import com.systemforge.cleaner.ui.components.ScriptDialog
import com.systemforge.cleaner.ui.components.SectionCard
import com.systemforge.cleaner.ui.components.SfButton
import com.systemforge.cleaner.ui.components.StatusBadge
import com.systemforge.cleaner.ui.theme.SfColors
import com.systemforge.cleaner.util.formatClockTime
import com.systemforge.cleaner.util.formatDuration

@Composable
fun ConsoleScreen(
    ui: AppUiState,
    logs: List<LogEntry>,
    onClearLog: () -> Unit
) {
    var dialogTitle by remember { mutableStateOf("") }
    var dialogScript by remember { mutableStateOf<String?>(null) }

    val activeSafePackages = remember(ui.debloat.states) {
        val states = ui.debloat.states
        val installed = DebloatCatalog.packages
            .filter { pkg ->
                pkg.risk == RiskLevel.SAFE &&
                    (states[pkg.packageName] == PackageStatus.ACTIVE || states[pkg.packageName] == PackageStatus.DISABLED)
            }
            .map { it.packageName }
        if (installed.isNotEmpty()) {
            installed
        } else {
            DebloatCatalog.packages.filter { it.risk == RiskLevel.SAFE }.map { it.packageName }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Консоль",
                subtitle = "Журнал команд в реальном времени и ADB-фолбэк"
            )
        }

        item(key = "adb") {
            SectionCard(title = "ADB-фолбэк для ПК") {
                Text(
                    text = "Если Shizuku и Root недоступны, приложение не может выполнять привилегированные команды на телефоне. Скопируйте готовый скрипт и выполните его на компьютере с установленным adb: телефон подключён по USB, в настройках разработчика включена отладка по USB.",
                    color = SfColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                SfButton(
                    text = "Скрипт быстрой оптимизации",
                    onClick = {
                        dialogTitle = "ADB-скрипт оптимизации"
                        dialogScript = AdbScriptBuilder.optimizeScript(DebloatCatalog.forceStopCandidates)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.SECONDARY
                )
                SfButton(
                    text = "Скрипт деблоата (${activeSafePackages.size} пакетов)",
                    onClick = {
                        dialogTitle = "ADB-скрипт деблоата"
                        dialogScript = AdbScriptBuilder.uninstallScript(activeSafePackages)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.SECONDARY
                )
            }
        }

        item(key = "log-title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Журнал команд",
                    color = SfColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                SfButton(
                    text = "Очистить",
                    onClick = onClearLog,
                    enabled = logs.isNotEmpty(),
                    kind = ButtonKind.GHOST
                )
            }
        }

        if (logs.isEmpty()) {
            item(key = "log-empty") {
                EmptyState(
                    title = "Журнал пуст",
                    text = "Здесь появятся shell-команды: сканирование пакетов, очистка, остановка процессов и оптимизация. Каждая запись показывает статус, время выполнения, код выхода и вывод команды."
                )
            }
        } else {
            items(
                items = logs.asReversed(),
                key = { "log-${it.id}" }
            ) { entry ->
                LogEntryCard(entry = entry)
            }
        }
    }

    dialogScript?.let { script ->
        ScriptDialog(
            title = dialogTitle,
            script = script,
            onDismiss = { dialogScript = null }
        )
    }
}

@Composable
private fun LogEntryCard(entry: LogEntry) {
    val color = when (entry.status) {
        LogStatus.RUNNING -> SfColors.Info
        LogStatus.SUCCESS -> SfColors.Mint
        LogStatus.FAILED -> SfColors.Error
        LogStatus.INFO -> SfColors.TextSecondary
    }
    val label = when (entry.status) {
        LogStatus.RUNNING -> "Выполняется"
        LogStatus.SUCCESS -> "Успешно"
        LogStatus.FAILED -> "Ошибка"
        LogStatus.INFO -> "Инфо"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SfColors.Surface1,
        border = BorderStroke(1.dp, SfColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(text = label, color = color)
                if (entry.status == LogStatus.INFO) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Text(
                        text = entry.engine.title,
                        color = SfColors.TextTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = formatClockTime(entry.timestamp),
                    color = SfColors.TextTertiary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = entry.command,
                color = SfColors.TextPrimary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis
            )

            if (entry.status == LogStatus.RUNNING) {
                LoadingRow("Команда выполняется…")
            } else if (entry.status != LogStatus.INFO) {
                Text(
                    text = "код выхода: ${entry.exitCode ?: "—"} · ${formatDuration(entry.durationMs)}",
                    color = SfColors.TextTertiary,
                    fontSize = 10.sp
                )
            }

            if (entry.output.isNotBlank() && entry.output != "(нет вывода)") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = SfColors.Background,
                    border = BorderStroke(1.dp, SfColors.Border)
                ) {
                    Text(
                        text = entry.output,
                        color = if (entry.status == LogStatus.FAILED) {
                            SfColors.Error.copy(alpha = 0.9f)
                        } else {
                            SfColors.TextSecondary
                        },
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}
