
package com.aura.ai.ui.emotional

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotionalCheckInScreen(
    initialMood: String?,
    onTalkToAura: (String, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val moods = listOf(
        Pair("GREAT", "Great"),
        Pair("GOOD", "Good"),
        Pair("OKAY", "Okay"),
        Pair("STRESSED", "Stressed"),
        Pair("LOW", "Low"),
        Pair("TIRED", "Tired"),
        Pair("ANXIOUS", "Anxious")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 100.dp)
    ) {
        AuraTopBar(title = "Check In", actionIcon = Icons.Default.ArrowBack, onActionClick = onNavigateBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AuraSpacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "How are you doing today?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Spacer(modifier = Modifier.height(AuraSpacing.xxl))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.md)
            ) {
                moods.forEach { (moodKey, moodLabel) ->
                    SuggestionChip(
                        onClick = { onTalkToAura(moodKey, "") },
                        label = { Text(moodLabel, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
