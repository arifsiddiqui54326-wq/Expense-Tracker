package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {

    const val CHANNEL_DAILY = "pocket_ledger_daily_reminder"
    const val CHANNEL_MONTHLY = "pocket_ledger_monthly_review"
    const val CHANNEL_BUDGET = "pocket_ledger_budget_alert"

    private const val NOTIF_ID_DAILY = 1001
    private const val NOTIF_ID_MONTHLY = 1002
    private const val NOTIF_ID_BUDGET = 1003

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY,
                context.getString(R.string.notif_channel_daily_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_daily_desc)
            }

            val monthlyChannel = NotificationChannel(
                CHANNEL_MONTHLY,
                context.getString(R.string.notif_channel_monthly_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_monthly_desc)
            }

            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET,
                context.getString(R.string.notif_channel_budget_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_budget_desc)
            }

            manager.createNotificationChannel(dailyChannel)
            manager.createNotificationChannel(monthlyChannel)
            manager.createNotificationChannel(budgetChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showDailyReminder(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_DAILY,
            notificationId = NOTIF_ID_DAILY,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    fun showMonthlyReviewReminder(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_MONTHLY,
            notificationId = NOTIF_ID_MONTHLY,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    fun showBudgetExceededAlert(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_BUDGET,
            notificationId = NOTIF_ID_BUDGET,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        priority: Int
    ) {
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
