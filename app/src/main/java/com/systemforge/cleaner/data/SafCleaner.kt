package com.systemforge.cleaner.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.systemforge.cleaner.data.model.SafScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SAF-очистка без Shizuku/Root: работает только с папкой, которую пользователь
 * явно выбрал через системный диалог (ACTION_OPEN_DOCUMENT_TREE).
 *
 * Что делается внутри выбранной папки:
 *  - удаляются папки с именами cache, code_cache, .cache, .thumbnails (вместе с содержимым);
 *  - удаляются пустые вложенные папки.
 * Сама выбранная корневая папка не удаляется. Глубина и число узлов ограничены.
 *
 * Важно: на Android 11+ системный проводник не даёт выбрать /sdcard/Android/data,
 * поэтому для очистки Android/data нужен Shizuku/Root (вкладка «Очистка»).
 */
class SafCleaner(
    private val context: Context
) {

    fun displayName(uri: Uri): String {
        val docName = runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
        if (!docName.isNullOrBlank()) return docName
        val decoded = Uri.decode(uri.toString())
        val tail = decoded.substringAfterLast(':', decoded.substringAfterLast('/'))
        return tail.ifBlank { "Выбранная папка" }
    }

    suspend fun scan(uri: Uri): SafScanResult = withContext(Dispatchers.IO) {
        val root = openRoot(uri) ?: return@withContext SafScanResult(error = "Не удалось открыть выбранную папку. Выберите её заново.")
        val stats = Stats()
        try {
            scanDirectory(root, 0, stats)
            SafScanResult(
                cacheDirs = stats.cacheDirs,
                cacheFiles = stats.cacheFiles,
                cacheBytes = stats.cacheBytes,
                emptyDirs = stats.emptyDirs,
                truncated = stats.truncated,
                failed = stats.failed,
                error = null
            )
        } catch (t: Throwable) {
            SafScanResult(error = t.message?.takeIf { it.isNotBlank() } ?: "Ошибка чтения папки")
        }
    }

    suspend fun clean(uri: Uri): SafScanResult = withContext(Dispatchers.IO) {
        val root = openRoot(uri) ?: return@withContext SafScanResult(error = "Не удалось открыть выбранную папку. Выберите её заново.")
        val stats = Stats()
        try {
            cleanDirectory(root, 0, stats)
            SafScanResult(
                cacheDirs = stats.cacheDirs,
                cacheFiles = stats.cacheFiles,
                cacheBytes = stats.cacheBytes,
                emptyDirs = stats.emptyDirs,
                truncated = stats.truncated,
                failed = stats.failed,
                error = null
            )
        } catch (t: Throwable) {
            SafScanResult(error = t.message?.takeIf { it.isNotBlank() } ?: "Ошибка очистки папки")
        }
    }

    private fun openRoot(uri: Uri): DocumentFile? {
        return runCatching {
            val doc = DocumentFile.fromTreeUri(context, uri)
            if (doc != null && doc.exists() && doc.isDirectory) doc else null
        }.getOrNull()
    }

    // ───────────────────────────── Сканирование ─────────────────────────────

    private fun scanDirectory(dir: DocumentFile, depth: Int, stats: Stats): Boolean {
        if (stats.truncated) return false
        if (depth > MAX_DEPTH) {
            stats.truncated = true
            return false
        }
        val children = try {
            dir.listFiles()
        } catch (_: Throwable) {
            stats.failed++
            return false
        }

        var empty = true
        for (child in children) {
            stats.nodes++
            if (stats.nodes > MAX_NODES) {
                stats.truncated = true
                return false
            }
            val name = child.name ?: continue
            if (child.isDirectory) {
                empty = false
                if (name in CACHE_DIR_NAMES) {
                    stats.cacheDirs++
                    measureTree(child, depth + 1, stats)
                } else {
                    val childEmpty = scanDirectory(child, depth + 1, stats)
                    if (childEmpty) stats.emptyDirs++
                }
            } else {
                empty = false
            }
        }
        return empty
    }

    private fun measureTree(dir: DocumentFile, depth: Int, stats: Stats) {
        if (stats.truncated) return
        if (depth > MAX_DEPTH) {
            stats.truncated = true
            return
        }
        val children = try {
            dir.listFiles()
        } catch (_: Throwable) {
            stats.failed++
            return
        }
        for (child in children) {
            stats.nodes++
            if (stats.nodes > MAX_NODES) {
                stats.truncated = true
                return
            }
            if (child.isDirectory) {
                measureTree(child, depth + 1, stats)
            } else {
                stats.cacheFiles++
                stats.cacheBytes += runCatching { child.length() }.getOrDefault(0L)
            }
        }
    }

    // ───────────────────────────── Очистка ─────────────────────────────

    /**
     * Возвращает true, если после очистки папка пуста и её можно удалить родителю.
     * Для корневой папки результат игнорируется — сам корень не удаляется.
     */
    private fun cleanDirectory(dir: DocumentFile, depth: Int, stats: Stats): Boolean {
        if (stats.truncated) return false
        if (depth > MAX_DEPTH) {
            stats.truncated = true
            return false
        }
        val children = try {
            dir.listFiles()
        } catch (_: Throwable) {
            stats.failed++
            return false
        }

        var remaining = 0
        for (child in children) {
            stats.nodes++
            if (stats.nodes > MAX_NODES) {
                stats.truncated = true
                return false
            }
            val name = child.name ?: ""
            if (!child.isDirectory) {
                remaining++
                continue
            }

            if (name in CACHE_DIR_NAMES) {
                if (deleteTree(child, depth + 1, stats)) {
                    stats.cacheDirs++
                } else {
                    remaining++
                }
            } else {
                val childEmpty = cleanDirectory(child, depth + 1, stats)
                if (childEmpty) {
                    val deleted = runCatching { child.delete() }.getOrDefault(false)
                    if (deleted) {
                        stats.emptyDirs++
                    } else {
                        stats.failed++
                        remaining++
                    }
                } else {
                    remaining++
                }
            }
        }
        return remaining == 0
    }

    /** Рекурсивно удаляет содержимое папки, затем саму папку. Считает только реально удалённое. */
    private fun deleteTree(dir: DocumentFile, depth: Int, stats: Stats): Boolean {
        if (depth > MAX_DEPTH) {
            stats.truncated = true
            return false
        }
        val children = try {
            dir.listFiles()
        } catch (_: Throwable) {
            stats.failed++
            return false
        }

        var allChildrenDeleted = true
        for (child in children) {
            stats.nodes++
            if (stats.nodes > MAX_NODES) {
                stats.truncated = true
                return false
            }
            if (child.isDirectory) {
                if (!deleteTree(child, depth + 1, stats)) allChildrenDeleted = false
            } else {
                val length = runCatching { child.length() }.getOrDefault(0L)
                val deleted = runCatching { child.delete() }.getOrDefault(false)
                if (deleted) {
                    stats.cacheFiles++
                    stats.cacheBytes += length
                } else {
                    stats.failed++
                    allChildrenDeleted = false
                }
            }
        }

        if (!allChildrenDeleted) return false
        val dirDeleted = runCatching { dir.delete() }.getOrDefault(false)
        if (!dirDeleted) {
            stats.failed++
            return false
        }
        return true
    }

    private data class Stats(
        var cacheDirs: Int = 0,
        var cacheFiles: Int = 0,
        var cacheBytes: Long = 0L,
        var emptyDirs: Int = 0,
        var nodes: Int = 0,
        var truncated: Boolean = false,
        var failed: Int = 0
    )

    companion object {
        private val CACHE_DIR_NAMES = setOf("cache", "code_cache", ".cache", ".thumbnails")
        private const val MAX_DEPTH = 8
        private const val MAX_NODES = 15_000
    }
}
