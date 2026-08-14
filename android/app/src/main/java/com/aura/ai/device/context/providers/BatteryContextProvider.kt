package com.aura.ai.device.context.providers

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.aura.ai.device.context.BatteryContext
import com.aura.ai.device.context.PowerModeContext

class BatteryContextProvider(private val context: Context) {

    fun readBattery(): BatteryContext {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus: Intent? = context.registerReceiver(null, intentFilter)

        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percentage = if (level != -1 && scale > 0) ((level.toFloat() / scale.toFloat()) * 100).toInt() else -1

        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                       status == BatteryManager.BATTERY_STATUS_FULL

        val plugged = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val chargingType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "WIRELESS"
            else -> "NONE"
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaverEnabled = powerManager?.isPowerSaveMode ?: false

        return BatteryContext(
            percentage = if (percentage < 0) 0 else percentage,
            charging = charging,
            chargingType = chargingType,
            batterySaverEnabled = batterySaverEnabled
        )
    }

    fun readPowerMode(): PowerModeContext {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return PowerModeContext(batterySaverEnabled = powerManager?.isPowerSaveMode ?: false)
    }
}
