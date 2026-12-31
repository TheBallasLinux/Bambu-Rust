package com.systemforge.cleaner.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.systemforge.cleaner.data.DebloatCatalog
import com.systemforge.cleaner.data.ShellExecutor
import com.systemforge.cleaner.data.model.AppUiState
import com.systemforge.cleaner.data.model.DeviceInfo
import com.systemforge.cleaner.data.model.DebloatState
import com.systemforge.cleaner.data.model.EngineStatus
import com.systemforge.cleaner.data.model.EngineType
import com.systemforge.cleaner.data.model.OptimizeState
import com.systemforge.cleaner.data.model.PackageStatus
import com.systemforge.cleaner.data.model.RiskLevel
import com.systemforge.cleaner.ui.AppTab
import com.systemforge.cleaner.ui.components.ButtonKind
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
fun OverviewScreen(
    ui: AppUiState,
    onRefreshEngine: () -> Unit,
    onRequestShizuku: () -> Unit,
    onRefreshDevice: () -> Unit,
    onOptimize: () -> Unit,
    onOpenTab: (AppTab) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "SystemForge",
                subtitle = "Системный чистильщик и оптимизатор"
            )
        }
        item {
            EngineCard(
                engine = ui.engine,
                onRefreshEngine = onRefreshEngine,
                onRequestShizuku = onRequestShizuku
            )
        }
        item {
            OptimizeCard(
                optimize = ui.optimize,
                hasAccess = ui.engine.hasPrivilegedAccess,
                onOptimize = onOptimize
            )
        }
        item {
            ResourcesCard(device = ui.device, onRefreshDevice = onRefreshDevice)
        }
        item {
            DeviceCard(device = ui.device)
        }
        item {
            DebloatSummaryCard(debloat = ui.debloat, onOpenTab = onOpenTab)
        }
        item {
            Text(
                text = "Все операции выполняются локально на устройстве. Приложение не содержит рекламы и не собирает статистику.",
                color = SfColors.TextTertiary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun EngineCard(
    engine: EngineStatus,
    onRefreshEngine: () -> Unit,
    onRequestShizuku: () -> Unit
) {
    val context = LocalContext.current
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Движок выполнения",
                color = SfColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (engine.checking) {
                StatusBadge(text = "Проверка…", color = SfColors.Info)
            } else {
                StatusBadge(
                    text = engine.active.title,
                    color = if (engine.hasPrivilegedAccess) SfColors.Mint else SfColors.Warning
                )
            }
        }

        if (engine.checking) {
            LoadingRow("Проверка Shizuku и Root…")
            return@SectionCard
        }

        val description = when (engine.active) {
            EngineType.SHIZUKU ->
                "Команды выполняются через Shizuku с правами shell (UID 2000). Удаление пакетов, очистка Android/data, остановка процессов и оптимизация доступны без Root."
            EngineType.ROOT ->
                "Shizuku не активен — используется Root (su). Команды выполняются с максимальными правами, действуйте внимательно."
            EngineType.NONE ->
                "Привилегированного доступа нет. Удаление системных пакетов, очистка Android/data и остановка процессов недоступны. Работают каталог деблоата с описаниями, экспорт ADB-команд для ПК, SAF-очистка выбранной папки и журнал команд."
        }
        Text(
            text = description,
            color = SfColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        val shizukuLine = buildList {
            add(if (engine.shizukuInstalled) "установлен" else "не установлен")
            if (engine.shizukuBinderAlive) add("сервис запущен")
            if (engine.shizukuPermissionGranted) add("разрешение выдано")
        }.joinToString(" · ")
        KeyValueRow(
            label = "Shizuku",
            value = shizukuLine,
            valueColor = if (engine.active == EngineType.SHIZUKU) SfColors.Mint else SfColors.TextSecondary
        )
        KeyValueRow(
            label = "Root (su)",
            value = if (engine.rootAvailable) "доступен" else "недоступен",
            valueColor = if (engine.rootAvailable) SfColors.Mint else SfColors.TextTertiary
        )

        if (!engine.hasPrivilegedAccess) {
            when {
                !engine.shizukuInstalled -> InfoBanner(
                    text = "Shizuku не установлен. Установите приложение Shizuku (Google Play или GitHub), запустите сервис через беспроводную отладку или Root и выдайте разрешение.",
                    color = SfColors.Warning
                )

                !engine.shizukuBinderAlive -> InfoBanner(
                    text = "Shizuku установлен, но сервис не запущен. Запустите Shizuku (беспроводная отладка или Root), затем нажмите «Проверить снова».",
                    color = SfColors.Warning
                )

                !engine.shizukuPermissionGranted -> InfoBanner(
                    text = "Shizuku запущен. Выдайте SystemForge разрешение — после этого все функции станут доступны.",
                    color = SfColors.Info
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                engine.shizukuInstalled && engine.shizukuBinderAlive && !engine.shizukuPermissionGranted -> {
                    SfButton(
                        text = "Разрешить в Shizuku",
                        onClick = onRequestShizuku,
                        modifier = Modifier.weight(1f),
                        kind = ButtonKind.PRIMARY
                    )
                    SfButton(
                        text = "Проверить снова",
                        onClick = onRefreshEngine,
                        modifier = Modifier.weight(1f),
                        kind = ButtonKind.SECONDARY
                    )
                }

                !engine.shizukuInstalled -> {
                    SfButton(
                        text = "Установить Shizuku",
                        onClick = { openShizukuPage(context) },
                        modifier = Modifier.weight(1f),
                        kind = ButtonKind.PRIMARY
                    )
                    SfButton(
                        text = "Проверить снова",
                        onClick = onRefreshEngine,
                        modifier = Modifier.weight(1f),
                        kind = ButtonKind.SECONDARY
                    )
                }

                else -> {
                    SfButton(
                        text = "Проверить снова",
                        onClick = onRefreshEngine,
                        modifier = Modifier.fillMaxWidth(),
                        kind = if (engine.hasPrivilegedAccess) ButtonKind.SECONDARY else ButtonKind.PRIMARY
                    )
                }
            }
        }
    }
}

private fun openShizukuPage(context: Context) {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=${ShellExecutor.SHIZUKU_PACKAGE}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun OptimizeCard(
    optimize: OptimizeState,
    hasAccess: Boolean,
    onOptimize: () -> Unit
) {
    SectionCard(title = "Быстрая оптимизация") {
        Text(
            text = "Один запуск: очистка кэша, остановка фоновых процессов и рекламных служб, TRIM накопителя и dexopt. Ошибка отдельного шага не прерывает остальные.",
            color = SfColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        if (optimize.running) {
            LoadingRow(optimize.status ?: "Выполняется…")
        }
        if (!optimize.running) {
            optimize.lastSummary?.let { summary ->
                val ok = summary.startsWith("Готово")
                InfoBanner(
                    text = summary,
                    color = if (ok) SfColors.Mint else SfColors.Warning
                )
            }
        }
        if (!hasAccess) {
            InfoBanner(
                text = "Требуется Shizuku или Root. Без них скопируйте ADB-скрипт оптимизации в разделе «Консоль».",
                color = SfColors.Warning
            )
        }
        SfButton(
            text = if (optimize.running) "Оптимизация…" else "Оптимизировать",
            onClick = onOptimize,
            modifier = Modifier.fillMaxWidth(),
            enabled = hasAccess && !optimize.running,
            kind = ButtonKind.PRIMARY,
            loading = optimize.running
        )
    }
}

@Composable
private fun ResourcesCard(
    device: DeviceInfo,
    onRefreshDevice: () -> Unit
) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ресурсы устройства",
                color = SfColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            SfButton(
                text = "Обновить",
                onClick = onRefreshDevice,
                kind = ButtonKind.GHOST
            )
        }
        val ramFraction = if (device.totalRam > 0L) device.ramUsed.toFloat() / device.totalRam.toFloat() else 0f
        ResourceLine(
            label = "Оперативная память",
            value = "${formatBytes(device.ramUsed)} / ${formatBytes(device.totalRam)}",
            fraction = ramFraction,
            color = SfColors.Mint
        )
        val storageFraction = if (device.totalStorage > 0L) device.storageUsed.toFloat() / device.totalStorage.toFloat() else 0f
        ResourceLine(
            label = "Накопитель",
            value = "${formatBytes(device.storageUsed)} / ${formatBytes(device.totalStorage)}",
            fraction = storageFraction,
            color = SfColors.Info
        )
        val batteryColor = if (device.batteryPercent <= 20) SfColors.Warning else SfColors.Mint
        ResourceLine(
            label = "Батарея",
            value = "${device.batteryPercent}%" + if (device.charging) " · зарядка идёт" else "",
            fraction = device.batteryPercent / 100f,
            color = batteryColor
        )
    }
}

@Composable
private fun ResourceLine(
    label: String,
    value: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KeyValueRow(label = label, value = value, valueColor = color)
        ProgressLine(fraction = fraction, color = color)
    }
}

@Composable
private fun DeviceCard(device: DeviceInfo) {
    SectionCard(title = "Устройство") {
        KeyValueRow(
            label = "Модель",
            value = "${device.manufacturer} ${device.model}".trim().ifBlank { "—" }
        )
        KeyValueRow(
            label = "Система",
            value = device.oemSkin.ifBlank { "Android ${device.androidRelease}" }
        )
        KeyValueRow(
            label = "Android",
            value = "${device.androidRelease} (API ${device.sdkInt})"
        )
        KeyValueRow(
            label = "Архитектура",
            value = device.abis.ifBlank { "—" }
        )
    }
}

@Composable
private fun DebloatSummaryCard(
    debloat: DebloatState,
    onOpenTab: (AppTab) -> Unit
) {
    val total = DebloatCatalog.packages.size
    val safe = DebloatCatalog.packages.count { it.risk == RiskLevel.SAFE }
    val active = debloat.states.values.count { it == PackageStatus.ACTIVE }
    val disabled = debloat.states.values.count { it == PackageStatus.DISABLED }
    val removed = debloat.states.values.count { it == PackageStatus.REMOVED }

    SectionCard(title = "Деблоат") {
        val statusText = when {
            debloat.loaded && debloat.loadedWithPrivileges ->
                "На устройстве найдено: активных — $active, отключено — $disabled, удалено для пользователя 0 — $removed."
            debloat.loading -> "Загрузка статусов пакетов…"
            else -> "Статусы пакетов на устройстве доступны после подключения Shizuku или Root."
        }
        Text(
            text = "В каталоге $total пакетов, из них $safe с пометкой «Безопасно». $statusText",
            color = SfColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SfButton(
                text = "Открыть деблоат",
                onClick = { onOpenTab(AppTab.DEBLOAT) },
                modifier = Modifier.weight(1f),
                kind = ButtonKind.SECONDARY
            )
            SfButton(
                text = "ADB-скрипт",
                onClick = { onOpenTab(AppTab.CONSOLE) },
                modifier = Modifier.weight(1f),
                kind = ButtonKind.SECONDARY
            )
        }
    }
}
