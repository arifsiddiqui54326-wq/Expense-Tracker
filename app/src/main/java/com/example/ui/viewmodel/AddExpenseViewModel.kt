package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.ExpenseRepository
import com.example.util.DateTimeUtils
import com.example.worker.NotificationHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddExpenseUiState(
    val expenseId: Long? = null,
    val amountInput: String = "",
    val amountError: Boolean = false,
    val selectedCategory: ExpenseCategory = ExpenseCategory.FOOD,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val currencyCode: String = "USD",
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false
) {
    val isEditMode: Boolean get() = expenseId != null
}

sealed interface AddExpenseEvent {
    data class Saved(
        val isUpdate: Boolean,
        val budgetExceeded: Boolean,
        val monthTotalFormatted: String,
        val budgetLimitFormatted: String
    ) : AddExpenseEvent

    data object Deleted : AddExpenseEvent
}

class AddExpenseViewModel(
    private val appContext: Context,
    private val expenseRepository: ExpenseRepository,
    private val settingsRepository: SettingsRepository,
    editingExpenseId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddExpenseUiState(expenseId = editingExpenseId))
    val uiState: StateFlow<AddExpenseUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AddExpenseEvent>()
    val events: SharedFlow<AddExpenseEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.getSettingsOnce()
            if (editingExpenseId != null) {
                val existing = expenseRepository.getExpenseById(editingExpenseId)
                if (existing != null) {
                    val formattedAmount = if (existing.amount % 1.0 == 0.0) {
                        existing.amount.toLong().toString()
                    } else {
                        String.format(java.util.Locale.US, "%.2f", existing.amount)
                    }
                    _uiState.update {
                        it.copy(
                            expenseId = existing.id,
                            amountInput = formattedAmount,
                            selectedCategory = existing.category,
                            dateMillis = existing.dateMillis,
                            note = existing.note,
                            currencyCode = settings.currencyCode,
                            isLoaded = true
                        )
                    }
                } else {
                    _uiState.update { it.copy(currencyCode = settings.currencyCode, isLoaded = true) }
                }
            } else {
                _uiState.update { it.copy(currencyCode = settings.currencyCode, isLoaded = true) }
            }
        }
    }

    fun onAmountChange(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' }
        val parts = cleaned.split('.')
        val normalized = when {
            parts.size <= 1 -> cleaned
            else -> "${parts[0]}.${parts[1].take(2)}"
        }
        _uiState.update { it.copy(amountInput = normalized, amountError = false) }
    }

    fun addQuickAmount(delta: Double) {
        val current = _uiState.value.amountInput.toDoubleOrNull() ?: 0.0
        val updated = current + delta
        val formatted = if (updated % 1.0 == 0.0) {
            updated.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", updated)
        }
        _uiState.update { it.copy(amountInput = formatted, amountError = false) }
    }

    fun onCategorySelect(category: ExpenseCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onDateSelected(localMillis: Long) {
        _uiState.update { it.copy(dateMillis = localMillis) }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value.take(120)) }
    }

    fun saveExpense() {
        val state = _uiState.value
        val parsedAmount = state.amountInput.toDoubleOrNull()
        if (parsedAmount == null || parsedAmount <= 0.0) {
            _uiState.update { it.copy(amountError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val expense = Expense(
                id = state.expenseId ?: 0L,
                amount = parsedAmount,
                category = state.selectedCategory,
                dateMillis = state.dateMillis,
                note = state.note.trim()
            )
            if (state.isEditMode) {
                expenseRepository.updateExpense(expense)
            } else {
                expenseRepository.addExpense(expense)
            }

            // Check if current month's spending crossed the monthly budget limit
            val settings = settingsRepository.getSettingsOnce()
            val (curYear, curMonth) = DateTimeUtils.currentYearMonth()
            val (monthStart, monthEnd) = DateTimeUtils.monthRange(curYear, curMonth)
            val monthTotal = expenseRepository.getTotalBetweenOnce(monthStart, monthEnd)
            val currentKey = DateTimeUtils.monthKey(curYear, curMonth)

            val budgetCrossed = settings.monthlyBudgetLimit > 0.0 && monthTotal > settings.monthlyBudgetLimit
            val monthTotalText = DateTimeUtils.formatCurrency(monthTotal, settings.currencyCode)
            val budgetLimitText = DateTimeUtils.formatCurrency(settings.monthlyBudgetLimit, settings.currencyCode)

            if (budgetCrossed && settings.lastBudgetAlertMonthKey != currentKey) {
                NotificationHelper.showBudgetExceededAlert(
                    context = appContext,
                    title = "Monthly Budget Exceeded",
                    message = "You've spent $monthTotalText out of your $budgetLimitText budget this month."
                )
                settingsRepository.markBudgetAlertShownForMonth(currentKey)
            }

            _uiState.update { it.copy(isSaving = false) }
            _events.emit(
                AddExpenseEvent.Saved(
                    isUpdate = state.isEditMode,
                    budgetExceeded = budgetCrossed,
                    monthTotalFormatted = monthTotalText,
                    budgetLimitFormatted = budgetLimitText
                )
            )
        }
    }

    fun deleteExpense() {
        val id = _uiState.value.expenseId ?: return
        viewModelScope.launch {
            expenseRepository.deleteExpenseById(id)
            _events.emit(AddExpenseEvent.Deleted)
        }
    }
}
