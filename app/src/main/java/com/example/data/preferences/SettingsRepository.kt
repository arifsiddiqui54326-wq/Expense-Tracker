package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pocket_ledger_settings"
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromName(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

data class UserSettings(
    val monthlyBudgetLimit: Double = 1500.0,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    val monthlyReminderEnabled: Boolean = true,
    val monthlyReminderDay: Int = 1,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencyCode: String = "USD",
    val lastBudgetAlertMonthKey: String = "",
    val lastMonthlyReviewNotifiedKey: String = "",
    val biometricLockEnabled: Boolean = false,
    val allowDeviceCredentialFallback: Boolean = true,
    val hasFallbackPin: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MONTHLY_BUDGET_LIMIT = doublePreferencesKey("monthly_budget_limit")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val MONTHLY_REMINDER_ENABLED = booleanPreferencesKey("monthly_reminder_enabled")
        val MONTHLY_REMINDER_DAY = intPreferencesKey("monthly_reminder_day")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val LAST_BUDGET_ALERT_MONTH = stringPreferencesKey("last_budget_alert_month")
        val LAST_MONTHLY_REVIEW_NOTIFIED = stringPreferencesKey("last_monthly_review_notified")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val ALLOW_DEVICE_CREDENTIAL_FALLBACK = booleanPreferencesKey("allow_device_credential_fallback")
        val FALLBACK_PIN_HASH = stringPreferencesKey("fallback_pin_hash")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        UserSettings(
            monthlyBudgetLimit = prefs[Keys.MONTHLY_BUDGET_LIMIT] ?: 1500.0,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 20,
            dailyReminderMinute = prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0,
            monthlyReminderEnabled = prefs[Keys.MONTHLY_REMINDER_ENABLED] ?: true,
            monthlyReminderDay = prefs[Keys.MONTHLY_REMINDER_DAY] ?: 1,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "USD",
            lastBudgetAlertMonthKey = prefs[Keys.LAST_BUDGET_ALERT_MONTH] ?: "",
            lastMonthlyReviewNotifiedKey = prefs[Keys.LAST_MONTHLY_REVIEW_NOTIFIED] ?: "",
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            allowDeviceCredentialFallback = prefs[Keys.ALLOW_DEVICE_CREDENTIAL_FALLBACK] ?: true,
            hasFallbackPin = !prefs[Keys.FALLBACK_PIN_HASH].isNullOrBlank()
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setMonthlyBudgetLimit(limit: Double) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET_LIMIT] = limit.coerceAtLeast(0.0)
            // Reset alert flag so crossing the new limit triggers a fresh alert
            prefs[Keys.LAST_BUDGET_ALERT_MONTH] = ""
        }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setDailyReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setMonthlyReminderEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setMonthlyReminderDay(day: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_REMINDER_DAY] = day.coerceIn(1, 28)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setCurrencyCode(code: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = code
        }
    }

    suspend fun markBudgetAlertShownForMonth(monthKey: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_BUDGET_ALERT_MONTH] = monthKey
        }
    }

    suspend fun markMonthlyReviewNotifiedForMonth(monthKey: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_MONTHLY_REVIEW_NOTIFIED] = monthKey
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setAllowDeviceCredentialFallback(allowed: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ALLOW_DEVICE_CREDENTIAL_FALLBACK] = allowed
        }
    }

    suspend fun setFallbackPin(pin: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.FALLBACK_PIN_HASH] = hashPin(pin)
        }
    }

    suspend fun clearFallbackPin() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.FALLBACK_PIN_HASH)
        }
    }

    suspend fun verifyFallbackPin(pin: String): Boolean {
        val storedHash = context.settingsDataStore.data.first()[Keys.FALLBACK_PIN_HASH]
            ?: return false
        return storedHash == hashPin(pin)
    }

    private fun hashPin(pin: String): String {
        val salted = "PocketLedger::PinSalt::$pin"
        val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
