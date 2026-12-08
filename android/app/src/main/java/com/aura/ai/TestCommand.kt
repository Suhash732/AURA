package com.aura.ai
import android.content.Context
import android.util.Log
import kotlinx.coroutines.runBlocking
import com.aura.ai.device.app.AppLaunchCapabilityHandler
import com.aura.ai.voice.LocalCommandRouter

fun testAppLaunchBackground(context: Context) {
    runBlocking {
        val call = LocalCommandRouter.route("Launch Instagram")
        if (call != null) {
            val handler = AppLaunchCapabilityHandler(context)
            val result = handler.execute(call)
            Log.i("AURA_TEST", "Result status: ${result.status}, message: ${result.message}, errorCode: ${result.errorCode}")
        } else {
            Log.i("AURA_TEST", "Call is null")
        }
    }
}
