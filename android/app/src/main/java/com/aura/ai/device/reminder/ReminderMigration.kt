package com.aura.ai.device.reminder

import android.content.Context
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.ReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.TimeZone

object ReminderMigration {
    
    suspend fun migrateIfNecessary(context: Context, database: AppDatabase) {
        val prefs = context.getSharedPreferences("aura_reminders", Context.MODE_PRIVATE)
        val isMigrated = prefs.getBoolean("v2_migrated", false)
        
        if (isMigrated) return
        
        val jsonString = prefs.getString("reminders_list", "[]") ?: "[]"
        if (jsonString == "[]") {
            prefs.edit().putBoolean("v2_migrated", true).apply()
            return
        }

        withContext(Dispatchers.IO) {
            try {
                val jsonArray = JSONArray(jsonString)
                val dao = database.reminderDao()
                
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val triggerAt = obj.getLong("triggerAt")
                    
                    // Simple migration logic
                    val entity = ReminderEntity(
                        id = obj.getString("id"),
                        memoryId = null,
                        title = obj.getString("title"),
                        triggerAtEpochMillis = triggerAt,
                        nextTriggerAtEpochMillis = triggerAt,
                        timezoneId = TimeZone.getDefault().id,
                        repeatType = "NONE",
                        repeatInterval = 0,
                        dayOfWeek = null,
                        dayOfMonth = null,
                        monthOfYear = null,
                        originalDateText = null,
                        originalTimeText = null,
                        status = if (triggerAt > System.currentTimeMillis()) "ACTIVE" else "COMPLETED",
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = System.currentTimeMillis()
                    )
                    
                    dao.insertReminder(entity)
                }
                
                // Keep the JSON for safety but mark migrated
                prefs.edit().putBoolean("v2_migrated", true).apply()
                android.util.Log.i("AURA_REMINDER_MIGRATION", "Successfully migrated ${jsonArray.length()} reminders to Room.")
            } catch (e: Exception) {
                android.util.Log.e("AURA_REMINDER_MIGRATION", "Error migrating reminders from V1 to V2", e)
            }
        }
    }
}