package com.systemforge.cleaner.data

import com.systemforge.cleaner.data.model.CacheDirInfo
import com.systemforge.cleaner.data.model.CommandResult
import com.systemforge.cleaner.data.model.DirSize

data class StorageScan(
    val cacheDirs: List<CacheDirInfo> = emptyList(),
    val emptyDirs: List<String> = emptyList(),
    val orphanDirs: List<DirSize> = emptyList(),
    val residualFiles: List<String> = emptyList(),
    val error: String? = null
) {
    val cacheBytes: Long get() = cacheDirs.sumOf { it.sizeBytes }
}

/**
 * Очистка через привилегированный shell (Shizuku/Root):
 *  - кэш внешних данных приложений /sdcard/Android/data/<pkg>/cache и code_cache;
 *  - кэш приложений во внутреннем хранилище через pm trim-caches;
 *  - пустые папки в Android/data и пользовательских каталогах;
 *  - «осиротевшие» каталоги Android/data и Android/obb без установленного пакета;
 *  - временные файлы .tmp/.temp/.log внутри Android/data.
 */
class StorageRepository(
    private val shell: ShellExecutor
) {

    suspend fun scan(): StorageScan {
        val result = shell.run(buildScanCommand(), 90_000L)
        if (!result.output.contains("@@CACHE")) {
            return StorageScan(error = result.shortError())
        }
        val sections = parseSections(result.output)

        val cacheDirs = sections["CACHE"].orEmpty()
            .mapNotNull { parseSizeAndPath(it) }
            .filter { it.second > 0L }
            .map { CacheDirInfo(it.first, it.second * 1024L) }
            .distinctBy { it.path }
            .sortedByDescending { it.sizeBytes }
            .take(80)

        val emptyDirs = sections["EMPTY"].orEmpty()
            .map { it.trim() }
            .filter { it.startsWith("/") }
            .distinct()
            .sorted()
            .take(500)

        val allPackages = sections["PACKAGES"].orEmpty()
            .asSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .toSet()

        val orphanDirs = sections["DIRS"].orEmpty()
            .mapNotNull { parseSizeAndPath(it) }
            .mapNotNull { (path, sizeKb) ->
                val isData = path.startsWith("/sdcard/Android/data/")
                val isObb = path.startsWith("/sdcard/Android/obb/")
                val base = path.substringAfterLast('/')
                if ((isData || isObb) && isSafePackageName(base) && base !in allPackages) {
                    DirSize(path, sizeKb * 1024L)
                } else {
                    null
                }
            }
            .distinctBy { it.path }
            .sortedWith(compareByDescending<DirSize> { it.sizeBytes }.thenBy { it.path })
            .take(200)

        val residualFiles = sections["FILES"].orEmpty()
            .map { it.trim() }
            .filter { it.startsWith("/sdcard/Android/data/") }
            .distinct()
            .sorted()
            .take(500)

        return StorageScan(
            cacheDirs = cacheDirs,
            emptyDirs = emptyDirs,
            orphanDirs = orphanDirs,
            residualFiles = residualFiles
        )
    }

    suspend fun trimInternalCaches(): CommandResult {
        return shell.run("pm trim-caches 999G", 120_000L)
    }

    suspend fun cleanExternalCaches(): CommandResult {
        val command = """
            for d in /sdcard/Android/data/*/cache /sdcard/Android/data/*/code_cache; do
              [ -d "${'$'}d" ] || continue
              find "${'$'}d" -mindepth 1 -maxdepth 1 -exec rm -rf {} + 2>/dev/null
            done
            echo "Кэш Android/data очищен"
        """.trimIndent()
        return shell.run(command, 240_000L)
    }

    suspend fun cleanEmptyDirs(): CommandResult {
        val command = """
            find /sdcard/Android/data -mindepth 2 -type d -empty -delete 2>/dev/null
            find /sdcard/Download /sdcard/DCIM /sdcard/Pictures /sdcard/Movies /sdcard/Music /sdcard/Documents -mindepth 1 -type d -empty -delete 2>/dev/null
            echo "Пустые папки удалены"
        """.trimIndent()
        return shell.run(command, 120_000L)
    }

    suspend fun cleanOrphanDirs(orphans: List<DirSize>): List<CommandResult> {
        val safePaths = orphans
            .map { it.path }
            .filter { path ->
                val isData = path.startsWith("/sdcard/Android/data/")
                val isObb = path.startsWith("/sdcard/Android/obb/")
                val base = path.substringAfterLast('/')
                (isData || isObb) && isSafePackageName(base) && !path.contains("..")
            }
            .distinct()

        val results = mutableListOf<CommandResult>()
        for (batch in safePaths.chunked(30)) {
            val command = "rm -rf -- " + batch.joinToString(" ") { shellQuote(it) } +
                "; echo \"Удалено осиротевших папок: ${batch.size}\""
            results += shell.run(command, 120_000L)
        }
        return results
    }

    suspend fun cleanResidualFiles(files: List<String>): List<CommandResult> {
        val safePaths = files
            .filter { it.startsWith("/sdcard/Android/data/") && !it.contains("..") && !it.contains('\n') }
            .distinct()

        val results = mutableListOf<CommandResult>()
        for (batch in safePaths.chunked(40)) {
            val command = "rm -f -- " + batch.joinToString(" ") { shellQuote(it) } +
                "; echo \"Удалено временных файлов: ${batch.size}\""
            results += shell.run(command, 120_000L)
        }
        return results
    }

    private fun buildScanCommand(): String = buildString {
        appendLine("echo '@@CACHE'")
        appendLine(
            """
            for d in /sdcard/Android/data/*/cache /sdcard/Android/data/*/code_cache; do
              [ -d "${'$'}d" ] || continue
              if [ -n "${'$'}(find "${'$'}d" -mindepth 1 -maxdepth 1 -print -quit 2>/dev/null)" ]; then
                sz=${'$'}(du -sk "${'$'}d" 2>/dev/null | cut -f1)
                echo "${'$'}{sz:-0} ${'$'}d"
              fi
            done
            """.trimIndent()
        )
        appendLine("echo '@@EMPTY'")
        appendLine("find /sdcard/Android/data -mindepth 2 -type d -empty 2>/dev/null")
        appendLine("find /sdcard/Download /sdcard/DCIM /sdcard/Pictures /sdcard/Movies /sdcard/Music /sdcard/Documents -mindepth 1 -type d -empty 2>/dev/null")
        appendLine("echo '@@DIRS'")
        appendLine("du -sk /sdcard/Android/data/* /sdcard/Android/obb/* 2>/dev/null")
        appendLine("echo '@@FILES'")
        appendLine("""find /sdcard/Android/data -type f \( -name '*.tmp' -o -name '*.temp' -o -name '*.log' \) 2>/dev/null | head -n 500""")
        appendLine("echo '@@PACKAGES'")
        appendLine("pm list packages -u 2>/dev/null")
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

    /** Строка формата "1234\t/путь/к/папке" → (путь, размер в КБ). */
    private fun parseSizeAndPath(line: String): Pair<String, Long>? {
        val match = SIZE_PATH_REGEX.matchEntire(line.trim()) ?: return null
        val sizeKb = match.groupValues[1].toLongOrNull() ?: return null
        val path = match.groupValues[2].trim()
        if (path.isEmpty()) return null
        return path to sizeKb
    }

    companion object {
        private val SIZE_PATH_REGEX = Regex("^(\\d+)\\s+(/.*)$")
    }
}
