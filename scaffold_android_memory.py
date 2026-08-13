import os

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android"
os.chdir(root_dir)

# 1. Update project build.gradle.kts
with open("build.gradle.kts", "r") as f:
    proj_build = f.read()
if "com.google.devtools.ksp" not in proj_build:
    proj_build = proj_build.replace('id("org.jetbrains.kotlin.plugin.compose") version "2.0.0" apply false', 'id("org.jetbrains.kotlin.plugin.compose") version "2.0.0" apply false\n    id("com.google.devtools.ksp") version "2.0.0-1.0.21" apply false')
    with open("build.gradle.kts", "w") as f:
        f.write(proj_build)

# 2. Update app build.gradle.kts
with open("app/build.gradle.kts", "r") as f:
    app_build = f.read()

if "com.google.devtools.ksp" not in app_build:
    app_build = app_build.replace('id("org.jetbrains.kotlin.plugin.compose")', 'id("org.jetbrains.kotlin.plugin.compose")\n    id("com.google.devtools.ksp")')
    
    room_deps = """
    val room_version = "2.6.1"
    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    ksp("androidx.room:room-compiler:$room_version")
"""
    app_build = app_build.replace('dependencies {', f'dependencies {{{room_deps}')
    with open("app/build.gradle.kts", "w") as f:
        f.write(app_build)

# 3. Create Room classes
os.makedirs(r"app\src\main\java\com\aura\ai\data", exist_ok=True)

with open(r"app\src\main\java\com\aura\ai\data\MemoryEntity.kt", "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey
    val id: String,
    val fact: String,
    val category: String,
    val confidence: Float,
    val source: String,
    val importance: Float,
    val createdAt: Long,
    val updatedAt: Long,
    val isExplicit: Boolean
)
""")

with open(r"app\src\main\java\com\aura\ai\data\MemoryDao.kt", "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY importance DESC, updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE fact LIKE '%' || :query || '%'")
    fun searchMemories(query: String): Flow<List<MemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity)

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Delete
    suspend fun deleteMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories")
    suspend fun deleteAllMemories()
}
""")

with open(r"app\src\main\java\com\aura\ai\data\AppDatabase.kt", "w") as f:
    f.write("""package com.aura.ai.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [MemoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aura_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
""")

with open(r"app\src\main\java\com\aura\ai\data\MemoryRepository.kt", "w") as f:
    f.write("""package com.aura.ai.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MemoryRepository(private val dao: MemoryDao) {
    fun getMemories(): Flow<List<MemoryEntity>> = dao.observeMemories()
    fun searchMemories(query: String): Flow<List<MemoryEntity>> = dao.searchMemories(query)

    suspend fun insert(fact: String, category: String, confidence: Float = 1.0f, importance: Float = 0.5f, isExplicit: Boolean = true) {
        val now = System.currentTimeMillis()
        val mem = MemoryEntity(
            id = UUID.randomUUID().toString(),
            fact = fact,
            category = category,
            confidence = confidence,
            source = if (isExplicit) "USER_EXPLICIT" else "AI_INFERRED",
            importance = importance,
            createdAt = now,
            updatedAt = now,
            isExplicit = isExplicit
        )
        dao.insertMemory(mem)
    }

    suspend fun update(memory: MemoryEntity) {
        dao.updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun delete(memory: MemoryEntity) {
        dao.deleteMemory(memory)
    }

    suspend fun deleteAll() {
        dao.deleteAllMemories()
    }
}
""")

# 4. Create Memory UI
os.makedirs(r"app\src\main\java\com\aura\ai\ui\memory", exist_ok=True)

with open(r"app\src\main\java\com\aura\ai\ui\memory\MemoryScreen.kt", "w") as f:
    f.write("""package com.aura.ai.ui.memory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aura.ai.data.MemoryEntity
import com.aura.ai.data.MemoryRepository
import kotlinx.coroutines.launch

@Composable
fun MemoryScreen(repository: MemoryRepository) {
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    
    val memoriesFlow = if (searchQuery.isBlank()) {
        repository.getMemories()
    } else {
        repository.searchMemories(searchQuery)
    }
    
    val memories by memoriesFlow.collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "AURA Memory", style = MaterialTheme.typography.headlineMedium)
        
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search memories") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(memories) { memory ->
                MemoryCard(
                    memory = memory,
                    onDelete = {
                        coroutineScope.launch { repository.delete(memory) }
                    }
                )
            }
        }
    }
}

@Composable
fun MemoryCard(memory: MemoryEntity, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = memory.fact, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Category: ${memory.category} | Confidence: ${(memory.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Source: ${memory.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Forget Memory")
            }
        }
    }
}
""")

print("Android Memory Scaffolded successfully.")
