package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.data.repository.ExpenseRepository
import com.example.util.DateTimeUtils
import com.example.util.PdfExpenseExporter
import com.example.worker.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    fun saveMonthlyBudget(amount: Double) {
        viewModelScope.launch {
            settingsRepository.setMonthlyBudgetLimit(amount)
        }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDailyReminderEnabled(enabled)
            val current = settingsRepository.getSettingsOnce()
            if (enabled) {
                ReminderScheduler.scheduleDailyReminder(
                    appContext,
                    current.dailyReminderHour,
                    current.dailyReminderMinute
                )
            } else {
                ReminderScheduler.cancelDailyReminder(appContext)
            }
        }
    }

    fun setDailyReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setDailyReminderTime(hour, minute)
            val current = settingsRepository.getSettingsOnce()
            if (current.dailyReminderEnabled) {
                ReminderScheduler.scheduleDailyReminder(appContext, hour, minute)
            }
        }
    }

    fun setMonthlyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMonthlyReminderEnabled(enabled)
            if (enabled) {
                ReminderScheduler.scheduleMonthlyReview(appContext)
            } else {
                ReminderScheduler.cancelMonthlyReview(appContext)
            }
        }
    }

    fun setMonthlyReminderDay(day: Int) {
        viewModelScope.launch {
            settingsRepository.setMonthlyReminderDay(day)
            val current = settingsRepository.getSettingsOnce()
            if (current.monthlyReminderEnabled) {
                ReminderScheduler.scheduleMonthlyReview(appContext)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch {
            settingsRepository.setCurrencyCode(code)
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setBiometricLockEnabled(enabled)
        }
    }

    fun setAllowDeviceCredentialFallback(allowed: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAllowDeviceCredentialFallback(allowed)
        }
    }

    fun setFallbackPin(pin: String) {
        viewModelScope.launch {
            settingsRepository.setFallbackPin(pin)
        }
    }

    fun clearFallbackPin() {
        viewModelScope.launch {
            settingsRepository.clearFallbackPin()
        }
    }

    suspend fun verifyFallbackPin(pin: String): Boolean =
        settingsRepository.verifyFallbackPin(pin)

    fun currentMonthPdfFileName(): String =
        "PocketLedger_${DateTimeUtils.currentMonthKey()}.pdf"

    suspend fun exportCurrentMonthPdfToUri(context: Context, destinationUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val (year, month) = DateTimeUtils.currentYearMonth()
                val (start, end) = DateTimeUtils.monthRange(year, month)
                val expenses = expenseRepository.getExpensesBetweenOnce(start, end)
                val currentSettings = settingsRepository.getSettingsOnce()
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    PdfExpenseExporter.exportToStream(
                        outputStream = out,
                        monthLabel = DateTimeUtils.formatMonthYear(year, month),
                        expenses = expenses,
                        monthlyBudget = currentSettings.monthlyBudgetLimit,
                        currencyCode = currentSettings.currencyCode
                    )
                } ?: return@withContext false
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun createCurrentMonthShareablePdfUri(context: Context): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val (year, month) = DateTimeUtils.currentYearMonth()
                val (start, end) = DateTimeUtils.monthRange(year, month)
                val expenses = expenseRepository.getExpensesBetweenOnce(start, end)
                val currentSettings = settingsRepository.getSettingsOnce()
                PdfExpenseExporter.exportToShareableUri(
                    context = context,
                    monthLabel = DateTimeUtils.formatMonthYear(year, month),
                    fileName = currentMonthPdfFileName(),
                    expenses = expenses,
                    monthlyBudget = currentSettings.monthlyBudgetLimit,
                    currencyCode = currentSettings.currencyCode
                )
            } catch (_: Exception) {
                null
            }
        }
}
