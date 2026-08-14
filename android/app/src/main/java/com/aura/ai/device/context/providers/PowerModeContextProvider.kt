package com.aura.ai.device.context.providers

import android.content.Context
import android.os.PowerManager
import com.aura.ai.device.context.PowerModeContext

class PowerModeContextProvider(private val context: Context) {

    fun readPowerMode(): PowerModeContext {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return PowerModeContext(
            batterySaverEnabled = powerManager?.isPowerSaveMode ?: false
        )
    }
}
