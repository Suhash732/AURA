package com.aura.ai.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.aura.ai.emotional.database.EmotionalSessionEntity
import com.aura.ai.emotional.database.MoodSnapshotEntity
import com.aura.ai.emotional.database.ActiveSituationEntity

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `todo_items` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `date` TEXT, `dueTime` TEXT, `isCompleted` INTEGER NOT NULL, `priority` TEXT NOT NULL, `source` TEXT NOT NULL, `position` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderTime` TEXT, `createdAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, `completedAt` TEXT, PRIMARY KEY(`id`))"
        )
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `productivity_goals` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `targetHours` REAL NOT NULL, `currentHours` REAL NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `goal_contributions` (`id` TEXT NOT NULL, `goalId` TEXT NOT NULL, `date` TEXT NOT NULL, `hoursLogged` REAL NOT NULL, `note` TEXT NOT NULL, `createdAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `productivity_habits` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `frequency` TEXT NOT NULL, `timeOfDay` TEXT, `streak` INTEGER NOT NULL, `longestStreak` INTEGER NOT NULL, `status` TEXT NOT NULL, `createdAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `habit_completions` (`id` TEXT NOT NULL, `habitId` TEXT NOT NULL, `date` TEXT NOT NULL, `completedAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `milestone_events` (`id` TEXT NOT NULL, `relatedId` TEXT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `achievedAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `finance_transactions` (`id` TEXT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `finance_budgets` (`id` TEXT NOT NULL, `category` TEXT NOT NULL, `limitAmount` REAL NOT NULL, `period` TEXT NOT NULL, `createdAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `emotional_sessions` (`id` TEXT NOT NULL, `startedAt` TEXT NOT NULL, `endedAt` TEXT, `primaryMood` TEXT, `summary` TEXT, `significantInsights` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `mood_snapshots` (`id` TEXT NOT NULL, `sessionId` TEXT NOT NULL, `timestamp` TEXT NOT NULL, `mood` TEXT NOT NULL, `intensity` INTEGER NOT NULL, `triggers` TEXT NOT NULL, `notes` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `active_situations` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `status` TEXT NOT NULL, `startedAt` TEXT NOT NULL, `lastDiscussedAt` TEXT NOT NULL, `resolutionNotes` TEXT, PRIMARY KEY(`id`))"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `reminders` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `triggerTime` INTEGER NOT NULL, `isRecurring` INTEGER NOT NULL, `recurrencePattern` TEXT, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(database: SupportSQLiteDatabase) {
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `notifications` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `notificationType` TEXT NOT NULL, `priority` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `isRead` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `automations` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT, `enabled` INTEGER NOT NULL, `triggerType` TEXT NOT NULL, `triggerConfig` TEXT NOT NULL, `actionCapabilityId` TEXT NOT NULL, `actionArguments` TEXT NOT NULL, `status` TEXT NOT NULL, `nextRunAt` TEXT, `lastRunAt` TEXT, `lastResult` TEXT, `runCount` INTEGER NOT NULL, `failureCount` INTEGER NOT NULL, `executionState` TEXT NOT NULL, PRIMARY KEY(`id`))")
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT, `status` TEXT NOT NULL, `priority` TEXT NOT NULL, `dueAt` TEXT, `goalId` TEXT, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT, `status` TEXT NOT NULL, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT, `deadline` TEXT, PRIMARY KEY(`id`))")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE finance_transactions ADD COLUMN externalReferenceId TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE finance_transactions ADD COLUMN detectionConfidence REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE finance_transactions ADD COLUMN reviewStatus TEXT DEFAULT NULL")
    }
}

@Database(entities = [
    MemoryEntity::class, 
    TaskEntity::class, 
    GoalEntity::class, 
    AutomationEntity::class, 
    NotificationEntity::class,
    ReminderEntity::class,
    EmotionalSessionEntity::class,
    MoodSnapshotEntity::class,
    ActiveSituationEntity::class,
    com.aura.ai.data.finance.FinanceTransactionEntity::class,
    com.aura.ai.data.finance.FinanceBudgetEntity::class,
    com.aura.ai.data.productivity.ProductivityGoalEntity::class,
    com.aura.ai.data.productivity.GoalContributionEntity::class,
    com.aura.ai.data.productivity.ProductivityHabitEntity::class,
    com.aura.ai.data.productivity.HabitCompletionEntity::class,
    com.aura.ai.data.productivity.MilestoneEventEntity::class,
    com.aura.ai.data.todo.TodoItemEntity::class
], version = 11, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun taskDao(): TaskDao
    abstract fun goalDao(): GoalDao
    abstract fun automationDao(): AutomationDao
    abstract fun notificationDao(): NotificationDao
    abstract fun reminderDao(): ReminderDao
    
    abstract fun emotionalSessionDao(): com.aura.ai.emotional.database.EmotionalSessionDao
    abstract fun moodSnapshotDao(): com.aura.ai.emotional.database.MoodSnapshotDao
    abstract fun activeSituationDao(): com.aura.ai.emotional.database.ActiveSituationDao
    
    abstract fun financeDao(): com.aura.ai.data.finance.FinanceDao
    abstract fun productivityDao(): com.aura.ai.data.productivity.ProductivityDao
    abstract fun todoDao(): com.aura.ai.data.todo.TodoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aura_database"
                )
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


