package com.systemforge.cleaner.data.model

// ───────────────────────────── Движок выполнения команд ─────────────────────────────

enum class EngineType(val title: String) {
    SHIZUKU("Shizuku"),
    ROOT("Root"),
    NONE("ADB-режим")
}

data class EngineStatus(
    val active: EngineType = EngineType.NONE,
    val shizukuInstalled: Boolean = false,
    val shizukuBinderAlive: Boolean = false,
    val shizukuPermissionGranted: Boolean = false,
    val rootAvailable: Boolean = false,
    val checking: Boolean = true,
    val shizukuRequestPending: Boolean = false
) {
    val hasPrivilegedAccess: Boolean get() = active != EngineType.NONE
}

data class CommandResult(
    val command: String,
    val exitCode: Int,
    val output: String,
    val success: Boolean,
    val durationMs: Long
)

// ───────────────────────────── Устройство и статистика ─────────────────────────────

data class DeviceInfo(
    val manufacturer: String = "",
    val model: String = "",
    val androidRelease: String = "",
    val sdkInt: Int = 0,
    val oemSkin: String = "",
    val abis: String = "",
    val totalRam: Long = 0L,
    val availRam: Long = 0L,
    val totalStorage: Long = 0L,
    val freeStorage: Long = 0L,
    val batteryPercent: Int = 0,
    val charging: Boolean = false
) {
    val ramUsed: Long get() = (totalRam - availRam).coerceAtLeast(0L)
    val storageUsed: Long get() = (totalStorage - freeStorage).coerceAtLeast(0L)
}

// ───────────────────────────── Деблоат ─────────────────────────────

enum class DebloatCategory(val title: String) {
    ADS("Реклама и трекеры"),
    TELEMETRY("Аналитика и телеметрия"),
    CLEANERS("Встроенные чистильщики"),
    OEM_BLOAT("Софт оболочки"),
    PREINSTALLED("Предустановленный софт"),
    GOOGLE("Google-приложения"),
    DAEMONS("Фоновые демоны"),
    CORE("Системные компоненты")
}

enum class RiskLevel(val title: String) {
    SAFE("Безопасно"),
    CAUTION("Осторожно"),
    UNSAFE("Не удалять")
}

data class DebloatPackage(
    val packageName: String,
    val title: String,
    val category: DebloatCategory,
    val risk: RiskLevel,
    val description: String
)

enum class PackageStatus(val title: String) {
    ACTIVE("Активен"),
    DISABLED("Отключён"),
    REMOVED("Удалён для пользователя"),
    NOT_PRESENT("Нет на устройстве"),
    UNKNOWN("Проверка…")
}

enum class PackageAction(val title: String) {
    UNINSTALL("Удалить для пользователя 0"),
    DISABLE("Отключить"),
    ENABLE("Включить"),
    RESTORE("Вернуть пакет")
}

data class DebloatState(
    val states: Map<String, PackageStatus> = emptyMap(),
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val selected: Set<String> = emptySet(),
    val loadedWithPrivileges: Boolean = false,
    val error: String? = null
)

// ───────────────────────────── Очистка хранилища ─────────────────────────────

data class CacheDirInfo(
    val path: String,
    val sizeBytes: Long
)

data class DirSize(
    val path: String,
    val sizeBytes: Long
)

data class StorageState(
    val scanning: Boolean = false,
    val cleaning: Boolean = false,
    val scanned: Boolean = false,
    val privilegedScan: Boolean = false,
    val cacheBytes: Long = 0L,
    val cacheDirs: List<CacheDirInfo> = emptyList(),
    val emptyDirs: List<String> = emptyList(),
    val orphanDirs: List<DirSize> = emptyList(),
    val residualFiles: List<String> = emptyList(),
    val lastScanError: String? = null,
    val lastCleanSummary: String? = null
) {
    val cacheDirCount: Int get() = cacheDirs.size
    val emptyDirCount: Int get() = emptyDirs.size
    val orphanCount: Int get() = orphanDirs.size
    val orphanBytes: Long get() = orphanDirs.sumOf { it.sizeBytes }
    val residualCount: Int get() = residualFiles.size
    val hasAnythingToClean: Boolean
        get() = cacheDirCount > 0 || emptyDirCount > 0 || orphanCount > 0 || residualCount > 0
}

// ───────────────────────────── Процессы и фон ─────────────────────────────

data class ProcessItem(
    val pid: Int,
    val user: String,
    val rssKb: Long,
    val name: String,
    val packageName: String?,
    val label: String?
) {
    val isApp: Boolean get() = packageName != null
    val displayName: String get() = label ?: name
    val rssBytes: Long get() = rssKb * 1024L
}

data class BackgroundApp(
    val packageName: String,
    val label: String,
    val restricted: Boolean,
    val running: Boolean
)

data class ProcessesState(
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val loadedWithPrivileges: Boolean = false,
    val items: List<ProcessItem> = emptyList(),
    val totalCount: Int = 0,
    val totalRssKb: Long = 0L,
    val actionBusy: Boolean = false,
    val bgLoading: Boolean = false,
    val bgLoaded: Boolean = false,
    val bgApps: List<BackgroundApp> = emptyList(),
    val error: String? = null
)

// ───────────────────────────── SAF-очистка ─────────────────────────────

data class SafScanResult(
    val cacheDirs: Int = 0,
    val cacheFiles: Int = 0,
    val cacheBytes: Long = 0L,
    val emptyDirs: Int = 0,
    val truncated: Boolean = false,
    val failed: Int = 0,
    val error: String? = null
)

data class SafState(
    val treeUri: String? = null,
    val treeName: String = "",
    val scanning: Boolean = false,
    val cleaning: Boolean = false,
    val scan: SafScanResult? = null,
    val lastCleanMessage: String? = null
)

// ───────────────────────────── Быстрая оптимизация ─────────────────────────────

data class OptimizeState(
    val running: Boolean = false,
    val status: String? = null,
    val lastSummary: String? = null
)

// ───────────────────────────── Общее состояние UI ─────────────────────────────

data class AppUiState(
    val engine: EngineStatus = EngineStatus(),
    val device: DeviceInfo = DeviceInfo(),
    val debloat: DebloatState = DebloatState(),
    val storage: StorageState = StorageState(),
    val processes: ProcessesState = ProcessesState(),
    val saf: SafState = SafState(),
    val optimize: OptimizeState = OptimizeState()
)
