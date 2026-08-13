package com.aura.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aura.ai.actions.*
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        ActionRegistry.register(AlarmAction())
        
        setContent {
            MaterialTheme {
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
                resultText = "Capability: ${result.capability}\nStatus: ${result.status}\nData: ${result.data?.message}\nError: ${result.errorMessage}\nVerification: ${result.verificationStatus}"
            }
        }) {
            Text("Test Alarm (05:00)")
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = resultText)
    }
}
