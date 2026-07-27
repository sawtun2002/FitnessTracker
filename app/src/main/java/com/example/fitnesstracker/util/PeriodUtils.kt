package com.example.fitnesstracker.util

import com.example.fitnesstracker.model.GoalPeriod
import java.util.Calendar
import java.util.Date

/**
 * Bucketing helpers shared by TrendsCalculator (weekly chart buckets) and
 * GoalRepository (weekly/monthly goal periods + streaks) so both compute
 * "which period does this date fall in" the same way.
 */
object PeriodUtils {

    /** Start of the Monday-Sunday week containing [date], time zeroed. */
    fun startOfWeek(date: Date): Date {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.firstDayOfWeek = Calendar.MONDAY
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        zeroTime(cal)
        return cal.time
    }

    /** Start of the calendar month containing [date], time zeroed. */
    fun startOfMonth(date: Date): Date {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.DAY_OF_MONTH, 1)
        zeroTime(cal)
        return cal.time
    }

    /** Steps one period backward from [periodStart] (which must already be a period start). */
    fun previousPeriod(periodStart: Date, period: GoalPeriod): Date {
        val cal = Calendar.getInstance()
        cal.time = periodStart
        when (period) {
            GoalPeriod.WEEKLY -> cal.add(Calendar.DAY_OF_MONTH, -7)
            GoalPeriod.MONTHLY -> cal.add(Calendar.MONTH, -1)
            GoalPeriod.ONE_TIME -> Unit
        }
        return cal.time
    }

    /** Whole days until [date]'s current period ends (0 = today is the last day of the period). */
    fun daysRemaining(date: Date, period: GoalPeriod): Int {
        val currentPeriodStart = when (period) {
            GoalPeriod.WEEKLY -> startOfWeek(date)
            GoalPeriod.MONTHLY -> startOfMonth(date)
            GoalPeriod.ONE_TIME -> return Int.MAX_VALUE
        }
        val cal = Calendar.getInstance()
        cal.time = currentPeriodStart
        when (period) {
            GoalPeriod.WEEKLY -> cal.add(Calendar.DAY_OF_MONTH, 7)
            GoalPeriod.MONTHLY -> cal.add(Calendar.MONTH, 1)
            GoalPeriod.ONE_TIME -> Unit
        }
        val diffMillis = cal.timeInMillis - date.time
        return (diffMillis / MILLIS_PER_DAY).toInt()
    }

    private fun zeroTime(cal: Calendar) {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
    }

    private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
}
