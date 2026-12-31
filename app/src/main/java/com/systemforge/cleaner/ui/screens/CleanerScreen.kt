package com.systemforge.cleaner.ui.screens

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.systemforge.cleaner.data.model.AppUiState
import com.systemforge.cleaner.data.model.SafState
import com.systemforge.cleaner.data.model.StorageState
import com.systemforge.cleaner.ui.components.ButtonKind
import com.systemforge.cleaner.ui.components.InfoBanner
import com.systemforge.cleaner.ui.components.LoadingRow
import com.systemforge.cleaner.ui.components.ScreenHeader
import com.systemforge.cleaner.ui.components.SectionCard
import com.systemforge.cleaner.ui.components.SfButton
import com.systemforge.cleaner.ui.components.StatBlock
import com.systemforge.cleaner.ui.theme.SfColors
import com.systemforge.cleaner.util.formatBytes

@Composable
fun CleanerScreen(
    ui: AppUiState,
    onScanStorage: () -> Unit,
    onCleanCaches: () -> Unit,
    onCleanEmpty: () -> Unit,
    onCleanOrphans: () -> Unit,
    onCleanResidual: () -> Unit,
    onCleanAll: () -> Unit,
    onPickSafFolder: () -> Unit,
    onScanSaf: () -> Unit,
    onCleanSaf: () -> Unit,
    onClearSafTree: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Очистка",
                subtitle = "Кэш приложений, пустые папки и остатки в Android/data"
            )
        }
        if (!ui.engine.hasPrivilegedAccess) {
            item(key = "no-access") {
                InfoBanner(
                    text = "Для очистки Android/data, кэша приложений и осиротевших папок нужен Shizuku или Root. Без них доступна только SAF-очистка выбранной папки (ниже).",
                    color = SfColors.Warning
                )
            }
        }
        item(key = "privileged") {
            PrivilegedCleanCard(
                storage = ui.storage,
                hasAccess = ui.engine.hasPrivilegedAccess,
                onScan = onScanStorage,
                onCleanCaches = onCleanCaches,
                onCleanEmpty = onCleanEmpty,
                onCleanOrphans = onCleanOrphans,
                onCleanResidual = onCleanResidual,
                onCleanAll = onCleanAll
            )
        }
        item(key = "saf") {
            SafCleanCard(
                saf = ui.saf,
                onPickFolder = onPickSafFolder,
                onScan = onScanSaf,
                onClean = onCleanSaf,
                onClearTree = onClearSafTree
            )
        }
    }
}

@Composable
private fun PrivilegedCleanCard(
    storage: StorageState,
    hasAccess: Boolean,
    onScan: () -> Unit,
    onCleanCaches: () -> Unit,
    onCleanEmpty: () -> Unit,
    onCleanOrphans: () -> Unit,
    onCleanResidual: () -> Unit,
    onCleanAll: () -> Unit
) {
    val idle = !storage.scanning && !storage.cleaning
    val canClean = hasAccess && idle

    SectionCard(title = "Кэш и мусор (Shizuku / Root)") {
        Text(
            text = "Сканирует внешний кэш приложений в /sdcard/Android/data, пустые папки, осиротевшие каталоги без установленного пакета и временные файлы .tmp, .temp, .log. Кэш внутренних данных чистится командой pm trim-caches.",
            color = SfColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        SfButton(
            text = if (storage.scanned) "Сканировать заново" else "Сканировать хранилище",
            onClick = onScan,
            modifier = Modifier.fillMaxWidth(),
            enabled = hasAccess && idle,
            kind = ButtonKind.PRIMARY,
            loading = storage.scanning
        )

        if (storage.scanning) {
            LoadingRow("Сканирование Android/data и кэша…")
        }
        if (storage.cleaning) {
            LoadingRow("Очистка…")
        }

        storage.lastScanError?.let { error ->
            InfoBanner(text = "Ошибка сканирования: $error", color = SfColors.Error)
        }

        if (!storage.cleaning && storage.lastCleanSummary != null) {
            InfoBanner(
                text = storage.lastCleanSummary,
                color = if (storage.lastCleanSummary.startsWith("Ошибка")) SfColors.Error else SfColors.Mint
            )
        }

        if (storage.scanned && storage.privilegedScan && storage.lastScanError == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBlock(
                    label = "Кэш приложений",
                    value = formatBytes(storage.cacheBytes),
                    hint = "папок: ${storage.cacheDirCount}",
                    modifier = Modifier.weight(1f)
                )
                StatBlock(
                    label = "Пустые папки",
                    value = storage.emptyDirCount.toString(),
                    hint = "каталогов",
                    modifier = Modifier.weight(1f),
                    accent = if (storage.emptyDirCount > 0) SfColors.Warning else SfColors.Mint
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBlock(
                    label = "Осиротевшие",
                    value = storage.orphanCount.toString(),
                    hint = formatBytes(storage.orphanBytes),
                    modifier = Modifier.weight(1f),
                    accent = if (storage.orphanCount > 0) SfColors.Warning else SfColors.Mint
                )
                StatBlock(
                    label = "Временные файлы",
                    value = storage.residualCount.toString(),
                    hint = "tmp / temp / log",
                    modifier = Modifier.weight(1f),
                    accent = if (storage.residualCount > 0) SfColors.Warning else SfColors.Mint
                )
            }

            if (!storage.hasAnythingToClean) {
                InfoBanner(
                    text = "Мусор не найден: внешний кэш, пустые и осиротевшие папки, временные файлы отсутствуют.",
                    color = SfColors.Mint
                )
            } else {
                if (storage.cacheDirs.isNotEmpty()) {
                    PreviewList(
                        title = "Крупнейший кэш",
                        lines = storage.cacheDirs.take(4).map { "${formatBytes(it.sizeBytes)} · ${it.path}" },
                        total = storage.cacheDirs.size
                    )
                }
                if (storage.orphanDirs.isNotEmpty()) {
                    PreviewList(
                        title = "Осиротевшие папки",
                        lines = storage.orphanDirs.take(4).map { "${formatBytes(it.sizeBytes)} · ${it.path}" },
                        total = storage.orphanDirs.size
                    )
                }
                if (storage.emptyDirs.isNotEmpty()) {
                    PreviewList(
                        title = "Пустые папки",
                        lines = storage.emptyDirs.take(4),
                        total = storage.emptyDirs.size
                    )
                }
                if (storage.residualFiles.isNotEmpty()) {
                    PreviewList(
                        title = "Временные файлы",
                        lines = storage.residualFiles.take(4),
                        total = storage.residualFiles.size
                    )
                }

                SfButton(
                    text = "Очистить всё найденное",
                    onClick = onCleanAll,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canClean,
                    kind = ButtonKind.PRIMARY
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SfButton(
                        text = "Кэш",
                        onClick = onCleanCaches,
                        modifier = Modifier.weight(1f),
                        enabled = canClean && storage.cacheDirCount > 0,
                        kind = ButtonKind.SECONDARY
                    )
                    SfButton(
                        text = "Пустые папки",
                        onClick = onCleanEmpty,
                        modifier = Modifier.weight(1f),
                        enabled = canClean && storage.emptyDirCount > 0,
                        kind = ButtonKind.SECONDARY
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SfButton(
                        text = "Осиротевшие",
                        onClick = onCleanOrphans,
                        modifier = Modifier.weight(1f),
                        enabled = canClean && storage.orphanCount > 0,
                        kind = ButtonKind.SECONDARY
                    )
                    SfButton(
                        text = "Временные",
                        onClick = onCleanResidual,
                        modifier = Modifier.weight(1f),
                        enabled = canClean && storage.residualCount > 0,
                        kind = ButtonKind.SECONDARY
                    )
                }
            }
        } else if (!storage.scanned && idle && hasAccess) {
            Text(
                text = "Нажмите «Сканировать хранилище», чтобы оценить объём мусора. Очистка выполняется только после подтверждения сканированием.",
                color = SfColors.TextTertiary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun PreviewList(
    title: String,
    lines: List<String>,
    total: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            color = SfColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        lines.forEach { line ->
            Text(
                text = line,
                color = SfColors.TextTertiary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (total > lines.size) {
            Text(
                text = "…и ещё ${total - lines.size}",
                color = SfColors.TextTertiary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun SafCleanCard(
    saf: SafState,
    onPickFolder: () -> Unit,
    onScan: () -> Unit,
    onClean: () -> Unit,
    onClearTree: () -> Unit
) {
    val busy = saf.scanning || saf.cleaning

    SectionCard(title = "SAF-очистка без Root") {
        Text(
            text = "Выберите папку через системный диалог (например, Download или папку мессенджера). Внутри неё будут удалены вложенные папки cache, code_cache, .cache, .thumbnails вместе с содержимым и пустые папки. Сама выбранная папка не удаляется. На Android 11+ системный диалог не позволяет выбрать Android/data — для него нужен Shizuku или Root.",
            color = SfColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        if (saf.treeUri == null) {
            SfButton(
                text = "Выбрать папку",
                onClick = onPickFolder,
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                kind = ButtonKind.PRIMARY
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Выбранная папка",
                    color = SfColors.TextTertiary,
                    fontSize = 11.sp
                )
                Text(
                    text = saf.treeName.ifBlank { "Папка" },
                    color = SfColors.Mint,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = saf.treeUri,
                    color = SfColors.TextTertiary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SfButton(
                    text = "Сканировать",
                    onClick = onScan,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    kind = ButtonKind.SECONDARY,
                    loading = saf.scanning
                )
                SfButton(
                    text = "Очистить",
                    onClick = onClean,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    kind = ButtonKind.DANGER,
                    loading = saf.cleaning
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SfButton(
                    text = "Другая папка",
                    onClick = onPickFolder,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    kind = ButtonKind.GHOST
                )
                SfButton(
                    text = "Забыть папку",
                    onClick = onClearTree,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    kind = ButtonKind.GHOST
                )
            }

            if (saf.scanning) {
                LoadingRow("Сканирование выбранной папки…")
            }
            if (saf.cleaning) {
                LoadingRow("Очистка выбранной папки…")
            }

            saf.scan?.let { result ->
                if (result.error != null) {
                    InfoBanner(text = "Ошибка: ${result.error}", color = SfColors.Error)
                } else {
                    val suffix = buildString {
                        if (result.truncated) append(" Достигнут лимит обхода: учтена только часть папок.")
                        if (result.failed > 0) append(" Не удалось прочитать объектов: ${result.failed}.")
                    }
                    InfoBanner(
                        text = "Найдено: папок кэша — ${result.cacheDirs}, файлов — ${result.cacheFiles} (${formatBytes(result.cacheBytes)}), пустых папок — ${result.emptyDirs}.$suffix",
                        color = SfColors.Info
                    )
                }
            }

            saf.lastCleanMessage?.let { message ->
                InfoBanner(
                    text = message,
                    color = if (message.startsWith("Ошибка")) SfColors.Error else SfColors.Mint
                )
            }
        }
    }
}
