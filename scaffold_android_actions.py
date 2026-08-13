import os
import xml.etree.ElementTree as ET

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main"
os.chdir(root_dir)

# 1. Update AndroidManifest.xml
manifest_path = "AndroidManifest.xml"
tree = ET.parse(manifest_path)
root = tree.getroot()

# Check if SET_ALARM permission exists, if not add it
perm = "com.android.alarm.permission.SET_ALARM"
exists = False
for child in root.findall("uses-permission"):
    if child.get("{http://schemas.android.com/apk/res/android}name") == perm:
        exists = True
        break
if not exists:
    perm_elem = ET.Element("uses-permission", {"android:name": perm})
    root.insert(0, perm_elem)
    tree.write(manifest_path, xml_declaration=True, encoding="utf-8")

# 2. Create Android Kotlin structure
actions_dir = "java/com/aura/ai/actions"
os.makedirs(actions_dir, exist_ok=True)

with open(f"{actions_dir}/AndroidAction.kt", "w") as f:
    f.write("""package com.aura.ai.actions

import android.content.Context

interface AndroidAction<TInput, TOutput> {
    val capabilityId: String
    val requiredPermission: String?
    
    fun execute(context: Context, input: TInput): AndroidActionResult<TOutput>
}
""")

with open(f"{actions_dir}/AndroidActionResult.kt", "w") as f:
    f.write("""package com.aura.ai.actions

data class AndroidActionResult<T>(
    val status: Status,
    val capability: String,
    val data: T? = null,
    val errorMessage: String? = null,
    val verificationStatus: VerificationStatus
) {
    enum class Status {
        SUCCESS, FAILED, PERMISSION_REQUIRED
    }

    enum class VerificationStatus {
        VERIFIED, VERIFICATION_FAILED, NOT_VERIFIABLE
    }
}
""")

with open(f"{actions_dir}/ActionRegistry.kt", "w") as f:
    f.write("""package com.aura.ai.actions

object ActionRegistry {
    private val actions = mutableMapOf<String, AndroidAction<*, *>>()

    fun register(action: AndroidAction<*, *>) {
        actions[action.capabilityId] = action
    }

    fun getAction(capabilityId: String): AndroidAction<*, *>? {
        return actions[capabilityId]
    }
}
""")

with open(f"{actions_dir}/AlarmAction.kt", "w") as f:
    f.write("""package com.aura.ai.actions

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

data class AlarmInput(val hour: Int, val minute: Int)
data class AlarmOutput(val message: String)

class AlarmAction : AndroidAction<AlarmInput, AlarmOutput> {
    override val capabilityId = "ANDROID_ALARM_CREATE"
    override val requiredPermission = "com.android.alarm.permission.SET_ALARM"

    override fun execute(context: Context, input: AlarmInput): AndroidActionResult<AlarmOutput> {
        // 1. Double Validation (protect device boundary)
        if (input.hour !in 0..23 || input.minute !in 0..59) {
            return AndroidActionResult(
                status = AndroidActionResult.Status.FAILED,
                capability = capabilityId,
                errorMessage = "Invalid time parameters.",
                verificationStatus = AndroidActionResult.VerificationStatus.VERIFICATION_FAILED
            )
        }

        // 2. Permission Check
        if (ContextCompat.checkSelfPermission(context, requiredPermission!!) != PackageManager.PERMISSION_GRANTED) {
            return AndroidActionResult(
                status = AndroidActionResult.Status.PERMISSION_REQUIRED,
                capability = capabilityId,
                errorMessage = "SET_ALARM permission is required.",
                verificationStatus = AndroidActionResult.VerificationStatus.NOT_VERIFIABLE
            )
        }

        // 3. Execution (AlarmClock API delegates to the system alarm app)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, input.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, input.minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                
                // 4. Verification
                // The Android AlarmClock API (ACTION_SET_ALARM) does not provide an immediate 
                // callback or programmatic way to definitively verify if the external clock 
                // application actually saved the alarm. Therefore, verification is NOT_VERIFIABLE.
                return AndroidActionResult(
                    status = AndroidActionResult.Status.SUCCESS,
                    capability = capabilityId,
                    data = AlarmOutput("Alarm requested for ${input.hour}:${input.minute}"),
                    verificationStatus = AndroidActionResult.VerificationStatus.NOT_VERIFIABLE
                )
            } else {
                return AndroidActionResult(
                    status = AndroidActionResult.Status.FAILED,
                    capability = capabilityId,
                    errorMessage = "No clock application found to handle alarm intent.",
                    verificationStatus = AndroidActionResult.VerificationStatus.VERIFICATION_FAILED
                )
            }
        } catch (e: Exception) {
            return AndroidActionResult(
                status = AndroidActionResult.Status.FAILED,
                capability = capabilityId,
                errorMessage = "Execution failed: ${e.message}",
                verificationStatus = AndroidActionResult.VerificationStatus.VERIFICATION_FAILED
            )
        }
    }
}
""")

# 3. Minimal Debug UI in MainActivity
main_activity_path = "java/com/aura/ai/MainActivity.kt"
with open(main_activity_path, "w") as f:
    f.write("""package com.aura.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aura.ai.actions.*
import com.aura.ai.ui.theme.AuraTheme
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        ActionRegistry.register(AlarmAction())
        
        setContent {
            AuraTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DebugScreen(this)
                }
            }
        }
    }
}

@Composable
fun DebugScreen(activity: ComponentActivity) {
    var resultText by remember { mutableStateOf("No action executed yet.") }
    
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "AURA AI Foundation", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(onClick = {
            val action = ActionRegistry.getAction("ANDROID_ALARM_CREATE") as? AlarmAction
            if (action != null) {
                val input = AlarmInput(hour = 5, minute = 0)
                val result = action.execute(activity, input)
                resultText = "Capability: ${result.capability}\\nStatus: ${result.status}\\nData: ${result.data?.message}\\nError: ${result.errorMessage}\\nVerification: ${result.verificationStatus}"
            }
        }) {
            Text("Test Alarm (05:00)")
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = resultText)
    }
}
""")

print("Android Actions Scaffolded successfully.")
