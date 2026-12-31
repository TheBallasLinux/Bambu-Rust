package com.systemforge.cleaner.data

import com.systemforge.cleaner.data.model.CommandResult

private val FAILURE_LINE = Regex(
    "(?i)(^|\\n)\\s*(failure\\b|error\\b|exception\\b|aborted\\b|denied\\b|unknown package|does not exist|not found|no such|unable to\\b|failed\\b|kill:)"
)

private val PERMISSION_FAILURE = Regex(
    "(?i)(operation not permitted|permission denial|securityexception|not allowed)"
)

private val PACKAGE_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

/**
 * Некоторые shell-команды (например, pm uninstall) могут вернуть код 0,
 * но напечатать Failure/Error. Здесь мы считаем такие команды неуспешными.
 */
fun CommandResult.effectiveSuccess(): Boolean {
    if (!success) return false
    if (FAILURE_LINE.containsMatchIn(output)) return false
    if (PERMISSION_FAILURE.containsMatchIn(output)) return false
    return true
}

fun CommandResult.shortError(): String {
    return output.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && it != "(нет вывода)" }
        ?: "код выхода $exitCode"
}

fun isSafePackageName(packageName: String): Boolean = PACKAGE_NAME.matches(packageName)

/** Безопасное экранирование пути для POSIX shell через одинарные кавычки. */
fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
