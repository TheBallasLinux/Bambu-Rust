package com.systemforge.cleaner.data

import android.content.Context
import android.content.pm.PackageManager
import com.systemforge.cleaner.data.model.CommandResult
import com.systemforge.cleaner.data.model.DebloatPackage
import com.systemforge.cleaner.data.model.EngineType
import com.systemforge.cleaner.data.model.PackageAction
import com.systemforge.cleaner.data.model.PackageStatus

data class DebloatSnapshot(
    val states: Map<String, PackageStatus>,
    val privileged: Boolean,
    val error: String? = null
)

class DebloatRepository(
    private val context: Context,
    private val shell: ShellExecutor
) {

    private val packageManager: PackageManager
        get() = context.applicationContext.packageManager

    /**
     * Считывает состояние пакетов каталога.
     * С привилегиями используются pm list packages (-u / -d), без них — PackageManager
     * (приблизительно: удалённые для пользователя 0 пакеты так не увидеть).
     */
    suspend fun loadSnapshot(): DebloatSnapshot {
        if (shell.currentEngine() == EngineType.NONE) {
            return loadWithPackageManager()
        }

        val command = """
            echo '@@ALL'
            pm list packages -u --user 0 2>/dev/null
            echo '@@INSTALLED'
            pm list packages --user 0 2>/dev/null
            echo '@@DISABLED'
            pm list packages -d --user 0 2>/dev/null
        """.trimIndent()

        val result = shell.run(command, 45_000L)
        val sections = parseSections(result.output)
        val all = parsePackages(sections["ALL"].orEmpty())
        val installed = parsePackages(sections["INSTALLED"].orEmpty())
        val disabled = parsePackages(sections["DISABLED"].orEmpty())

        if (all.isEmpty() && installed.isEmpty()) {
            return loadWithPackageManager(
                error = "Не удалось получить список пакетов через shell: ${result.shortError()}"
            )
        }

        val states = HashMap<String, PackageStatus>(DebloatCatalog.packages.size)
        for (pkg in DebloatCatalog.packages) {
            val name = pkg.packageName
            states[name] = when {
                name !in all -> PackageStatus.NOT_PRESENT
                name !in installed -> PackageStatus.REMOVED
                name in disabled -> PackageStatus.DISABLED
                else -> PackageStatus.ACTIVE
            }
        }

        return DebloatSnapshot(
            states = states,
            privileged = true,
            error = if (result.success) null else result.shortError()
        )
    }

    private fun loadWithPackageManager(error: String? = null): DebloatSnapshot {
        val installed = runCatching { packageManager.getInstalledPackages(0) }
            .getOrDefault(emptyList())
            .associateBy { it.packageName }

        val states = HashMap<String, PackageStatus>(DebloatCatalog.packages.size)
        for (pkg in DebloatCatalog.packages) {
            val info = installed[pkg.packageName]
            states[pkg.packageName] = when {
                info == null -> PackageStatus.NOT_PRESENT
                info.applicationInfo?.enabled == false -> PackageStatus.DISABLED
                else -> PackageStatus.ACTIVE
            }
        }

        return DebloatSnapshot(
            states = states,
            privileged = false,
            error = error ?: "Нет привилегированного доступа: статусы определены приблизительно, уже удалённые для пользователя пакеты не видны."
        )
    }

    suspend fun runAction(packageName: String, action: PackageAction): CommandResult {
        require(isSafePackageName(packageName)) { "Недопустимое имя пакета: $packageName" }
        return shell.run(commandFor(packageName, action), 60_000L)
    }

    fun commandFor(packageName: String, action: PackageAction): String {
        return when (action) {
            PackageAction.UNINSTALL -> "pm uninstall -k --user 0 $packageName"
            PackageAction.DISABLE -> "pm disable-user --user 0 $packageName"
            PackageAction.ENABLE -> "pm enable --user 0 $packageName"
            PackageAction.RESTORE -> "pm install-existing --user 0 $packageName"
        }
    }

    fun adbCommands(packages: List<DebloatPackage>): String {
        return packages.joinToString(separator = "\n") { pkg ->
            "adb shell pm uninstall -k --user 0 ${pkg.packageName}"
        }
    }

    private fun parseSections(output: String): Map<String, List<String>> {
        val sections = LinkedHashMap<String, MutableList<String>>()
        var current = ""
        for (rawLine in output.lineSequence()) {
            val line = rawLine.trim()
            if (line.startsWith("@@")) {
                current = line.removePrefix("@@").trim()
                sections.getOrPut(current) { mutableListOf() }
            } else if (current.isNotEmpty() && line.isNotEmpty()) {
                sections.getOrPut(current) { mutableListOf() }.add(line)
            }
        }
        return sections
    }

    private fun parsePackages(lines: List<String>): Set<String> {
        return lines.asSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }
}
