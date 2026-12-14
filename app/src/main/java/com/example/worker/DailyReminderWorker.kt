package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.preferences.SettingsRepository
import com.example.util.DateTimeUtils

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext).getSettingsOnce()
        if (!settings.dailyReminderEnabled) return Result.success()

        val dao = AppDatabase.getInstance(applicationContext).expenseDao()
        val start = DateTimeUtils.startOfDay()
        val end = DateTimeUtils.endOfDay()
        val todayCount = dao.getCountBetweenOnce(start, end)
        val todayTotal = dao.getTotalBetweenOnce(start, end) ?: 0.0

        val formattedTotal = DateTimeUtils.formatCurrency(todayTotal, settings.currencyCode)
        val (title, body) = if (todayCount == 0) {
            "Time to log today's expenses" to
                "You haven't recorded any expenses yet today. Take 10 seconds to keep PocketLedger up to date."
        } else {
            val entriesLabel = if (todayCount == 1) "1 expense" else "$todayCount expenses"
            "Daily expense check-in" to
                "You've tracked $entriesLabel ($formattedTotal) today. Tap to add anything else from your day."
        }

        NotificationHelper.showDailyReminder(applicationContext, title, body)
        return Result.success()
    }
}
