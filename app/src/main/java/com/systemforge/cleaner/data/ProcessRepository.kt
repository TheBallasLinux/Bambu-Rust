package com.systemforge.cleaner.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.systemforge.cleaner.data.model.BackgroundApp
import com.systemforge.cleaner.data.model.CommandResult
import com.systemforge.cleaner.data.model.EngineType
import com.systemforge.cleaner.data.model.ProcessItem

data class ProcessSnapshot(
    val items: List<ProcessItem>,
    val totalCount: Int,
    val totalRssKb: Long,
    val error: String? = null
)

/**
 * Процессы, принудительная остановка и ограничение фоновой активности.
 *
 * Для фона используется штатный AppOps:
 *   RUN_IN_BACKGROUND и RUN_ANY_IN_BACKGROUND → ignore.
 * Это не даёт приложению работать в фоне и запускаться фоновыми триггерами.
 * На MIUI/HyperOS дополнительно можно отключить «Автозапуск» в настройках приложения.
 */
class ProcessRepository(
    private val context: Context,
    private val shell: ShellExecutor
) {

    private val packageManager: PackageManager
        get() = context.applicationContext.packageManager

    suspend fun loadProcesses(): ProcessSnapshot {
        if (shell.currentEngine() == EngineType.NONE) {
            return ProcessSnapshot(
                items = emptyList(),
                totalCount = 0,
                totalRssKb = 0L,
                error = "Список процессов доступен только через Shizuku или Root."
            )
        }

        val primary = shell.run("ps -A -o PID,USER,RSS,NAME", 30_000L)
        var parsed = parsePsWithColumns(primary.output)
        if (parsed.isEmpty()) {
            val fallback = shell.run("ps -A", 30_000L)
            parsed = parsePsLegacy(fallback.output)
        }

        val labelCache = HashMap<String, String?>()
        val resolved = parsed.map { raw ->
            val packageName = resolvePackageName(raw.name)
            val label = packageName?.let { resolveLabel(it, labelCache) }
            ProcessItem(
                pid = raw.pid,
                user = raw.user,
                rssKb = raw.rssKb,
                name = raw.name,
                packageName = packageName,
                label = label
            )
        }

        val sorted = resolved.sortedWith(
            compareByDescending<ProcessItem> { it.rssKb }.thenBy { it.pid }
        )

        return ProcessSnapshot(
            items = sorted.take(200),
            totalCount = sorted.size,
            totalRssKb = resolved.sumOf { it.rssKb },
            error = if (sorted.isEmpty()) primary.shortError() else null
        )
    }

    suspend fun loadBackgroundApps(runningPackages: Set<String>): List<BackgroundApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        @Suppress("DEPRECATION")
        val activities = runCatching { packageManager.queryIntentActivities(launcherIntent, 0) }
            .getOrDefault(emptyList())

        val apps = LinkedHashMap<String, String>()
        for (resolveInfo in activities) {
            val pkg = resolveInfo.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = runCatching { resolveInfo.loadLabel(packageManager).toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: pkg
            apps.putIfAbsent(pkg, label)
        }

        if (apps.isEmpty()) return emptyList()

        val restricted = if (shell.currentEngine() == EngineType.NONE) {
            emptyMap()
        } else {
            loadBackgroundRestrictions(apps.keys.toList())
        }

        return apps.map { (pkg, label) ->
            BackgroundApp(
                packageName = pkg,
                label = label,
                restricted = restricted[pkg] == true,
                running = pkg in runningPackages
            )
        }.sortedWith(
            compareByDescending<BackgroundApp> { it.running }
                .thenByDescending { it.restricted }
                .thenBy { it.label.lowercase() }
        )
    }

    private suspend fun loadBackgroundRestrictions(packages: List<String>): Map<String, Boolean> {
        val result = LinkedHashMap<String, Boolean>()
        for (chunk in packages.chunked(40)) {
            val command = buildString {
                append("for p in ")
                append(chunk.joinToString(" "))
                append("""
                    ; do echo "@@${'$'}p"; cmd appops get "${'$'}p" RUN_ANY_IN_BACKGROUND 2>/dev/null; cmd appops get "${'$'}p" RUN_IN_BACKGROUND 2>/dev/null; done
                """.trimIndent())
            }
            val output = shell.run(command, 60_000L).output
            var current = ""
            for (rawLine in output.lineSequence()) {
                val line = rawLine.trim()
                if (line.startsWith("@@")) {
                    current = line.removePrefix("@@").trim()
                    result.putIfAbsent(current, false)
                } else if (current.isNotEmpty() && RESTRICTED_OP_REGEX.containsMatchIn(line)) {
                    result[current] = true
                }
            }
        }
        return result
    }

    suspend fun forceStopProcess(item: ProcessItem): CommandResult {
        return if (item.packageName != null) {
            shell.run("am force-stop ${item.packageName}", 30_000L)
        } else {
            require(item.pid > 0) { "Некорректный PID" }
            shell.run("kill -9 ${item.pid}", 30_000L)
        }
    }

    suspend fun restrictBackground(packageName: String): CommandResult {
        require(isSafePackageName(packageName)) { "Недопустимое имя пакета" }
        return shell.run(
            "cmd appops set $packageName RUN_IN_BACKGROUND ignore; " +
                "cmd appops set $packageName RUN_ANY_IN_BACKGROUND ignore; " +
                "am force-stop $packageName",
            45_000L
        )
    }

    suspend fun unrestrictBackground(packageName: String): CommandResult {
        require(isSafePackageName(packageName)) { "Недопустимое имя пакета" }
        return shell.run(
            "cmd appops set $packageName RUN_IN_BACKGROUND default; " +
                "cmd appops set $packageName RUN_ANY_IN_BACKGROUND default",
            30_000L
        )
    }

    private fun resolvePackageName(processName: String): String? {
        val base = processName.substringBefore(':').substringAfterLast('/')
        if (base.isBlank() || !base.contains('.')) return null
        return try {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(base, 0)
            base
        } catch (_: Throwable) {
            null
        }
    }

    private fun resolveLabel(packageName: String, cache: MutableMap<String, String?>): String? {
        if (cache.containsKey(packageName)) return cache[packageName]
        val label = try {
            @Suppress("DEPRECATION")
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString().takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
        cache[packageName] = label
        return label
    }

    // ───────────────────────────── Парсеры ps ─────────────────────────────

    private data class RawProcess(
        val pid: Int,
        val user: String,
        val rssKb: Long,
        val name: String
    )

    /** Формат: ps -A -o PID,USER,RSS,NAME */
    private fun parsePsWithColumns(output: String): List<RawProcess> {
        val list = ArrayList<RawProcess>()
        for (line in output.lineSequence()) {
            val match = PS_COLUMNS_REGEX.matchEntire(line.trim()) ?: continue
            val pid = match.groupValues[1].toIntOrNull() ?: continue
            val rss = match.groupValues[3].toLongOrNull() ?: continue
            list += RawProcess(
                pid = pid,
                user = match.groupValues[2],
                rssKb = rss,
                name = match.groupValues[4].trim()
            )
        }
        return list
    }

    /** Формат Android: USER PID PPID VSZ RSS WCHAN ADDR S NAME */
    private fun parsePsLegacy(output: String): List<RawProcess> {
        val list = ArrayList<RawProcess>()
        for (line in output.lineSequence()) {
            val parts = line.trim().split(Regex("\\s+"), limit = 9)
            if (parts.size < 9) continue
            if (parts[0].equals("USER", ignoreCase = true)) continue
            val pid = parts[1].toIntOrNull() ?: continue
            val rss = parts[4].toLongOrNull() ?: continue
            list += RawProcess(
                pid = pid,
                user = parts[0],
                rssKb = rss,
                name = parts[8].trim()
            )
        }
        return list
    }

    companion object {
        private val PS_COLUMNS_REGEX = Regex("^\\s*(\\d+)\\s+(\\S+)\\s+(\\d+)\\s+(.+)$")
        private val RESTRICTED_OP_REGEX = Regex("(?i)RUN_(ANY_)?IN_BACKGROUND:\\s*(ignore|deny|errored)\\b")
    }
}
