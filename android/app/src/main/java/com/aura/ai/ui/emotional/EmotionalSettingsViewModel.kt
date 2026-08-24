
package com.aura.ai.ui.emotional

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.AppDatabase
import com.aura.ai.emotional.repository.EmotionalRepository
import kotlinx.coroutines.launch

class EmotionalSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = EmotionalRepository(
        database.emotionalSessionDao(),
        database.moodSnapshotDao(),
        database.activeSituationDao()
    )
    
    fun clearEmotionalHistory() {
        viewModelScope.launch {
            // repository.clearHistory()
        }
    }
}

