package com.systemforge.cleaner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.systemforge.cleaner.data.AdbScriptBuilder
import com.systemforge.cleaner.data.DebloatCatalog
import com.systemforge.cleaner.data.model.AppUiState
import com.systemforge.cleaner.data.model.DebloatCategory
import com.systemforge.cleaner.data.model.DebloatPackage
import com.systemforge.cleaner.data.model.PackageStatus
import com.systemforge.cleaner.data.model.RiskLevel
import com.systemforge.cleaner.ui.components.ButtonKind
import com.systemforge.cleaner.ui.components.ChoiceChip
import com.systemforge.cleaner.ui.components.ConfirmDialog
import com.systemforge.cleaner.ui.components.EmptyState
import com.systemforge.cleaner.ui.components.InfoBanner
import com.systemforge.cleaner.ui.components.LoadingRow
import com.systemforge.cleaner.ui.components.RiskBadge
import com.systemforge.cleaner.ui.components.ScreenHeader
import com.systemforge.cleaner.ui.components.ScriptDialog
import com.systemforge.cleaner.ui.components.SectionCard
import com.systemforge.cleaner.ui.components.SfButton
import com.systemforge.cleaner.ui.components.StatusBadge
import com.systemforge.cleaner.ui.components.StatusBadgeForPackage
import com.systemforge.cleaner.ui.theme.SfColors

@Composable
fun DebloatScreen(
    ui: AppUiState,
    onRefresh: () -> Unit,
    onToggle: (String) -> Unit,
    onSelectSafe: (Collection<String>) -> Unit,
    onClearSelection: () -> Unit,
    onUninstall: () -> Unit,
    onDisable: () -> Unit,
    onRestore: (String) -> Unit
) {
    val debloat = ui.debloat
    LaunchedEffect(Unit) { onRefresh() }

    var query by rememberSaveable { mutableStateOf("") }
    var category by remember { mutableStateOf<DebloatCategory?>(null) }
    var showUninstallConfirm by remember { mutableStateOf(false) }
    var showDisableConfirm by remember { mutableStateOf(false) }
    var detailsPackage by remember { mutableStateOf<String?>(null) }
    var adbScript by remember { mutableStateOf<String?>(null) }

    val filtered = remember(query, category) {
        val q = query.trim().lowercase()
        DebloatCatalog.packages
            .filter { pkg ->
                (category == null || pkg.category == category) &&
                    (q.isEmpty() || pkg.title.lowercase().contains(q) || pkg.packageName.lowercase().contains(q))
            }
            .sortedWith(
                compareBy<DebloatPackage> { riskOrder(it.risk) }
                    .thenBy { it.category.ordinal }
                    .thenBy { it.title.lowercase() }
            )
    }
    val counts = remember {
        DebloatCatalog.packages.groupingBy { it.category }.eachCount()
    }

    val selectableSafe = filtered
        .filter { it.risk == RiskLevel.SAFE && debloat.states[it.packageName] == PackageStatus.ACTIVE }
        .map { it.packageName }
    val scriptPackages = if (debloat.selected.isNotEmpty()) {
        debloat.selected.toList().sorted()
    } else {
        selectableSafe
    }
    val selectedActiveOrDisabled = debloat.selected.count { pkg ->
        val status = debloat.states[pkg]
        status == PackageStatus.ACTIVE || status == PackageStatus.DISABLED
    }
    val selectedActive = debloat.selected.count { debloat.states[it] == PackageStatus.ACTIVE }
    val canAct = ui.engine.hasPrivilegedAccess && !debloat.busy

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Деблоат",
                subtitle = "Системные пакеты: удаление и отключение для пользователя 0",
                actions = {
                    SfButton(
                        text = "Обновить",
                        onClick = onRefresh,
                        enabled = !debloat.loading && !debloat.busy,
                        kind = ButtonKind.GHOST
                    )
                }
            )
        }

        if (debloat.loaded && !debloat.loadedWithPrivileges) {
            item(key = "banner-no-privileges") {
                InfoBanner(
                    text = "Нет привилегированного доступа: статусы определены приблизительно, уже удалённые для пользователя 0 пакеты не видны. Для удаления и отключения скопируйте ADB-скрипт и выполните его на ПК.",
                    color = SfColors.Warning
                )
            }
        }
        debloat.error?.takeIf { !it.startsWith("Нет привилегированного доступа") }?.let { error ->
            item(key = "banner-error") {
                InfoBanner(text = "Ошибка чтения статусов: $error", color = SfColors.Warning)
            }
        }

        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Поиск: название или пакет",
                        color = SfColors.TextTertiary,
                        fontSize = 14.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SfColors.TextPrimary,
                    unfocusedTextColor = SfColors.TextPrimary,
                    focusedContainerColor = SfColors.Surface1,
                    unfocusedContainerColor = SfColors.Surface1,
                    cursorColor = SfColors.Mint,
                    focusedBorderColor = SfColors.Mint,
                    unfocusedBorderColor = SfColors.Border,
                    focusedPlaceholderColor = SfColors.TextTertiary,
                    unfocusedPlaceholderColor = SfColors.TextTertiary
                )
            )
        }

        item(key = "categories") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoiceChip(
                    label = "Все (${DebloatCatalog.packages.size})",
                    selected = category == null,
                    onClick = { category = null }
                )
                DebloatCategory.entries.forEach { cat ->
                    ChoiceChip(
                        label = "${cat.title} (${counts[cat] ?: 0})",
                        selected = category == cat,
                        onClick = { category = if (category == cat) null else cat }
                    )
                }
            }
        }

        item(key = "toolbar") {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Показано: ${filtered.size} из ${DebloatCatalog.packages.size}",
                        color = SfColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    when {
                        debloat.loading -> LoadingRow("Загрузка…")
                        debloat.loadedWithPrivileges -> StatusBadge("Статусы точные", SfColors.Mint)
                        debloat.loaded -> StatusBadge("Без прав", SfColors.Warning)
                    }
                }

                if (debloat.selected.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Выбрано: ${debloat.selected.size}",
                            color = SfColors.Mint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        SfButton(
                            text = "Снять выбор",
                            onClick = onClearSelection,
                            enabled = !debloat.busy,
                            kind = ButtonKind.GHOST
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SfButton(
                        text = "Выбрать безопасные",
                        onClick = { onSelectSafe(selectableSafe) },
                        modifier = Modifier.weight(1f),
                        enabled = selectableSafe.isNotEmpty() && !debloat.busy,
                        kind = ButtonKind.SECONDARY
                    )
                    SfButton(
                        text = "ADB-скрипт",
                        onClick = { adbScript = AdbScriptBuilder.uninstallScript(scriptPackages) },
                        modifier = Modifier.weight(1f),
                        enabled = scriptPackages.isNotEmpty() && !debloat.busy,
                        kind = ButtonKind.SECONDARY
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SfButton(
                        text = "Удалить ($selectedActiveOrDisabled)",
                        onClick = { showUninstallConfirm = true },
                        modifier = Modifier.weight(1f),
                        enabled = canAct && selectedActiveOrDisabled > 0,
                        kind = ButtonKind.DANGER
                    )
                    SfButton(
                        text = "Отключить ($selectedActive)",
                        onClick = { showDisableConfirm = true },
                        modifier = Modifier.weight(1f),
                        enabled = canAct && selectedActive > 0,
                        kind = ButtonKind.SECONDARY
                    )
                }

                if (debloat.busy) {
                    LoadingRow("Выполнение команд…")
                } else if (debloat.loading && !debloat.loaded) {
                    LoadingRow("Чтение статусов пакетов…")
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "Ничего не найдено",
                    text = "Измените поисковый запрос или выберите другую категорию."
                )
            }
        }

        items(items = filtered, key = { it.packageName }) { pkg ->
            val status = debloat.states[pkg.packageName] ?: PackageStatus.UNKNOWN
            PackageRow(
                pkg = pkg,
                status = status,
                selected = pkg.packageName in debloat.selected,
                hasAccess = ui.engine.hasPrivilegedAccess,
                busy = debloat.busy || debloat.loading,
                onToggle = { onToggle(pkg.packageName) },
                onDetails = { detailsPackage = pkg.packageName },
                onRestore = { onRestore(pkg.packageName) }
            )
        }
    }

    if (showUninstallConfirm) {
        ConfirmDialog(
            title = "Удалить для пользователя 0?",
            text = "Будет удалено для пользователя 0: $selectedActiveOrDisabled. Системные APK и данные сохраняются — пакет можно вернуть кнопкой «Вернуть» или командой pm install-existing. Продолжить?",
            confirmText = "Удалить",
            danger = true,
            onConfirm = {
                showUninstallConfirm = false
                onUninstall()
            },
            onDismiss = { showUninstallConfirm = false }
        )
    }

    if (showDisableConfirm) {
        ConfirmDialog(
            title = "Отключить пакеты?",
            text = "Будет отключено для пользователя 0: $selectedActive. Отключённые пакеты перестают работать, но их можно включить обратно кнопкой «Включить». Продолжить?",
            confirmText = "Отключить",
            onConfirm = {
                showDisableConfirm = false
                onDisable()
            },
            onDismiss = { showDisableConfirm = false }
        )
    }

    adbScript?.let { script ->
        ScriptDialog(
            title = "ADB-скрипт для ПК",
            script = script,
            onDismiss = { adbScript = null }
        )
    }

    detailsPackage?.let { pkgName ->
        DebloatCatalog.byPackage[pkgName]?.let { pkg ->
            PackageDetailsDialog(
                pkg = pkg,
                status = debloat.states[pkgName] ?: PackageStatus.UNKNOWN,
                onDismiss = { detailsPackage = null }
            )
        }
    }
}

private fun riskOrder(risk: RiskLevel): Int = when (risk) {
    RiskLevel.SAFE -> 0
    RiskLevel.CAUTION -> 1
    RiskLevel.UNSAFE -> 2
}

@Composable
private fun PackageRow(
    pkg: DebloatPackage,
    status: PackageStatus,
    selected: Boolean,
    hasAccess: Boolean,
    busy: Boolean,
    onToggle: () -> Unit,
    onDetails: () -> Unit,
    onRestore: () -> Unit
) {
    val canSelect = pkg.risk != RiskLevel.UNSAFE &&
        (status == PackageStatus.ACTIVE || status == PackageStatus.DISABLED) && !busy
    val canRestore = hasAccess && !busy &&
        (status == PackageStatus.DISABLED || status == PackageStatus.REMOVED)

    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onDetails),
        shape = shape,
        color = SfColors.Surface1,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) SfColors.Mint.copy(alpha = 0.55f) else SfColors.Border
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
                enabled = canSelect,
                modifier = Modifier.padding(top = 2.dp),
                colors = CheckboxDefaults.colors(
                    checkedColor = SfColors.Mint,
                    uncheckedColor = SfColors.TextTertiary,
                    checkmarkColor = SfColors.OnMint
                )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = pkg.title,
                    color = SfColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 19.sp
                )
                Text(
                    text = pkg.packageName,
                    color = SfColors.TextTertiary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    RiskBadge(pkg.risk)
                    StatusBadgeForPackage(status)
                }
                Text(
                    text = pkg.description,
                    color = SfColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    SfButton(
                        text = "Подробнее",
                        onClick = onDetails,
                        kind = ButtonKind.GHOST
                    )
                    if (canRestore) {
                        SfButton(
                            text = if (status == PackageStatus.DISABLED) "Включить" else "Вернуть",
                            onClick = onRestore,
                            kind = ButtonKind.GHOST
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PackageDetailsDialog(
    pkg: DebloatPackage,
    status: PackageStatus,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SfColors.Surface2,
        titleContentColor = SfColors.TextPrimary,
        textContentColor = SfColors.TextSecondary,
        title = {
            Text(
                text = pkg.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 23.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = pkg.packageName,
                    color = SfColors.Mint,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RiskBadge(pkg.risk)
                    StatusBadgeForPackage(status)
                }
                Text(
                    text = "Категория: ${pkg.category.title}",
                    color = SfColors.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = pkg.description,
                    color = SfColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                if (pkg.risk == RiskLevel.UNSAFE) {
                    InfoBanner(
                        text = "Пакет защищён от удаления в SystemForge: его удаление или отключение может нарушить работу системы.",
                        color = SfColors.Error
                    )
                }
                Text(
                    text = "Команды для ADB (выполнять на ПК):",
                    color = SfColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                SelectionContainer {
                    Text(
                        text = "adb shell pm uninstall -k --user 0 ${pkg.packageName}\n" +
                            "adb shell pm disable-user --user 0 ${pkg.packageName}\n" +
                            "adb shell pm install-existing --user 0 ${pkg.packageName}",
                        color = SfColors.TextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Закрыть", color = SfColors.Mint, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
