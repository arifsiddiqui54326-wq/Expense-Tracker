package com.example.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.preferences.UserSettings
import com.example.util.DateTimeUtils
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val DAILY_WORK_NAME = "pocket_ledger_daily_reminder_work"
    private const val MONTHLY_WORK_NAME = "pocket_ledger_monthly_review_work"

    fun syncSchedules(context: Context, settings: UserSettings) {
        if (settings.dailyReminderEnabled) {
            scheduleDailyReminder(context, settings.dailyReminderHour, settings.dailyReminderMinute)
        } else {
            cancelDailyReminder(context)
        }

        if (settings.monthlyReminderEnabled) {
            scheduleMonthlyReview(context)
        } else {
            cancelMonthlyReview(context)
        }
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        val delayMillis = DateTimeUtils.delayUntilNextDailyTime(hour, minute)
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelDailyReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY_WORK_NAME)
    }

    fun scheduleMonthlyReview(context: Context) {
        val delayMillis = DateTimeUtils.delayUntilNextDailyTime(9, 0)
        val request = PeriodicWorkRequestBuilder<MonthlyReviewWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            MONTHLY_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelMonthlyReview(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(MONTHLY_WORK_NAME)
    }
}
