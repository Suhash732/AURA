package com.aura.ai.domain.productivity

import com.aura.ai.data.productivity.MilestoneEventEntity
import java.util.UUID

object MilestoneEngine {

    val STREAK_MILESTONES = listOf(3L, 7L, 14L, 30L, 60L, 100L, 180L, 365L)
    val GOAL_MILESTONES = listOf(25L, 50L, 75L, 100L) // Percentages

    /**
     * Checks if a new habit streak milestone has been reached that isn't already recorded.
     * Returns a new MilestoneEventEntity if a new milestone is detected.
     */
    fun checkStreakMilestone(
        habitId: String,
        currentStreak: Int,
        existingMilestones: List<MilestoneEventEntity>,
        nowMillis: Long
    ): MilestoneEventEntity? {
        val highestReached = STREAK_MILESTONES.filter { it <= currentStreak.toLong() }.maxOrNull()
        
        if (highestReached != null) {
            val typeStr = "${highestReached}_DAY_STREAK"
            val alreadyRecorded = existingMilestones.any { it.milestoneType == typeStr }
            
            if (!alreadyRecorded) {
                return MilestoneEventEntity(
                    id = UUID.randomUUID().toString(),
                    entityId = habitId,
                    entityType = "HABIT",
                    milestoneType = typeStr,
                    milestoneValue = highestReached,
                    timestamp = nowMillis,
                    acknowledged = false
                )
            }
        }
        return null
    }

    /**
     * Checks if a new goal percentage milestone has been reached.
     */
    fun checkGoalMilestone(
        goalId: String,
        percentage: Int,
        existingMilestones: List<MilestoneEventEntity>,
        nowMillis: Long
    ): MilestoneEventEntity? {
        val highestReached = GOAL_MILESTONES.filter { it <= percentage.toLong() }.maxOrNull()
        
        if (highestReached != null) {
            val typeStr = if (highestReached == 100L) "GOAL_COMPLETED" else "GOAL_${highestReached}_PERCENT"
            val alreadyRecorded = existingMilestones.any { it.milestoneType == typeStr }
            
            if (!alreadyRecorded) {
                return MilestoneEventEntity(
                    id = UUID.randomUUID().toString(),
                    entityId = goalId,
                    entityType = "GOAL",
                    milestoneType = typeStr,
                    milestoneValue = highestReached,
                    timestamp = nowMillis,
                    acknowledged = false
                )
            }
        }
        return null
    }
}