import os

base_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main\java\com\aura\ai"

# 1. Android Models/Entities
data_dir = os.path.join(base_dir, "data")

with open(os.path.join(data_dir, "AutomationEntity.kt"), "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "automations")
data class AutomationEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String?,
    val enabled: Boolean,
    val triggerType: String,
    val triggerConfig: String,
    val actionCapabilityId: String,
    val actionArguments: String,
    val status: String,
    val nextRunAt: String?,
    val lastRunAt: String?,
    val lastResult: String?,
    val runCount: Int,
    val failureCount: Int,
    val executionState: String
)
""")

# 2. DAOs
with open(os.path.join(data_dir, "AutomationDao.kt"), "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations")
    fun getAllAutomations(): Flow<List<AutomationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomation(automation: AutomationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomations(automations: List<AutomationEntity>)

    @Query("DELETE FROM automations WHERE id = :id")
    suspend fun deleteAutomation(id: String)
    
    @Query("DELETE FROM automations")
    suspend fun clearAll()
}
""")

# 3. Update AppDatabase.kt
db_path = os.path.join(data_dir, "AppDatabase.kt")
with open(db_path, "r") as f:
    db_content = f.read()

# Bump version safely
db_content = db_content.replace('version = 2', 'version = 3')
db_content = db_content.replace(
    'GoalEntity::class]',
    'GoalEntity::class, AutomationEntity::class]'
)
db_content = db_content.replace(
    'abstract fun goalDao(): GoalDao',
    'abstract fun goalDao(): GoalDao\n    abstract fun automationDao(): AutomationDao'
)

migration_code = """
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `automations` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT, `enabled` INTEGER NOT NULL, `triggerType` TEXT NOT NULL, `triggerConfig` TEXT NOT NULL, `actionCapabilityId` TEXT NOT NULL, `actionArguments` TEXT NOT NULL, `status` TEXT NOT NULL, `nextRunAt` TEXT, `lastRunAt` TEXT, `lastResult` TEXT, `runCount` INTEGER NOT NULL, `failureCount` INTEGER NOT NULL, `executionState` TEXT NOT NULL, PRIMARY KEY(`id`))")
    }
}
"""

if "MIGRATION_2_3" not in db_content:
    db_content = db_content.replace("val MIGRATION_1_2 = object : Migration(1, 2) {", migration_code + "\nval MIGRATION_1_2 = object : Migration(1, 2) {")
    db_content = db_content.replace(
        ".addMigrations(MIGRATION_1_2)",
        ".addMigrations(MIGRATION_1_2, MIGRATION_2_3)"
    )

with open(db_path, "w") as f:
    f.write(db_content)

# 4. Automations UI
os.makedirs(os.path.join(base_dir, "ui", "automation"), exist_ok=True)
with open(os.path.join(base_dir, "ui", "automation", "AutomationScreen.kt"), "w") as f:
    f.write("""package com.aura.ai.ui.automation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AutomationScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text(text = "Active Automations", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Automations sync via Voice commands (e.g. 'Remind me daily at 8AM').")
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listOf("Morning Reminder (07:00) - ENABLED", "Weekly Review (Monday 18:00) - ENABLED")) { autoStr ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = autoStr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
""")

# 5. MainActivity update
main_activity_path = os.path.join(base_dir, "MainActivity.kt")
with open(main_activity_path, "r") as f:
    main_content = f.read()

if "AutomationScreen" not in main_content:
    main_content = main_content.replace("import com.aura.ai.ui.goals.GoalScreen", "import com.aura.ai.ui.goals.GoalScreen\nimport com.aura.ai.ui.automation.AutomationScreen")
    main_content = main_content.replace(
        'val tabs = listOf("Voice", "Tasks", "Goals", "Memory", "Debug")',
        'val tabs = listOf("Voice", "Tasks", "Goals", "Automations", "Memory", "Debug")'
    )
    when_old = """                            1 -> TaskScreen()
                            2 -> GoalScreen()
                            3 -> MemoryScreen(memoryRepository)
                            4 -> DebugScreen(this@MainActivity)"""
    when_new = """                            1 -> TaskScreen()
                            2 -> GoalScreen()
                            3 -> AutomationScreen()
                            4 -> MemoryScreen(memoryRepository)
                            5 -> DebugScreen(this@MainActivity)"""
    main_content = main_content.replace(when_old, when_new)

    with open(main_activity_path, "w") as f:
        f.write(main_content)

print("Android UI and DB created.")
