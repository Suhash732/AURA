package com.aura.ai.domain.productivity

import com.aura.ai.data.productivity.HabitCompletionEntity
import com.aura.ai.data.productivity.ProductivityHabitEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.DayOfWeek

data class HabitCalculationResult(
    val isDueToday: Boolean,
    val isCompletedToday: Boolean,
    val isStreakAtRisk: Boolean,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate: Int // percentage 0-100
)

object StreakEngine {

    /**
     * Calculates the streak based on completion history and schedule.
     */
    fun calculate(
        habit: ProductivityHabitEntity,
        completions: List<HabitCompletionEntity>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): HabitCalculationResult {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        
        // Sort completions chronologically by date
        val validCompletions = completions.filter { it.status == "ACTIVE" }
        val completionDates = validCompletions.mapNotNull { 
            try {
                LocalDate.parse(it.completionDate, DateTimeFormatter.ISO_LOCAL_DATE)
            } catch (e: Exception) {
                null
            }
        }.distinct().sorted()

        val isCompletedToday = completionDates.contains(today)
        var currentStreak = 0
        var longestStreak = 0
        var isStreakAtRisk = false
        var isDueToday = false
        
        val startDate = Instant.ofEpochMilli(habit.startDate).atZone(zoneId).toLocalDate()
        val totalDays = ChronoUnit.DAYS.between(startDate, today).coerceAtLeast(1).toInt()
        val totalDueDays = calculateTotalDueDays(habit, startDate, today)
        
        val completionRate = if (totalDueDays > 0) {
            ((completionDates.size.toDouble() / totalDueDays.toDouble()) * 100).toInt().coerceIn(0, 100)
        } else {
            if (completionDates.isNotEmpty()) 100 else 0
        }

        if (habit.frequencyType == "DAILY") {
            isDueToday = true
            isStreakAtRisk = !isCompletedToday
            
            var tempStreak = 0
            for (date in completionDates) {
                tempStreak++
                if (tempStreak > longestStreak) {
                    longestStreak = tempStreak
                }
            }
            
            // Calculate current streak by walking backward from today
            var checkDate = today
            if (completionDates.contains(checkDate)) {
                currentStreak++
                checkDate = checkDate.minusDays(1)
            } else {
                // If not completed today, check if it was completed yesterday
                checkDate = checkDate.minusDays(1)
            }
            
            while (completionDates.contains(checkDate)) {
                currentStreak++
                checkDate = checkDate.minusDays(1)
            }
            
        } else if (habit.frequencyType == "CUSTOM") {
            // E.g., specific weekdays "1,3,5"
            val targetDays = habit.schedule?.split(",")?.mapNotNull { it.toIntOrNull() }?.map { DayOfWeek.of(it) } ?: emptyList()
            isDueToday = targetDays.contains(today.dayOfWeek)
            isStreakAtRisk = isDueToday && !isCompletedToday
            
            var checkDate = today
            // Walk backward over all days since start date
            var tempStreak = 0
            var tempLongest = 0
            
            var iterDate = startDate
            while (!iterDate.isAfter(today)) {
                if (targetDays.contains(iterDate.dayOfWeek)) {
                    if (completionDates.contains(iterDate)) {
                        tempStreak++
                        if (tempStreak > tempLongest) tempLongest = tempStreak
                    } else {
                        if (iterDate != today) {
                            tempStreak = 0
                        }
                    }
                }
                iterDate = iterDate.plusDays(1)
            }
            longestStreak = tempLongest
            
            // Calculate current streak walking backwards
            iterDate = today
            while (!iterDate.isBefore(startDate)) {
                if (targetDays.contains(iterDate.dayOfWeek)) {
                    if (completionDates.contains(iterDate)) {
                        currentStreak++
                    } else {
                        if (iterDate != today) {
                            break
                        }
                    }
                }
                iterDate = iterDate.minusDays(1)
            }
        }
        
        return HabitCalculationResult(
            isDueToday = isDueToday,
            isCompletedToday = isCompletedToday,
            isStreakAtRisk = isStreakAtRisk,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            completionRate = completionRate
        )
    }
    
    private fun calculateTotalDueDays(habit: ProductivityHabitEntity, startDate: LocalDate, endDate: LocalDate): Int {
        var dueDays = 0
        var iter = startDate
        
        if (habit.frequencyType == "DAILY") {
            return ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        }
        
        val targetDays = habit.schedule?.split(",")?.mapNotNull { it.toIntOrNull() }?.map { DayOfWeek.of(it) } ?: emptyList()
        while (!iter.isAfter(endDate)) {
            if (targetDays.contains(iter.dayOfWeek)) {
                dueDays++
            }
            iter = iter.plusDays(1)
        }
        return dueDays
    }
}