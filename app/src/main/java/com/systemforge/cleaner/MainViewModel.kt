package com.systemforge.cleaner

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.systemforge.cleaner.data.DebloatCatalog
import com.systemforge.cleaner.data.DebloatSnapshot
import com.systemforge.cleaner.data.LogEntry
import com.systemforge.cleaner.data.ProcessSnapshot
import com.systemforge.cleaner.data.StorageScan
import com.systemforge.cleaner.data.SystemStatsReader
import com.systemforge.cleaner.data.effectiveSuccess
import com.systemforge.cleaner.data.model.AppUiState
import com.systemforge.cleaner.data.model.DebloatState
import com.systemforge.cleaner.data.model.EngineStatus
import com.systemforge.cleaner.data.model.EngineType
import com.systemforge.cleaner.data.model.OptimizeState
import com.systemforge.cleaner.data.model.PackageAction
import com.systemforge.cleaner.data.model.PackageStatus
import com.systemforge.cleaner.data.model.ProcessItem
import com.systemforge.cleaner.data.model.RiskLevel
import com.systemforge.cleaner.data.model.SafScanResult
import com.systemforge.cleaner.data.model.SafState
import com.systemforge.cleaner.data.shortError
import com.systemforge.cleaner.util.formatBytes
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Единая ViewModel приложения. Держит всё UI-состояние в одном StateFlow
 * и вызывает репозитории из [com.systemforge.cleaner.data.AppContainer].
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SystemForgeApp).container
    private val shell = container.shell
    private val settings = container.settings
    private val debloatRepository = container.debloatRepository
    private val storageRepository = container.storageRepository
    private val processRepository = container.processRepository
    private val safCleaner = container.safCleaner

    private val _ui = MutableStateFlow(AppUiState())
    val ui: StateFlow<AppUiState> = _ui.asStateFlow()

    val logs: StateFlow<List<LogEntry>> = shell.logger.entries

    private val _messages = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val engineMutex = Mutex()
    private val safMutex = Mutex()
    private var lastEngine: EngineType? = null

    init {
        restoreSafTree()
        refreshEngine(forceRootProbe = true)
        refreshDevice()
    }

    private fun notify(message: String) {
        _messages.tryEmit(message)
    }

    // ───────────────────────────── Движок ─────────────────────────────

    /**
     * Определяет активный движок. При смене движка перезагружает статусы пакетов,
     * чтобы каталог деблоата соответствовал новым правам.
     */
    fun refreshEngine(forceRootProbe: Boolean = false) {
        viewModelScope.launch {
            engineMutex.withLock {
                val status = runCatching { shell.detectEngine(forceRootProbe) }.getOrElse {
                    EngineStatus(active = EngineType.NONE, checking = false)
                }
                val previous = lastEngine
                _ui.update { it.copy(engine = status) }
                lastEngine = status.active
                if (previous != status.active) {
                    _ui.update { it.copy(debloat = it.debloat.copy(selected = emptySet())) }
                    loadDebloatInternal()
                }
            }
        }
    }

    // ───────────────────────────── Устройство ─────────────────────────────

    fun refreshDevice() {
        viewModelScope.launch { refreshDeviceInternal() }
    }

    private suspend fun refreshDeviceInternal() {
        val info = withContext(Dispatchers.IO) {
            runCatching { SystemStatsReader.read(getApplication()) }.getOrNull()
        } ?: return
        _ui.update { it.copy(device = info) }
    }

    // ───────────────────────────── Деблоат ─────────────────────────────

    fun loadDebloat() {
        if (_ui.value.debloat.loading) return
        viewModelScope.launch { loadDebloatInternal() }
    }

    private suspend fun loadDebloatInternal() {
        _ui.update { it.copy(debloat = it.debloat.copy(loading = true)) }
        val snapshot = withContext(Dispatchers.IO) {
            runCatching { debloatRepository.loadSnapshot() }.getOrElse { e ->
                DebloatSnapshot(
                    states = emptyMap(),
                    privileged = false,
                    error = e.message?.takeIf { it.isNotBlank() } ?: "Ошибка чтения списка пакетов"
                )
            }
        }
        _ui.update { state ->
            val safeSelected = state.debloat.selected.filter { pkg ->
                DebloatCatalog.byPackage[pkg]?.risk != RiskLevel.UNSAFE
            }.toSet()
            state.copy(
                debloat = state.debloat.copy(
                    states = snapshot.states,
                    loaded = true,
                    loading = false,
                    selected = safeSelected,
                    loadedWithPrivileges = snapshot.privileged,
                    error = snapshot.error
                )
            )
        }
    }

    fun toggleSelection(packageName: String) {
        val meta = DebloatCatalog.byPackage[packageName] ?: return
        if (meta.risk == RiskLevel.UNSAFE) return
        _ui.update { state ->
            val selected = state.debloat.selected.toMutableSet()
            if (!selected.add(packageName)) selected.remove(packageName)
            state.copy(debloat = state.debloat.copy(selected = selected))
        }
    }

    /** Выбирает только реально установленные SAFE-пакеты из переданного списка. */
    fun selectSafePackages(packageNames: Collection<String>) {
        val state = _ui.value
        val toAdd = packageNames.filter { pkg ->
            DebloatCatalog.byPackage[pkg]?.risk == RiskLevel.SAFE &&
                state.debloat.states[pkg] == PackageStatus.ACTIVE
        }
        if (toAdd.isEmpty()) {
            notify("В текущем списке нет активных пакетов с пометкой «Безопасно»")
            return
        }
        _ui.update { current ->
            current.copy(debloat = current.debloat.copy(selected = current.debloat.selected + toAdd))
        }
    }

    fun clearSelection() {
        _ui.update { it.copy(debloat = it.debloat.copy(selected = emptySet())) }
    }

    fun uninstallSelected() = runBatchAction(PackageAction.UNINSTALL)

    fun disableSelected() = runBatchAction(PackageAction.DISABLE)

    private fun runBatchAction(action: PackageAction) {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            notify("Нужен Shizuku или Root. Без них скопируйте ADB-скрипт и выполните его на ПК.")
            return
        }
        if (state.debloat.busy) return
        val selected = state.debloat.selected.toList()
        if (selected.isEmpty()) {
            notify("Ничего не выбрано")
            return
        }
        val targets = selected.filter { pkg ->
            val meta = DebloatCatalog.byPackage[pkg] ?: return@filter false
            if (meta.risk == RiskLevel.UNSAFE) return@filter false
            val status = state.debloat.states[pkg]
            when (action) {
                PackageAction.UNINSTALL -> status == PackageStatus.ACTIVE || status == PackageStatus.DISABLED
                PackageAction.DISABLE -> status == PackageStatus.ACTIVE
                else -> false
            }
        }
        if (targets.isEmpty()) {
            notify("Среди выбранных нет пакетов, к которым применимо действие")
            return
        }

        viewModelScope.launch {
            _ui.update { it.copy(debloat = it.debloat.copy(busy = true)) }
            var succeeded = 0
            var firstFailure: String? = null
            for (pkg in targets) {
                val result = runCatching { debloatRepository.runAction(pkg, action) }.getOrNull()
                if (result != null && result.effectiveSuccess()) {
                    succeeded++
                } else if (firstFailure == null) {
                    firstFailure = "$pkg: ${result?.shortError() ?: "ошибка выполнения"}"
                }
            }
            loadDebloatInternal()
            _ui.update { it.copy(debloat = it.debloat.copy(busy = false, selected = emptySet())) }
            val summary = "${action.title}: успешно $succeeded из ${targets.size}" +
                (firstFailure?.let { ". Первая ошибка — $it" } ?: "")
            notify(summary)
        }
    }

    /** Включает отключённый пакет или возвращает удалённый для пользователя 0. */
    fun restorePackage(packageName: String) {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            notify("Нужен Shizuku или Root. Без них верните пакет командой adb shell pm install-existing --user 0 $packageName")
            return
        }
        if (state.debloat.busy) return
        val action = when (state.debloat.states[packageName]) {
            PackageStatus.DISABLED -> PackageAction.ENABLE
            PackageStatus.REMOVED -> PackageAction.RESTORE
            else -> {
                notify("Пакет не отключён и не удалён — восстанавливать нечего")
                return
            }
        }

        viewModelScope.launch {
            _ui.update { it.copy(debloat = it.debloat.copy(busy = true)) }
            val result = runCatching { debloatRepository.runAction(packageName, action) }.getOrNull()
            val success = result?.effectiveSuccess() == true
            loadDebloatInternal()
            _ui.update { it.copy(debloat = it.debloat.copy(busy = false, selected = it.debloat.selected - packageName)) }
            notify(
                if (success) {
                    "$packageName: ${action.title.lowercase()} — готово"
                } else {
                    "Не удалось восстановить $packageName: ${result?.shortError() ?: "ошибка"}"
                }
            )
        }
    }

    // ───────────────────────────── Очистка (Shizuku/Root) ─────────────────────────────

    fun scanStorage() {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            notify("Сканирование Android/data доступно через Shizuku или Root. Без них используйте SAF-очистку ниже.")
            return
        }
        if (state.storage.scanning || state.storage.cleaning) return
        viewModelScope.launch {
            _ui.update { it.copy(storage = it.storage.copy(scanning = true, lastScanError = null)) }
            rescanStorageInternal()
            _ui.update { it.copy(storage = it.storage.copy(scanning = false)) }
            _ui.value.storage.lastScanError?.let { notify("Сканирование: $it") }
        }
    }

    private suspend fun rescanStorageInternal() {
        val scan = runCatching { storageRepository.scan() }.getOrElse { e ->
            StorageScan(error = e.message?.takeIf { it.isNotBlank() } ?: "Ошибка сканирования")
        }
        _ui.update { state ->
            state.copy(
                storage = state.storage.copy(
                    scanned = true,
                    privilegedScan = scan.error == null,
                    cacheBytes = scan.cacheBytes,
                    cacheDirs = scan.cacheDirs,
                    emptyDirs = scan.emptyDirs,
                    orphanDirs = scan.orphanDirs,
                    residualFiles = scan.residualFiles,
                    lastScanError = scan.error
                )
            )
        }
    }

    private fun launchStorageClean(block: suspend () -> String) {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            notify("Очистка Android/data доступна через Shizuku или Root. Без них используйте SAF-очистку ниже.")
            return
        }
        if (state.storage.cleaning || state.storage.scanning) return
        viewModelScope.launch {
            _ui.update { it.copy(storage = it.storage.copy(cleaning = true, lastCleanSummary = null)) }
            var summary: String
            try {
                summary = block()
            } catch (t: Throwable) {
                summary = "Ошибка очистки: ${t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName}"
            }
            rescanStorageInternal()
            _ui.update { it.copy(storage = it.storage.copy(cleaning = false, lastCleanSummary = summary)) }
            notify(summary)
        }
    }

    fun cleanCaches() = launchStorageClean {
        val trim = storageRepository.trimInternalCaches()
        val external = storageRepository.cleanExternalCaches()
        val failures = buildList {
            if (!trim.effectiveSuccess()) add("кэш приложений (${trim.shortError()})")
            if (!external.effectiveSuccess()) add("Android/data (${external.shortError()})")
        }
        if (failures.isEmpty()) {
            "Кэш приложений и внешний кэш Android/data очищены."
        } else {
            "Кэш очищен частично. Ошибки: ${failures.joinToString("; ")}"
        }
    }

    fun cleanEmptyDirs() = launchStorageClean {
        val result = storageRepository.cleanEmptyDirs()
        if (result.effectiveSuccess()) {
            "Пустые папки удалены."
        } else {
            "Не удалось удалить пустые папки: ${result.shortError()}"
        }
    }

    fun cleanOrphans() {
        val orphans = _ui.value.storage.orphanDirs
        if (orphans.isEmpty()) {
            notify("Осиротевших папок нет. Сначала выполните сканирование.")
            return
        }
        launchStorageClean {
            val results = storageRepository.cleanOrphanDirs(orphans)
            val failed = results.filter { !it.effectiveSuccess() }
            if (failed.isEmpty()) {
                "Удалено осиротевших папок: ${orphans.size}."
            } else {
                "Осиротевшие папки удалены частично: ${failed.joinToString("; ") { it.shortError() }}"
            }
        }
    }

    fun cleanResidualFiles() {
        val files = _ui.value.storage.residualFiles
        if (files.isEmpty()) {
            notify("Временных файлов не найдено. Сначала выполните сканирование.")
            return
        }
        launchStorageClean {
            val results = storageRepository.cleanResidualFiles(files)
            val failed = results.filter { !it.effectiveSuccess() }
            if (failed.isEmpty()) {
                "Удалено временных файлов: ${files.size}."
            } else {
                "Временные файлы удалены частично: ${failed.joinToString("; ") { it.shortError() }}"
            }
        }
    }

    fun cleanAllStorage() {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            notify("Очистка Android/data доступна через Shizuku или Root. Без них используйте SAF-очистку ниже.")
            return
        }
        if (state.storage.cleaning || state.storage.scanning) return
        val orphans = state.storage.orphanDirs
        val residual = state.storage.residualFiles
        launchStorageClean {
            val failures = mutableListOf<String>()

            val trim = storageRepository.trimInternalCaches()
            if (!trim.effectiveSuccess()) failures += "кэш приложений (${trim.shortError()})"

            val external = storageRepository.cleanExternalCaches()
            if (!external.effectiveSuccess()) failures += "кэш Android/data (${external.shortError()})"

            val empty = storageRepository.cleanEmptyDirs()
            if (!empty.effectiveSuccess()) failures += "пустые папки (${empty.shortError()})"

            if (orphans.isNotEmpty()) {
                val results = storageRepository.cleanOrphanDirs(orphans)
                if (results.any { !it.effectiveSuccess() }) failures += "осиротевшие папки"
            }
            if (residual.isNotEmpty()) {
                val results = storageRepository.cleanResidualFiles(residual)
                if (results.any { !it.effectiveSuccess() }) failures += "временные файлы"
            }

            if (failures.isEmpty()) {
                "Очистка завершена: кэш, пустые и осиротевшие папки, временные файлы."
            } else {
                "Очистка завершена с ошибками: ${failures.joinToString("; ")}"
            }
        }
    }

    // ───────────────────────────── Процессы и фон ─────────────────────────────

    fun loadProcesses() {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            _ui.update {
                it.copy(
                    processes = it.processes.copy(
                        loaded = false,
                        loadedWithPrivileges = false,
                        items = emptyList(),
                        totalCount = 0,
                        totalRssKb = 0L,
                        error = "Список процессов доступен только через Shizuku или Root."
                    )
                )
            }
            return
        }
        if (state.processes.loading) return
        viewModelScope.launch {
            _ui.update { it.copy(processes = it.processes.copy(loading = true, error = null)) }
            loadProcessesInternal()
        }
    }

    private suspend fun loadProcessesInternal() {
        val snapshot = withContext(Dispatchers.IO) {
            runCatching { processRepository.loadProcesses() }.getOrElse { e ->
                ProcessSnapshot(
                    items = emptyList(),
                    totalCount = 0,
                    totalRssKb = 0L,
                    error = e.message?.takeIf { it.isNotBlank() } ?: "Ошибка чтения процессов"
                )
            }
        }
        _ui.update { state ->
            state.copy(
                processes = state.processes.copy(
                    loading = false,
                    loaded = true,
                    loadedWithPrivileges = snapshot.error == null,
                    items = snapshot.items,
                    totalCount = snapshot.totalCount,
                    totalRssKb = snapshot.totalRssKb,
                    error = snapshot.error
                )
            )
        }
    }

    fun loadBackgroundApps() {
        if (_ui.value.processes.bgLoading) return
        viewModelScope.launch {
            _ui.update { it.copy(processes = it.processes.copy(bgLoading = true)) }
            loadBackgroundInternal()
        }
    }

    private suspend fun loadBackgroundInternal() {
        val running = _ui.value.processes.items.mapNotNull { it.packageName }.toSet()
        val apps = withContext(Dispatchers.IO) {
            runCatching { processRepository.loadBackgroundApps(running) }.getOrDefault(emptyList())
        }
        _ui.update { it.copy(processes = it.processes.copy(bgLoading = false, bgLoaded = true, bgApps = apps)) }
    }

    fun forceStopProcess(item: ProcessItem) {
        if (!_ui.value.engine.hasPrivilegedAccess) {
            notify("Для остановки процессов нужен Shizuku или Root")
            return
        }
        if (_ui.value.processes.actionBusy) return
        viewModelScope.launch {
            _ui.update { it.copy(processes = it.processes.copy(actionBusy = true)) }
            val result = runCatching { processRepository.forceStopProcess(item) }.getOrNull()
            val ok = result?.effectiveSuccess() == true
            _ui.update { it.copy(processes = it.processes.copy(actionBusy = false)) }
            notify(
                if (ok) {
                    "Остановлено: ${item.displayName}"
                } else {
                    "Не удалось остановить ${item.displayName}: ${result?.shortError() ?: "ошибка"}"
                }
            )
            if (_ui.value.engine.hasPrivilegedAccess) {
                _ui.update { it.copy(processes = it.processes.copy(loading = true)) }
                loadProcessesInternal()
                if (_ui.value.processes.bgLoaded) loadBackgroundInternal()
            }
        }
    }

    fun setBackgroundRestricted(packageName: String, restrict: Boolean) {
        if (!_ui.value.engine.hasPrivilegedAccess) {
            notify("Ограничение фона доступно через Shizuku или Root")
            return
        }
        if (_ui.value.processes.actionBusy) return
        viewModelScope.launch {
            _ui.update { it.copy(processes = it.processes.copy(actionBusy = true)) }
            val result = runCatching {
                if (restrict) {
                    processRepository.restrictBackground(packageName)
                } else {
                    processRepository.unrestrictBackground(packageName)
                }
            }.getOrNull()
            val ok = result?.effectiveSuccess() == true
            _ui.update { state ->
                state.copy(
                    processes = state.processes.copy(
                        actionBusy = false,
                        bgApps = if (ok) {
                            state.processes.bgApps.map { app ->
                                if (app.packageName == packageName) {
                                    app.copy(restricted = restrict, running = if (restrict) false else app.running)
                                } else {
                                    app
                                }
                            }
                        } else {
                            state.processes.bgApps
                        }
                    )
                )
            }
            val label = _ui.value.processes.bgApps
                .firstOrNull { it.packageName == packageName }?.label ?: packageName
            notify(
                when {
                    ok && restrict -> "Фон ограничен: $label"
                    ok -> "Ограничение снято: $label"
                    else -> "Не удалось изменить режим: ${result?.shortError() ?: "ошибка"}"
                }
            )
            if (ok) {
                _ui.update { it.copy(processes = it.processes.copy(loading = true)) }
                loadProcessesInternal()
                loadBackgroundInternal()
            }
        }
    }

    // ───────────────────────────── Быстрая оптимизация ─────────────────────────────

    fun quickOptimize() {
        val state = _ui.value
        if (!state.engine.hasPrivilegedAccess) {
            notify("Быстрая оптимизация требует Shizuku или Root. Без них используйте вкладку «Консоль» и ADB-скрипт.")
            return
        }
        if (state.optimize.running) return

        viewModelScope.launch {
            _ui.update { it.copy(optimize = OptimizeState(running = true, status = "Подготовка…")) }
            val failures = mutableListOf<String>()
            var totalSteps = 0
            var okSteps = 0

            suspend fun runStep(title: String, block: suspend () -> Boolean) {
                totalSteps++
                _ui.update { it.copy(optimize = it.optimize.copy(status = "$title…")) }
                val success = runCatching { block() }.getOrElse { error ->
                    shell.logger.info(
                        "Ошибка шага «$title»: ${error.message ?: error.javaClass.simpleName}",
                        shell.currentEngine()
                    )
                    false
                }
                if (success) okSteps++ else failures += title
            }

            runStep("Очистка системного кэша") {
                storageRepository.trimInternalCaches().effectiveSuccess()
            }

            runStep("Очистка кэша Android/data") {
                storageRepository.cleanExternalCaches().effectiveSuccess()
            }

            runStep("Остановка фоновых процессов") {
                shell.run("am kill-all", 30_000L).effectiveSuccess()
            }

            runStep("Остановка рекламных и телеметрических служб") {
                var states = _ui.value.debloat.states
                if (!_ui.value.debloat.loadedWithPrivileges) {
                    val snapshot = debloatRepository.loadSnapshot()
                    states = snapshot.states
                    _ui.update { it.copy(debloat = it.debloat.copy(states = snapshot.states, loaded = true, loadedWithPrivileges = snapshot.privileged)) }
                }
                val active = DebloatCatalog.forceStopCandidates.filter { states[it] == PackageStatus.ACTIVE }
                if (active.isEmpty()) {
                    shell.logger.info("Активных рекламных и телеметрических пакетов для остановки нет", shell.currentEngine())
                    return@runStep true
                }
                var allOk = true
                for (chunk in active.chunked(30)) {
                    val command = chunk.joinToString("; ") { "am force-stop $it" }
                    if (!shell.run(command, 60_000L).effectiveSuccess()) allOk = false
                }
                allOk
            }

            runStep("TRIM накопителя") {
                shell.run("fstrim -av 2>/dev/null || sm fstrim", 120_000L).effectiveSuccess()
            }

            runStep("Оптимизация приложений (dexopt)") {
                shell.run("cmd package bg-dexopt-job 2>/dev/null || pm bg-dexopt-job", 420_000L).effectiveSuccess()
            }

            val summary = if (failures.isEmpty()) {
                "Готово: $okSteps из $totalSteps шагов без ошибок"
            } else {
                "Завершено: $okSteps из $totalSteps шагов. Ошибки: ${failures.joinToString("; ")}"
            }

            refreshDeviceInternal()
            if (_ui.value.storage.scanned) rescanStorageInternal()
            if (_ui.value.processes.loaded) {
                loadProcessesInternal()
                if (_ui.value.processes.bgLoaded) loadBackgroundInternal()
            }

            _ui.update {
                it.copy(
                    optimize = OptimizeState(
                        running = false,
                        status = null,
                        lastSummary = summary
                    )
                )
            }
            shell.logger.info("Быстрая оптимизация: $summary", shell.currentEngine())
            notify(summary)
        }
    }

    // ───────────────────────────── SAF-очистка ─────────────────────────────

    private fun restoreSafTree() {
        val saved = settings.safTreeUri ?: return
        val uri = runCatching { Uri.parse(saved) }.getOrNull() ?: return
        val name = safCleaner.displayName(uri)
        _ui.update { it.copy(saf = it.saf.copy(treeUri = saved, treeName = name)) }
    }

    fun onSafTreePicked(uri: Uri) {
        val value = uri.toString()
        settings.safTreeUri = value
        val name = safCleaner.displayName(uri)
        _ui.update { it.copy(saf = SafState(treeUri = value, treeName = name)) }
        scanSaf()
    }

    fun clearSafTree() {
        settings.safTreeUri = null
        _ui.update { it.copy(saf = SafState()) }
    }

    fun scanSaf() {
        val saf = _ui.value.saf
        val uriString = saf.treeUri
        if (uriString == null) {
            notify("Сначала выберите папку для SAF-очистки")
            return
        }
        if (saf.scanning || saf.cleaning) return
        viewModelScope.launch {
            safMutex.withLock {
                _ui.update { it.copy(saf = it.saf.copy(scanning = true, lastCleanMessage = null)) }
                val uri = Uri.parse(uriString)
                val result = runCatching { safCleaner.scan(uri) }.getOrElse { e ->
                    SafScanResult(error = e.message?.takeIf { it.isNotBlank() } ?: "Ошибка сканирования")
                }
                _ui.update { it.copy(saf = it.saf.copy(scanning = false, scan = result)) }
                result.error?.let { notify("SAF: $it") }
            }
        }
    }

    fun cleanSaf() {
        val saf = _ui.value.saf
        val uriString = saf.treeUri
        if (uriString == null) {
            notify("Сначала выберите папку для SAF-очистки")
            return
        }
        if (saf.scanning || saf.cleaning) return
        viewModelScope.launch {
            safMutex.withLock {
                _ui.update { it.copy(saf = it.saf.copy(cleaning = true, lastCleanMessage = null)) }
                val uri = Uri.parse(uriString)
                val result = runCatching { safCleaner.clean(uri) }.getOrElse { e ->
                    SafScanResult(error = e.message?.takeIf { it.isNotBlank() } ?: "Ошибка очистки")
                }
                val message = if (result.error != null) {
                    "Ошибка SAF-очистки: ${result.error}"
                } else {
                    buildString {
                        append("SAF: удалено папок кэша — ${result.cacheDirs}, файлов — ${result.cacheFiles}")
                        append(" (${formatBytes(result.cacheBytes)}), пустых папок — ${result.emptyDirs}")
                        if (result.truncated) append(". Достигнут лимит обхода — повторите очистку")
                        if (result.failed > 0) append(". Не удалось удалить объектов: ${result.failed}")
                    }
                }
                _ui.update {
                    it.copy(
                        saf = it.saf.copy(
                            cleaning = false,
                            scan = null,
                            lastCleanMessage = message
                        )
                    )
                }
                notify(message)
            }
        }
    }

    // ───────────────────────────── Прочее ─────────────────────────────

    fun clearLog() {
        shell.logger.clear()
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<Application>().startActivity(intent) }
            .onFailure { notify("Не удалось открыть настройки приложения $packageName") }
    }
}
