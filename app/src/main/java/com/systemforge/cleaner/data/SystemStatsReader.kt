package com.systemforge.cleaner.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.systemforge.cleaner.data.model.DeviceInfo

object SystemStatsReader {

    fun read(context: Context): DeviceInfo {
        val appContext = context.applicationContext

        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)

        val statFs = StatFs(Environment.getDataDirectory().absolutePath)
        val totalStorage = statFs.totalBytes
        val freeStorage = statFs.availableBytes

        val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryPercent = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.coerceIn(0, 100) ?: 0
        val charging = readChargingState(appContext) ?: (batteryManager?.isCharging == true)

        val manufacturer = Build.MANUFACTURER
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Android" }

        return DeviceInfo(
            manufacturer = manufacturer,
            model = Build.MODEL ?: "",
            androidRelease = Build.VERSION.RELEASE ?: "",
            sdkInt = Build.VERSION.SDK_INT,
            oemSkin = detectOemSkin(),
            abis = Build.SUPPORTED_ABIS?.joinToString(", ") ?: "",
            totalRam = memoryInfo.totalMem,
            availRam = memoryInfo.availMem,
            totalStorage = totalStorage,
            freeStorage = freeStorage,
            batteryPercent = batteryPercent,
            charging = charging
        )
    }

    private fun readChargingState(context: Context): Boolean? {
        return try {
            val intent = context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return null
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        } catch (_: Throwable) {
            null
        }
    }

    private fun detectOemSkin(): String {
        val hyperOs = getProp("ro.mi.os.version.name")
        if (!hyperOs.isNullOrBlank()) return "HyperOS $hyperOs"

        val miui = getProp("ro.miui.ui.version.name")
        if (!miui.isNullOrBlank()) return "MIUI $miui"

        val oplus = getProp("ro.build.version.oplusrom")
            ?: getProp("ro.build.version.oplusrom.display")
        if (!oplus.isNullOrBlank()) return "ColorOS / Realme UI $oplus"

        val oneUi = getProp("ro.build.version.oneui")
        if (!oneUi.isNullOrBlank()) return "One UI $oneUi"

        val emui = getProp("ro.build.version.emui")
        if (!emui.isNullOrBlank()) return "EMUI $emui"

        val magic = getProp("ro.build.version.magic")
        if (!magic.isNullOrBlank()) return "MagicOS $magic"

        val origin = getProp("ro.vivo.os.version")
            ?: getProp("ro.vivo.os.name")
        if (!origin.isNullOrBlank()) return "OriginOS / Funtouch $origin"

        val joy = getProp("ro.build.version.joyui")
        if (!joy.isNullOrBlank()) return "JoyUI $joy"

        return "Android ${Build.VERSION.RELEASE}"
    }

    private fun getProp(key: String): String? {
        return try {
            val process = ProcessBuilder("getprop", key).redirectErrorStream(true).start()
            val finished = process.waitFor(1, java.util.concurrent.TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return null
            }
            val value = process.inputStream.bufferedReader().use { it.readText() }.trim()
            value.ifEmpty { null }
        } catch (_: Throwable) {
            null
        }
    }
}
