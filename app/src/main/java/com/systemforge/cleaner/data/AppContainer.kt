package com.systemforge.cleaner.data

import android.content.Context

/** Ручной DI-контейнер приложения (без сторонних библиотек). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val logger: CommandLogger = CommandLogger()
    val shell: ShellExecutor = ShellExecutor(appContext, logger)
    val settings: SettingsStore = SettingsStore(appContext)
    val debloatRepository: DebloatRepository = DebloatRepository(appContext, shell)
    val storageRepository: StorageRepository = StorageRepository(shell)
    val processRepository: ProcessRepository = ProcessRepository(appContext, shell)
    val safCleaner: SafCleaner = SafCleaner(appContext)
}
