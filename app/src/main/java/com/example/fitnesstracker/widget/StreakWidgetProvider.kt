package com.example.fitnesstracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.GoalRepository
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.ui.auth.LoginActivity
import com.example.fitnesstracker.ui.dashboard.DashboardActivity
import com.example.fitnesstracker.ui.logworkout.LogWorkoutActivity
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home-screen glance: whichever WEEKLY/MONTHLY goal has the longest current streak,
 * plus a one-tap shortcut into LogWorkoutActivity. Reuses GoalRepository's existing
 * streak computation rather than re-deriving it - same logic ReminderReceiver relies on.
 */
class StreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun updateOne(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_streak)
        val userId = SessionManager(context).userId

        if (userId == null) {
            views.setTextViewText(R.id.widgetStreakNumber, "-")
            views.setTextViewText(R.id.widgetStreakLabel, "Log in to see your streak")
            views.setOnClickPendingIntent(R.id.widgetRoot, openActivity(context, LoginActivity::class.java, REQUEST_ROOT))
        } else {
            val goals = GoalRepository(context).getAllForUser(userId).first()
            val best = goals
                .filter { it.period != GoalPeriod.ONE_TIME && it.currentStreak > 0 }
                .maxByOrNull { it.currentStreak }

            if (best != null) {
                val periodWord = if (best.period == GoalPeriod.WEEKLY) "week" else "month"
                views.setTextViewText(R.id.widgetStreakNumber, best.currentStreak.toString())
                views.setTextViewText(R.id.widgetStreakLabel, "$periodWord streak")
            } else {
                views.setTextViewText(R.id.widgetStreakNumber, "0")
                views.setTextViewText(R.id.widgetStreakLabel, "Log a workout to start a streak")
            }
            views.setOnClickPendingIntent(R.id.widgetRoot, openActivity(context, DashboardActivity::class.java, REQUEST_ROOT))
        }

        views.setOnClickPendingIntent(R.id.widgetAddButton, openActivity(context, LogWorkoutActivity::class.java, REQUEST_ADD))
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun openActivity(context: Context, activityClass: Class<*>, requestCode: Int): PendingIntent {
        val intent = Intent(context, activityClass).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQUEST_ROOT = 1
        private const val REQUEST_ADD = 2

        /** Called by the repositories after a workout/goal changes, so the widget doesn't
         *  have to wait for the system's ~30-minute minimum update interval. */
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StreakWidgetProvider::class.java))
            if (ids.isEmpty()) return
            context.sendBroadcast(
                Intent(context, StreakWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
            )
        }
    }
}
