package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.preferences.SettingsRepository
import com.example.util.DateTimeUtils
import java.util.Calendar

class MonthlyReviewWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsRepo = SettingsRepository(applicationContext)
        val settings = settingsRepo.getSettingsOnce()
        if (!settings.monthlyReminderEnabled) return Result.success()

        val now = Calendar.getInstance()
        val todayDay = now.get(Calendar.DAY_OF_MONTH)
        val currentKey = DateTimeUtils.currentMonthKey()

        if (todayDay != settings.monthlyReminderDay || settings.lastMonthlyReviewNotifiedKey == currentKey) {
            return Result.success()
        }

        // Summarize the current month (or previous month if triggered on day 1)
        val targetCal = Calendar.getInstance().apply {
            if (todayDay == 1) {
                add(Calendar.MONTH, -1)
            }
        }
        val targetYear = targetCal.get(Calendar.YEAR)
        val targetMonth = targetCal.get(Calendar.MONTH)
        val (start, end) = DateTimeUtils.monthRange(targetYear, targetMonth)

        val dao = AppDatabase.getInstance(applicationContext).expenseDao()
        val totalSpent = dao.getTotalBetweenOnce(start, end) ?: 0.0
        val monthLabel = DateTimeUtils.formatMonthYear(targetYear, targetMonth)
        val spentText = DateTimeUtils.formatCurrency(totalSpent, settings.currencyCode)
        val budgetText = DateTimeUtils.formatCurrency(settings.monthlyBudgetLimit, settings.currencyCode)

        val body = if (settings.monthlyBudgetLimit > 0) {
            "Your $monthLabel spending is $spentText against a $budgetText budget. Tap to review charts and adjust next month's goal."
        } else {
            "Your $monthLabel total spending is $spentText. Tap to inspect your category summary."
        }

        NotificationHelper.showMonthlyReviewReminder(
            context = applicationContext,
            title = "Monthly Budget Review",
            message = body
        )
        settingsRepo.markMonthlyReviewNotifiedForMonth(currentKey)
        return Result.success()
    }
}
