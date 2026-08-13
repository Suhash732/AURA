import os

base_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main\java\com\aura\ai"

# 1. Android Models/Entities
data_dir = os.path.join(base_dir, "data")

with open(os.path.join(data_dir, "TaskEntity.kt"), "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    val status: String,
    val priority: String,
    val dueAt: String?,
    val goalId: String?
)
""")

with open(os.path.join(data_dir, "GoalEntity.kt"), "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    val status: String,
    val targetValue: Float?,
    val currentValue: Float,
    val unit: String?,
    val deadline: String?
)
""")

# 2. DAOs
with open(os.path.join(data_dir, "TaskDao.kt"), "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE status IN ('PENDING', 'IN_PROGRESS')")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)
    
    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}
""")

with open(os.path.join(data_dir, "GoalDao.kt"), "w") as f:
    f.write("""package com.aura.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE status = 'ACTIVE'")
    fun getActiveGoals(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<GoalEntity>)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("DELETE FROM goals")
    suspend fun clearAll()
}
""")

# 3. Update AppDatabase.kt (Bump version safely)
db_path = os.path.join(data_dir, "AppDatabase.kt")
with open(db_path, "r") as f:
    db_content = f.read()

# Replace version=1 with version=2
db_content = db_content.replace('version = 1', 'version = 2')
db_content = db_content.replace(
    'entities = [MemoryEntity::class]',
    'entities = [MemoryEntity::class, TaskEntity::class, GoalEntity::class]'
)
db_content = db_content.replace(
    'abstract fun memoryDao(): MemoryDao',
    'abstract fun memoryDao(): MemoryDao\n    abstract fun taskDao(): TaskDao\n    abstract fun goalDao(): GoalDao'
)

# Add fallbackToDestructiveMigration since it's an MVP and Room schemas are mostly cached data, 
# BUT user requested "Existing Memory data must survive the database upgrade. If migration is required, provide an explicit Room migration."
migration_code = """
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT, `status` TEXT NOT NULL, `priority` TEXT NOT NULL, `dueAt` TEXT, `goalId` TEXT, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT, `status` TEXT NOT NULL, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT, `deadline` TEXT, PRIMARY KEY(`id`))")
    }
}
"""

if "MIGRATION_1_2" not in db_content:
    db_content = db_content.replace("import androidx.room.RoomDatabase", "import androidx.room.RoomDatabase\n" + migration_code)
    db_content = db_content.replace(
        "Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, \"aura_db\")",
        "Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, \"aura_db\")\n                .addMigrations(MIGRATION_1_2)"
    )

with open(db_path, "w") as f:
    f.write(db_content)

print("Android data layer created.")
