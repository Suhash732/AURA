package com.aura.ai.device.context.providers

import android.content.Context
import android.os.PowerManager
import com.aura.ai.device.context.ScreenContext

class ScreenContextProvider(private val context: Context) {

    fun readScreen(): ScreenContext {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val interactive = powerManager?.isInteractive ?: true
        return ScreenContext(
            screenOn = interactive,
            interactive = interactive
        )
    }
}
