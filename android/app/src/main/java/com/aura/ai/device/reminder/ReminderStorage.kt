package com.aura.ai.device.reminder

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class ReminderSpec(
    val id: String,
    val title: String,
    val triggerAt: Long,
    val createdAt: Long,
    val isRecurring: Boolean = false // Future proofing
)

class ReminderStorage(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aura_reminders", Context.MODE_PRIVATE)

    fun saveReminder(spec: ReminderSpec) {
        val reminders = getAllReminders().toMutableList()
        // Replace if exists
        reminders.removeAll { it.id == spec.id }
        reminders.add(spec)
        saveAll(reminders)
    }

    fun getReminder(id: String): ReminderSpec? {
        return getAllReminders().find { it.id == id }
    }

    fun deleteReminder(id: String) {
        val reminders = getAllReminders().toMutableList()
        val removed = reminders.removeAll { it.id == id }
        if (removed) {
            saveAll(reminders)
        }
    }

    fun getAllReminders(): List<ReminderSpec> {
        val jsonString = prefs.getString("reminders_list", "[]") ?: "[]"
        val reminders = mutableListOf<ReminderSpec>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                reminders.add(
                    ReminderSpec(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        triggerAt = obj.getLong("triggerAt"),
                        createdAt = obj.getLong("createdAt"),
                        isRecurring = obj.optBoolean("isRecurring", false)
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("AURA_REMINDER", "Error parsing reminders JSON", e)
        }
        return reminders
    }

    private fun saveAll(reminders: List<ReminderSpec>) {
        val jsonArray = JSONArray()
        for (reminder in reminders) {
            val obj = JSONObject().apply {
                put("id", reminder.id)
                put("title", reminder.title)
                put("triggerAt", reminder.triggerAt)
                put("createdAt", reminder.createdAt)
                put("isRecurring", reminder.isRecurring)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("reminders_list", jsonArray.toString()).apply()
    }
}