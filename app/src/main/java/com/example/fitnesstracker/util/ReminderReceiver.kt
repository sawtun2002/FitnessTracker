package com.example.fitnesstracker.util

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.GoalRepository
import com.example.fitnesstracker.ui.dashboard.DashboardActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fires a local notification reminding the user to log today's workout, or
 * celebrating a goal reached. Satisfies Task 1(a)'s push-notification point.
 * Scheduled via AlarmScheduler.
 *
 * If a WEEKLY/MONTHLY goal streak is about to lapse, that takes priority over the
 * generic EXTRA_TITLE/EXTRA_MESSAGE - see GoalReminderPicker.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val fallbackTitle = intent.getStringExtra(EXTRA_TITLE) ?: "Time to move!"
        val fallbackMessage = intent.getStringExtra(EXTRA_MESSAGE) ?: "You haven't logged a workout today - keep your streak going."

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val streakMessage = SessionManager(context).userId?.let { userId ->
                    val goals = GoalRepository(context).getAllForUser(userId).first()
                    GoalReminderPicker.pickMessage(goals)
                }
                val title = if (streakMessage != null) "Streak at risk!" else fallbackTitle
                notify(context, title = title, message = streakMessage ?: fallbackMessage)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun notify(context: Context, title: String, message: String) {
        val openAppIntent = Intent(context, DashboardActivity::class.java)
        val pendingIntent = android.app.PendingIntent.getActivity(
            context, 0, openAppIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, "fitness_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val NOTIFICATION_ID = 1001
    }
}
