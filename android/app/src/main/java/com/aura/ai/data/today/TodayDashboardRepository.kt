package com.aura.ai.data.today

import com.aura.ai.data.TaskDao
import com.aura.ai.data.ReminderDao
import com.aura.ai.data.productivity.ProductivityRepository
import com.aura.ai.data.finance.FinanceRepository
import com.aura.ai.domain.finance.FinanceSummary
import com.aura.ai.domain.finance.FinancePeriodType
import com.aura.ai.domain.productivity.GoalEngine
import com.aura.ai.domain.productivity.StreakEngine
import com.aura.ai.domain.today.*
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class TodayDashboardRepository(
    private val taskDao: TaskDao,
    private val reminderDao: ReminderDao,
    private val productivityRepo: ProductivityRepository,
    private val financeRepo: FinanceRepository
) {

    fun observeDashboardState(targetDate: LocalDate, zoneId: ZoneId): Flow<TodayDashboardState> {
        val targetStartOfDay = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val targetEndOfDay = targetDate.atTime(LocalTime.MAX).atZone(zoneId).toInstant().toEpochMilli()
        val nowMillis = Instant.now().toEpochMilli()

        val financeFlow = combine(
            financeRepo.getTransactionsForPeriod(FinancePeriodType.WEEKLY, targetStartOfDay, zoneId).onStart { emit(emptyList()) },
            financeRepo.getSummaryForPeriod(FinancePeriodType.WEEKLY, targetStartOfDay, zoneId).onStart { 
                emit(FinanceSummary(0, 0, 0, 0, emptyMap())) 
            }
        ) { t, s -> Pair(t, s) }

        return combine(
            taskDao.getActiveTasks().onStart { emit(emptyList()) },
            reminderDao.observeActiveReminders().onStart { emit(emptyList()) },
            productivityRepo.getActiveHabits().onStart { emit(emptyList()) },
            productivityRepo.getActiveGoals().onStart { emit(emptyList()) },
            financeFlow
        ) { tasks, reminders, habits, goals, financePair ->
            
            val transactions = financePair.first
            val financeSummary = financePair.second
            
            val (todayTasks, overdueTasks) = processTasks(tasks, targetDate, zoneId)
            val todayReminders = processReminders(reminders, targetDate, zoneId)
            val todayHabits = processHabits(habits, targetDate, targetStartOfDay, zoneId)
            val todayGoals = processGoals(goals, targetStartOfDay, zoneId)
            
            var spentToday = 0L
            var incomeToday = 0L
            for (t in transactions) {
                if (t.status != "ACTIVE") continue
                val tDate = Instant.ofEpochMilli(t.transactionTimestamp).atZone(zoneId).toLocalDate()
                if (tDate == targetDate) {
                    if (t.type == "EXPENSE") spentToday += t.amountMinorUnits
                    else if (t.type == "INCOME" && t.description != "Initial Funds") incomeToday += t.amountMinorUnits
                }
            }
            
            val topCat = financeSummary.categoryTotals.maxByOrNull { it.value }
            val financeUiModel = if (transactions.isEmpty() && financeSummary.remainingBalance == 0L) {
                null
            } else {
                TodayFinanceUiModel(
                    spentToday = spentToday,
                    incomeToday = incomeToday,
                    periodRemaining = financeSummary.remainingBalance,
                    topCategory = topCat?.key?.name,
                    topCategoryAmount = topCat?.value
                )
            }
            
            val allDashboardTasks = (overdueTasks + todayTasks).distinctBy { it.id }.take(5)
            
            val totalHabitsDue = todayHabits.count { it.isCompletedToday || it.isStreakAtRisk }
            val completedHabits = todayHabits.count { it.isCompletedToday }
            val totalTasksDue = todayTasks.size
            val completedTasks = 0 // ACTIVE tasks query omits completed
            
            val totalActionables = totalHabitsDue + totalTasksDue
            val completedActionables = completedHabits
            
            val progressPercent = if (totalActionables > 0) ((completedActionables.toFloat() / totalActionables.toFloat()) * 100).toInt() else 100
            val progressLabel = if (totalActionables == 0) "All caught up" else "$completedActionables / $totalActionables completed"

            val priorityMessage = determinePriorityMessage(overdueTasks, todayHabits, todayReminders, todayTasks, todayGoals)

            val formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d")

            TodayDashboardState(
                currentDate = targetDate,
                greeting = getGreeting(targetDate, zoneId),
                dateString = targetDate.format(formatter),
                isLoading = false,
                error = null,
                tasks = allDashboardTasks,
                reminders = todayReminders.take(3),
                habits = todayHabits,
                goals = todayGoals.take(3),
                financeSummary = financeUiModel,
                overallProgressPercentage = progressPercent,
                progressLabel = progressLabel,
                priorityMessage = priorityMessage
            )
        }.catch { e ->
            emit(TodayDashboardState(isLoading = false, error = e.message ?: "Failed to load dashboard"))
        }
    }
    
    private fun getGreeting(targetDate: LocalDate, zoneId: ZoneId): String {
        val now = Instant.now().atZone(zoneId)
        if (now.toLocalDate() != targetDate) {
            return if (targetDate.isBefore(now.toLocalDate())) "Past Activity" else "Upcoming Activity"
        }
        val hour = now.hour
        return when (hour) {
            in 5..11 -> "Good morning \uD83D\uDC4B"
            in 12..16 -> "Good afternoon \uD83D\uDC4B"
            in 17..20 -> "Good evening \uD83D\uDC4B"
            else -> "Good night \uD83C\uDF19"
        }
    }

    private fun processTasks(
        tasks: List<com.aura.ai.data.TaskEntity>, 
        targetDate: LocalDate, 
        zoneId: ZoneId
    ): Pair<List<TodayTaskUiModel>, List<TodayTaskUiModel>> {
        val todayTasks = mutableListOf<TodayTaskUiModel>()
        val overdueTasks = mutableListOf<TodayTaskUiModel>()
        val now = Instant.now()
        
        for (task in tasks) {
            var isOverdue = false
            var isDueToday = false
            var dueEpoch: Long? = null
            var dueText: String? = null
            
            if (!task.dueAt.isNullOrBlank()) {
                try {
                    val inst = Instant.parse(task.dueAt)
                    dueEpoch = inst.toEpochMilli()
                    val taskLocalDate = inst.atZone(zoneId).toLocalDate()
                    isDueToday = (taskLocalDate == targetDate)
                    if (inst.isBefore(now) && !isDueToday && taskLocalDate.isBefore(targetDate)) {
                        isOverdue = true
                    } else if (inst.isBefore(now) && isDueToday && inst.atZone(zoneId).toLocalTime().isBefore(now.atZone(zoneId).toLocalTime())) {
                         isOverdue = true
                    }
                    
                    dueText = if (isOverdue && !isDueToday) {
                        "Overdue"
                    } else {
                        DateTimeFormatter.ofPattern("h:mm a").format(inst.atZone(zoneId))
                    }
                } catch (e: Exception) {
                }
            } else {
                 isDueToday = true 
            }
            
            val uiModel = TodayTaskUiModel(
                id = task.id,
                title = task.title,
                isCompleted = (task.status == "COMPLETED"),
                dueAtText = dueText,
                isOverdue = isOverdue,
                priority = task.priority,
                dueAtEpochMillis = dueEpoch
            )
            
            if (isOverdue) overdueTasks.add(uiModel)
            else if (isDueToday) todayTasks.add(uiModel)
        }
        
        return Pair(todayTasks.sortedBy { it.priority }, overdueTasks.sortedBy { it.priority })
    }
    
    private fun processReminders(
        reminders: List<com.aura.ai.data.ReminderEntity>, 
        targetDate: LocalDate,
        zoneId: ZoneId
    ): List<TodayReminderUiModel> {
        val uiReminders = mutableListOf<TodayReminderUiModel>()
        for (rem in reminders) {
            val remDate = Instant.ofEpochMilli(rem.nextTriggerAtEpochMillis).atZone(zoneId).toLocalDate()
            if (remDate == targetDate) {
                uiReminders.add(
                    TodayReminderUiModel(
                        id = rem.id,
                        title = rem.title,
                        timeText = DateTimeFormatter.ofPattern("h:mm a").format(Instant.ofEpochMilli(rem.nextTriggerAtEpochMillis).atZone(zoneId)),
                        epochMillis = rem.nextTriggerAtEpochMillis
                    )
                )
            }
        }
        return uiReminders.sortedBy { it.epochMillis }
    }
    
    private suspend fun processHabits(
        habits: List<com.aura.ai.data.productivity.ProductivityHabitEntity>, 
        targetDate: LocalDate,
        targetEpochMillis: Long,
        zoneId: ZoneId
    ): List<TodayHabitUiModel> {
        val uiHabits = mutableListOf<TodayHabitUiModel>()
        for (habit in habits) {
            val completions = productivityRepo.getCompletionsForHabitSync(habit.id)
            val result = StreakEngine.calculate(habit, completions, targetEpochMillis, zoneId)
            
            if (result.isDueToday || result.isCompletedToday) {
                uiHabits.add(
                    TodayHabitUiModel(
                        id = habit.id,
                        name = habit.name,
                        scheduleText = if (habit.frequencyType == "DAILY") "Every day" else "Scheduled",
                        isCompletedToday = result.isCompletedToday,
                        currentStreak = result.currentStreak,
                        bestStreak = result.longestStreak,
                        isStreakAtRisk = result.isStreakAtRisk
                    )
                )
            }
        }
        return uiHabits.sortedBy { it.isCompletedToday }
    }
    
    private suspend fun processGoals(
        goals: List<com.aura.ai.data.productivity.ProductivityGoalEntity>,
        targetEpochMillis: Long,
        zoneId: ZoneId
    ): List<TodayGoalUiModel> {
        val uiGoals = mutableListOf<TodayGoalUiModel>()
        for (goal in goals) {
            val contributions = productivityRepo.getContributionsForGoalSync(goal.id)
            val result = GoalEngine.calculate(goal, contributions, targetEpochMillis, zoneId)
            
            val isMoney = goal.measurementType == "MONEY"
            val targetAmount = if (isMoney) goal.targetValue / 100 else goal.targetValue
            
            val remainingAmount = if (isMoney) result.remaining / 100 else result.remaining
            val remainingText = if (isMoney) "₹$remainingAmount remaining" else "$remainingAmount ${goal.unit} remaining"
            
            val progressText = if (isMoney) "₹${result.progress / 100} / ₹$targetAmount" else "${result.progress} / $targetAmount ${goal.unit}"
            
            val hasRecent = contributions.any { Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate().isAfter(Instant.ofEpochMilli(targetEpochMillis).atZone(zoneId).toLocalDate().minusDays(7)) }
            
            uiGoals.add(
                TodayGoalUiModel(
                    id = goal.id,
                    title = goal.title,
                    category = goal.category,
                    progressText = progressText,
                    percentage = result.percentage,
                    remainingText = remainingText,
                    hasRecentActivity = hasRecent
                )
            )
        }
        return uiGoals.filter { it.percentage < 100 }.sortedByDescending { it.hasRecentActivity }
    }
    
    private fun determinePriorityMessage(
        overdueTasks: List<TodayTaskUiModel>,
        todayHabits: List<TodayHabitUiModel>,
        todayReminders: List<TodayReminderUiModel>,
        todayTasks: List<TodayTaskUiModel>,
        todayGoals: List<TodayGoalUiModel>
    ): String? {
        if (overdueTasks.isNotEmpty()) {
            return "You have ${overdueTasks.size} overdue task${if(overdueTasks.size > 1) "s" else ""}."
        }
        
        val riskHabits = todayHabits.filter { it.isStreakAtRisk && !it.isCompletedToday }
        if (riskHabits.isNotEmpty()) {
             return "Complete '${riskHabits.first().name}' to protect your streak."
        }
        
        if (todayReminders.isNotEmpty()) {
             return "Upcoming: ${todayReminders.first().title} at ${todayReminders.first().timeText}"
        }
        
        if (todayTasks.isNotEmpty()) {
             return "You have ${todayTasks.size} task${if(todayTasks.size > 1) "s" else ""} due today."
        }
        
        return null
    }
}