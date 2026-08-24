package com.aura.ai.domain.productivity

import com.aura.ai.data.productivity.GoalContributionEntity
import com.aura.ai.data.productivity.ProductivityGoalEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class GoalCalculationResult(
    val progress: Long,
    val remaining: Long,
    val percentage: Int, // 0-100+
    val isCompleted: Boolean,
    val daysRemaining: Long?,
    val isOverdue: Boolean,
    val status: String // ON_TRACK, AT_RISK, BEHIND, COMPLETED, OVERDUE, PAUSED
)

object GoalEngine {

    fun calculateProgress(goal: ProductivityGoalEntity, contributions: List<GoalContributionEntity>): Long {
        // Source of truth is the contribution ledger.
        // The contributions simply represent the amount by which the value has changed.
        return contributions.sumOf { it.amount }
    }

    fun calculate(
        goal: ProductivityGoalEntity,
        contributions: List<GoalContributionEntity>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): GoalCalculationResult {
        
        val progressDelta = calculateProgress(goal, contributions)
        
        // For INCREASE: current = starting + progressDelta
        // For DECREASE: current = starting - progressDelta
        val current = when(goal.direction.uppercase()) {
            "DECREASE" -> goal.startingValue - progressDelta
            else -> goal.startingValue + progressDelta
        }
        
        val targetDelta = abs(goal.targetValue - goal.startingValue)
        val achievedDelta = abs(current - goal.startingValue)
        
        val remaining = if (targetDelta > 0) {
            (targetDelta - achievedDelta).coerceAtLeast(0L)
        } else {
            0L
        }
        
        val percentage = if (targetDelta > 0) {
            val p = (achievedDelta.toDouble() / targetDelta.toDouble()) * 100.0
            p.toInt().coerceAtLeast(0)
        } else {
            100 // Target is reached implicitly or invalid
        }
        
        val isCompleted = when(goal.direction.uppercase()) {
            "DECREASE" -> current <= goal.targetValue && targetDelta > 0
            else -> current >= goal.targetValue && targetDelta > 0
        }
        
        var daysRemaining: Long? = null
        var isOverdue = false
        
        if (goal.deadline != null) {
            val deadlineDate = Instant.ofEpochMilli(goal.deadline).atZone(zoneId).toLocalDate()
            val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val days = ChronoUnit.DAYS.between(todayDate, deadlineDate)
            daysRemaining = days
            if (days < 0 && !isCompleted) {
                isOverdue = true
            }
        }
        
        val status = determineStatus(goal, achievedDelta, targetDelta, isCompleted, isOverdue, daysRemaining, nowMillis, zoneId)
        
        return GoalCalculationResult(
            progress = achievedDelta,
            remaining = remaining,
            percentage = percentage,
            isCompleted = isCompleted,
            daysRemaining = daysRemaining,
            isOverdue = isOverdue,
            status = status
        )
    }
    
    private fun determineStatus(
        goal: ProductivityGoalEntity,
        achievedDelta: Long,
        targetDelta: Long,
        isCompleted: Boolean,
        isOverdue: Boolean,
        daysRemaining: Long?,
        nowMillis: Long,
        zoneId: ZoneId
    ): String {
        if (goal.status == "PAUSED") return "PAUSED"
        if (isCompleted) return "COMPLETED"
        if (isOverdue) return "OVERDUE"
        
        if (daysRemaining != null && daysRemaining > 0 && targetDelta > 0) {
            // Calculate pace
            val startDate = Instant.ofEpochMilli(goal.createdAt).atZone(zoneId).toLocalDate()
            val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val daysElapsed = ChronoUnit.DAYS.between(startDate, todayDate).coerceAtLeast(1L)
            
            val totalDuration = ChronoUnit.DAYS.between(startDate, Instant.ofEpochMilli(goal.deadline!!).atZone(zoneId).toLocalDate()).coerceAtLeast(1L)
            val expectedProgress = (targetDelta.toDouble() / totalDuration.toDouble()) * daysElapsed.toDouble()
            
            return when {
                achievedDelta >= expectedProgress -> "ON_TRACK"
                achievedDelta >= expectedProgress * 0.8 -> "AT_RISK"
                else -> "BEHIND"
            }
        }
        
        return "ACTIVE"
    }
}