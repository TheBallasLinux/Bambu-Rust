package com.systemforge.cleaner.data

import com.systemforge.cleaner.data.model.EngineType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

enum class LogStatus {
    RUNNING,
    SUCCESS,
    FAILED,
    INFO
}

data class LogEntry(
    val id: Long,
    val timestamp: Long,
    val command: String,
    val engine: EngineType,
    val status: LogStatus,
    val exitCode: Int? = null,
    val output: String = "",
    val durationMs: Long = 0L
)

/**
 * Потокобезопасный журнал выполняемых shell-команд.
 * Запись добавляется до запуска процесса (RUNNING) и обновляется после завершения,
 * поэтому консоль обновляется в реальном времени.
 */
class CommandLogger {

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    private val nextId = AtomicLong(1L)
    private val lock = Any()

    fun start(command: String, engine: EngineType): Long {
        val id = nextId.getAndIncrement()
        val entry = LogEntry(
            id = id,
            timestamp = System.currentTimeMillis(),
            command = command,
            engine = engine,
            status = LogStatus.RUNNING
        )
        synchronized(lock) {
            _entries.value = (_entries.value + entry).takeLast(MAX_ENTRIES)
        }
        return id
    }

    fun finish(
        id: Long,
        exitCode: Int,
        output: String,
        durationMs: Long,
        success: Boolean
    ) {
        val limited = limitOutput(output)
        synchronized(lock) {
            _entries.value = _entries.value.map { entry ->
                if (entry.id == id) {
                    entry.copy(
                        status = if (success) LogStatus.SUCCESS else LogStatus.FAILED,
                        exitCode = exitCode,
                        output = limited,
                        durationMs = durationMs
                    )
                } else {
                    entry
                }
            }
        }
    }

    fun info(message: String, engine: EngineType = EngineType.NONE) {
        val entry = LogEntry(
            id = nextId.getAndIncrement(),
            timestamp = System.currentTimeMillis(),
            command = message,
            engine = engine,
            status = LogStatus.INFO
        )
        synchronized(lock) {
            _entries.value = (_entries.value + entry).takeLast(MAX_ENTRIES)
        }
    }

    fun clear() {
        synchronized(lock) {
            _entries.value = emptyList()
        }
    }

    private fun limitOutput(output: String): String {
        if (output.length <= MAX_OUTPUT_CHARS) return output
        return output.take(MAX_OUTPUT_CHARS).trimEnd() +
            "\n… (вывод обрезан, всего ${output.length} символов)"
    }

    companion object {
        const val MAX_ENTRIES = 300
        const val MAX_OUTPUT_CHARS = 5000
    }
}
