package com.systemforge.cleaner.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import com.systemforge.cleaner.data.model.CommandResult
import com.systemforge.cleaner.data.model.EngineStatus
import com.systemforge.cleaner.data.model.EngineType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Единая точка выполнения shell-команд.
 *
 * Приоритет движков:
 *  1. Shizuku (UID 2000, без Root) — если Shizuku запущен и приложению выдано разрешение.
 *  2. Root (su) — если Shizuku недоступен, но есть рабочий su.
 *  3. NONE — привилегированных прав нет; UI переключается на ADB-скрипты и SAF.
 */
class ShellExecutor(
    private val context: Context,
    val logger: CommandLogger
) {
    @Volatile
    private var activeEngine: EngineType = EngineType.NONE

    @Volatile
    private var rootProbed: Boolean = false

    @Volatile
    private var rootAvailable: Boolean = false

    private val mutex = Mutex()

    fun currentEngine(): EngineType = activeEngine

    /**
     * Определяет доступный движок. Если Shizuku уже разрешён, Root не проверяется
     * (приоритет у Shizuku). При forceRootProbe = false используется кэш проверки su.
     */
    suspend fun detectEngine(forceRootProbe: Boolean = true): EngineStatus = withContext(Dispatchers.IO) {
        val shizukuInstalled = runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        }.isSuccess

        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = binderAlive && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        if (!granted && (!rootProbed || forceRootProbe)) {
            rootAvailable = probeRoot()
            rootProbed = true
        }

        val active = when {
            granted -> EngineType.SHIZUKU
            rootAvailable -> EngineType.ROOT
            else -> EngineType.NONE
        }
        activeEngine = active

        EngineStatus(
            active = active,
            shizukuInstalled = shizukuInstalled,
            shizukuBinderAlive = binderAlive,
            shizukuPermissionGranted = granted,
            rootAvailable = rootAvailable,
            checking = false,
            shizukuRequestPending = false
        )
    }

    private fun probeRoot(): Boolean {
        var process: Process? = null
        return try {
            process = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val finished = process.waitFor(ROOT_PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return false
            }
            val output = readStream(process.inputStream)
            process.exitValue() == 0 && output.contains("uid=0")
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { process?.destroy() }
        }
    }

    /**
     * Выполняет команду через активный движок и пишет её в журнал.
     * Команды сериализуются мьютексом, чтобы тяжёлые операции не пересекались.
     */
    suspend fun run(command: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS): CommandResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            val engine = activeEngine
            val logId = logger.start(command, engine)

            if (engine == EngineType.NONE) {
                val message = "Нет привилегированного доступа. Подключите Shizuku или Root либо используйте ADB-скрипт."
                logger.finish(logId, -1, message, 0L, success = false)
                return@withLock CommandResult(command, -1, message, false, 0L)
            }

            val startedAt = SystemClock.elapsedRealtime()
            var process: Process? = null

            try {
                val startedProcess = when (engine) {
                    EngineType.SHIZUKU -> startShizukuProcess(command)
                    EngineType.ROOT -> ProcessBuilder("su", "-c", command).start()
                    EngineType.NONE -> error("Движок не выбран")
                }
                process = startedProcess

                val stdoutRef = AtomicReference("")
                val stderrRef = AtomicReference("")

                val stdoutThread = Thread({
                    stdoutRef.set(readStream(startedProcess.inputStream))
                }, "systemforge-stdout").apply {
                    isDaemon = true
                    start()
                }
                val stderrThread = Thread({
                    stderrRef.set(readStream(startedProcess.errorStream))
                }, "systemforge-stderr").apply {
                    isDaemon = true
                    start()
                }

                // Ожидание завершения с таймаутом.
                val finished = if (startedProcess is ShizukuRemoteProcess) {
                    // Удалённый процесс: базовый Process.waitFor(timeout) опрашивает exitValue(),
                    // а тот через binder бросает IllegalArgumentException, пока процесс жив.
                    // Поэтому используем штатный waitForTimeout из ShizukuRemoteProcess.
                    startedProcess.waitForTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                } else {
                    startedProcess.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
                }

                var timedOut = false
                if (!finished) {
                    timedOut = true
                    runCatching { startedProcess.destroyForcibly() }
                }

                stdoutThread.join(STREAM_JOIN_TIMEOUT_MS)
                stderrThread.join(STREAM_JOIN_TIMEOUT_MS)

                if (stdoutThread.isAlive || stderrThread.isAlive) {
                    // Дочерний процесс мог унаследовать pipe и не завершиться — закрываем потоки,
                    // чтобы фоновые потоки чтения гарантированно разблокировались.
                    runCatching { startedProcess.inputStream.close() }
                    runCatching { startedProcess.errorStream.close() }
                    stdoutThread.join(300L)
                    stderrThread.join(300L)
                }

                val exitCode = if (timedOut) -1 else runCatching { startedProcess.exitValue() }.getOrDefault(-1)
                val stdout = stdoutRef.get().trim()
                val stderr = stderrRef.get().trim()

                val outputBuilder = StringBuilder()
                if (stdout.isNotEmpty()) outputBuilder.append(stdout)
                if (stderr.isNotEmpty()) {
                    if (outputBuilder.isNotEmpty()) outputBuilder.append('\n')
                    outputBuilder.append(stderr)
                }
                if (timedOut) {
                    if (outputBuilder.isNotEmpty()) outputBuilder.append('\n')
                    outputBuilder.append("Команда прервана по таймауту (${timeoutMs / 1000} с).")
                }
                val output = outputBuilder.toString().trim().ifEmpty { "(нет вывода)" }
                val success = !timedOut && exitCode == 0
                val duration = SystemClock.elapsedRealtime() - startedAt

                logger.finish(logId, exitCode, output, duration, success)
                CommandResult(command, exitCode, output, success, duration)
            } catch (t: Throwable) {
                val duration = SystemClock.elapsedRealtime() - startedAt
                val message = t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName
                val output = "Ошибка запуска команды: $message"
                logger.finish(logId, -1, output, duration, success = false)
                CommandResult(command, -1, output, false, duration)
            } finally {
                runCatching { process?.destroy() }
            }
        }
    }

    /**
     * Запускает `sh -c <command>` от имени процесса Shizuku (UID 2000, shell).
     *
     * В Shizuku API 13.1.5 метод `Shizuku.newProcess(String[], String[], String)` объявлен
     * приватным (публичного аналога для запуска shell-процесса нет — только binder-сервисы
     * и UserService). Поэтому вызываем его через reflection: классы Shizuku входят в APK
     * приложения, а не в bootclasspath, и ограничения hidden API на них не распространяются.
     */
    private fun startShizukuProcess(command: String): Process {
        val method = shizukuNewProcess ?: throw IllegalStateException(
            "В установленной версии Shizuku API не найден метод newProcess"
        )
        try {
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null)
                ?: throw IllegalStateException("Shizuku не вернул процесс")
            return process as Process
        } catch (e: java.lang.reflect.InvocationTargetException) {
            // Разворачиваем исключение, выброшенное внутри Shizuku.newProcess,
            // чтобы в журнале и сообщении об ошибке была реальная причина.
            throw (e.targetException ?: e)
        }
    }

    private fun readStream(stream: InputStream): String {
        return try {
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            ""
        }
    }

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        const val DEFAULT_TIMEOUT_MS = 60_000L
        private const val ROOT_PROBE_TIMEOUT_MS = 2_500L
        private const val STREAM_JOIN_TIMEOUT_MS = 1_500L

        private val shizukuNewProcess: java.lang.reflect.Method? by lazy {
            runCatching {
                Shizuku::class.java
                    .getDeclaredMethod(
                        "newProcess",
                        Array<String>::class.java,
                        Array<String>::class.java,
                        String::class.java
                    )
                    .apply { isAccessible = true }
            }.getOrNull()
        }
    }
}
