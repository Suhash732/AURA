import os

base_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main\java\com\aura\ai"

# 1. UI Directories
os.makedirs(os.path.join(base_dir, "ui", "tasks"), exist_ok=True)
os.makedirs(os.path.join(base_dir, "ui", "goals"), exist_ok=True)

# 2. Tasks UI
with open(os.path.join(base_dir, "ui", "tasks", "TaskScreen.kt"), "w") as f:
    f.write("""package com.aura.ai.ui.tasks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// MVP Stub Screen
@Composable
fun TaskScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text(text = "Active Tasks", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Tasks sync via Voice commands (e.g. 'Create a task').")
        
        // MVP: Just show a placeholder list
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listOf("Finish project (HIGH)", "Call John (MEDIUM)")) { taskStr ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = taskStr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
""")

# 3. Goals UI
with open(os.path.join(base_dir, "ui", "goals", "GoalScreen.kt"), "w") as f:
    f.write("""package com.aura.ai.ui.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// MVP Stub Screen
@Composable
fun GoalScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text(text = "Active Goals", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Goals sync via Voice commands (e.g. 'Create a goal').")
        
        // MVP: Just show a placeholder list
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listOf("Read books - 7/20", "Run 5k - 0/5")) { goalStr ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = goalStr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
""")

# 4. MainActivity update
main_activity_path = os.path.join(base_dir, "MainActivity.kt")
with open(main_activity_path, "r") as f:
    main_content = f.read()

imports = """
import com.aura.ai.ui.tasks.TaskScreen
import com.aura.ai.ui.goals.GoalScreen
"""
main_content = main_content.replace("import com.aura.ai.ui.voice.VoiceScreen", "import com.aura.ai.ui.voice.VoiceScreen" + imports)

main_content = main_content.replace(
    'val tabs = listOf("Voice", "Debug", "Memory")',
    'val tabs = listOf("Voice", "Tasks", "Goals", "Memory", "Debug")'
)

when_old = """                        when (selectedTab) {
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
                            1 -> DebugScreen(this@MainActivity)
                            2 -> MemoryScreen(memoryRepository)
                        }"""
when_new = """                        when (selectedTab) {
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
                            3 -> MemoryScreen(memoryRepository)
                            4 -> DebugScreen(this@MainActivity)
                        }"""
main_content = main_content.replace(when_old, when_new)

with open(main_activity_path, "w") as f:
    f.write(main_content)

print("Android UI created and integrated.")
