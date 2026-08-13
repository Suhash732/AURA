import os

main_activity_path = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main\java\com\aura\ai\MainActivity.kt"
with open(main_activity_path, "r") as f:
    main_activity = f.read()

imports = """import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.aura.ai.ui.voice.VoiceScreen
import com.aura.ai.ui.voice.VoiceViewModel
"""
main_activity = main_activity.replace("import com.aura.ai.ui.memory.MemoryScreen\n", "import com.aura.ai.ui.memory.MemoryScreen\n" + imports)

tabs_old = 'val tabs = listOf("Debug", "Memory")'
tabs_new = 'val tabs = listOf("Voice", "Debug", "Memory")'
main_activity = main_activity.replace(tabs_old, tabs_new)

when_old = """                        when (selectedTab) {
                            0 -> DebugScreen(this@MainActivity)
                            1 -> MemoryScreen(memoryRepository)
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
                            1 -> DebugScreen(this@MainActivity)
                            2 -> MemoryScreen(memoryRepository)
                        }"""
main_activity = main_activity.replace(when_old, when_new)

with open(main_activity_path, "w") as f:
    f.write(main_activity)

print("MainActivity updated.")
