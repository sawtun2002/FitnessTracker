package com.example.fitnesstracker.util

import com.example.fitnesstracker.model.Goal
import com.example.fitnesstracker.model.GoalPeriod
import java.util.Date

/**
 * Pure "what should today's reminder say" logic, kept separate from ReminderReceiver so
 * it's testable on the plain JVM without touching Room/AlarmManager/NotificationManager -
 * same reasoning as StatsCalculator/TrendsCalculator.
 */
object GoalReminderPicker {

    /** Null when nothing is at risk - caller falls back to its own generic message. */
    fun pickMessage(goals: List<Goal>, today: Date = Date()): String? {
        val atRisk = goals.filter { goal ->
            goal.period != GoalPeriod.ONE_TIME &&
                !goal.isAchieved() &&
                PeriodUtils.daysRemaining(today, goal.period) <= 1
        }
        val goal = atRisk.maxByOrNull { it.currentStreak } ?: return null

        val label = goal.activityType?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Overall"
        val periodWord = if (goal.period == GoalPeriod.WEEKLY) "week" else "month"
        val streakClause = if (goal.currentStreak > 0) {
            " Your ${goal.currentStreak}-$periodWord streak ends today"
        } else {
            " Today's the last day"
        }
        return "$label goal:$streakClause - log a workout to keep it going!"
    }
}
