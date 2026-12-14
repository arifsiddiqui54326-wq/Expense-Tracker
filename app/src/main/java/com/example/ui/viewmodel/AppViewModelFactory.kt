package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.PocketLedgerApp

class AppViewModelFactory(
    private val app: PocketLedgerApp,
    private val editingExpenseId: Long? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(
                    expenseRepository = app.expenseRepository,
                    settingsRepository = app.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(AddExpenseViewModel::class.java) -> {
                AddExpenseViewModel(
                    appContext = app.applicationContext,
                    expenseRepository = app.expenseRepository,
                    settingsRepository = app.settingsRepository,
                    editingExpenseId = editingExpenseId
                ) as T
            }
            modelClass.isAssignableFrom(SummaryViewModel::class.java) -> {
                SummaryViewModel(
                    expenseRepository = app.expenseRepository,
                    settingsRepository = app.settingsRepository
                ) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    appContext = app.applicationContext,
                    settingsRepository = app.settingsRepository,
                    expenseRepository = app.expenseRepository
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        fun from(context: Context, editingExpenseId: Long? = null): AppViewModelFactory {
            return AppViewModelFactory(
                app = context.applicationContext as PocketLedgerApp,
                editingExpenseId = editingExpenseId
            )
        }
    }
}
