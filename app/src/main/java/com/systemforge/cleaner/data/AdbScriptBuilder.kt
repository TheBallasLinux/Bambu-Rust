package com.systemforge.cleaner.data

/**
 * Генератор готовых ADB-команд для режима без Shizuku/Root.
 * Пользователь копирует скрипт и выполняет его на ПК: adb shell ... .
 * Это и есть «обычный ADB»-fallback: само приложение без привилегий
 * выполнять pm uninstall/disable не может.
 */
object AdbScriptBuilder {

    fun uninstallScript(packages: List<String>): String = buildString {
        appendLine("# SystemForge — удаление пакетов для пользователя 0")
        appendLine("# Данные и системный APK сохраняются, пакет можно вернуть: adb shell pm install-existing --user 0 <package>")
        packages.forEach { pkg ->
            appendLine("adb shell pm uninstall -k --user 0 $pkg")
        }
    }

    fun disableScript(packages: List<String>): String = buildString {
        appendLine("# SystemForge — отключение пакетов для пользователя 0")
        appendLine("# Вернуть: adb shell pm enable --user 0 <package>")
        packages.forEach { pkg ->
            appendLine("adb shell pm disable-user --user 0 $pkg")
        }
    }

    fun optimizeScript(forceStopPackages: List<String>): String = buildString {
        appendLine("# SystemForge — быстрая оптимизация через ADB (выполнять на ПК)")
        appendLine("adb shell pm trim-caches 999G")
        appendLine("# Очистка кэша в /sdcard/Android/data (удаляются только папки cache и code_cache)")
        appendLine("adb shell \"find /sdcard/Android/data -mindepth 2 -maxdepth 2 -type d \\( -name cache -o -name code_cache \\) -exec rm -rf {} + 2>/dev/null\"")
        appendLine("adb shell am kill-all")
        appendLine("# Принудительная остановка рекламных и телеметрических сервисов")
        if (forceStopPackages.isNotEmpty()) {
            forceStopPackages.chunked(30).forEach { chunk ->
                appendLine("adb shell \"" + chunk.joinToString("; ") { "am force-stop $it" } + "\"")
            }
        }
        appendLine("# Dexopt (может занять несколько минут; телефон лучше оставить на зарядке)")
        appendLine("adb shell cmd package bg-dexopt-job")
        appendLine("# TRIM. Для fstrim обычно нужен root; sm fstrim — штатная попытка через shell")
        appendLine("adb shell fstrim -av")
        appendLine("adb shell sm fstrim")
    }
}
