package com.aura.ai.voice.reminder

import java.time.ZonedDateTime

/**
 * Represents the structured scheduling intent parsed from the user's voice command.
 * This is decoupled from the actual Room entity or AlarmManager scheduling logic.
 */
data class ReminderSchedule(
    val title: String,
    val triggerDateTime: ZonedDateTime,
    val repeatType: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY, YEARLY, CUSTOM
    val repeatInterval: Int = 1,
    val dayOfWeek: Int? = null,
    val dayOfMonth: Int? = null,
    val monthOfYear: Int? = null,
    val originalDateText: String? = null,
    val originalTimeText: String? = null
)
