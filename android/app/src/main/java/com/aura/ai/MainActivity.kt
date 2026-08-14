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

import com.aura.ai.data.AppDatabase
import com.aura.ai.data.MemoryRepository
import com.aura.ai.ui.memory.MemoryScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.aura.ai.ui.voice.VoiceScreen
import com.aura.ai.ui.tasks.TaskScreen
import com.aura.ai.ui.goals.GoalScreen
import com.aura.ai.ui.automation.AutomationScreen
import com.aura.ai.ui.notifications.NotificationScreen
import com.aura.ai.notifications.AuraNotificationManager
import android.os.Build

import com.aura.ai.ui.voice.VoiceViewModel

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle if needed
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        ActionRegistry.register(AlarmAction())
        
        val database = AppDatabase.getDatabase(this)
        val memoryRepository = MemoryRepository(database.memoryDao())
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var selectedTab by remember { mutableStateOf(0) }
                    val tabs = listOf("Voice", "Tasks", "Goals", "Automations", "Notifs", "Memory", "Debug")

                    Column(modifier = Modifier.fillMaxSize()) {
                        TabRow(selectedTabIndex = selectedTab) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(title) }
                                )
                            }
                        }
                        
                        when (selectedTab) {
                            0 -> {
                                val voiceViewModel: VoiceViewModel = viewModel(
                                    factory = object : ViewModelProvider.Factory {
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                            return VoiceViewModel(this@MainActivity.applicationContext) as T
                                        }
                                    }
                                )
                                VoiceScreen(voiceViewModel)
                            }
                            1 -> TaskScreen()
                            2 -> GoalScreen()
                            3 -> AutomationScreen()
                            4 -> NotificationScreen()
                            5 -> MemoryScreen(memoryRepository)
                            6 -> DebugScreen(this@MainActivity)
                        }
                    }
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
