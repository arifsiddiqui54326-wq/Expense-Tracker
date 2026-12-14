package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.UserSettings
import com.example.data.repository.ExpenseRepository
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DateFilterOption {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    ALL,
    CUSTOM_DATE
}

enum class BudgetHealth {
    SAFE,
    NEAR_LIMIT,
    EXCEEDED
}

data class HomeUiState(
    val todayTotal: Double = 0.0,
    val todayCount: Int = 0,
    val currentMonthTotal: Double = 0.0,
    val monthlyBudgetLimit: Double = 1500.0,
    val budgetProgress: Float = 0f,
    val budgetHealth: BudgetHealth = BudgetHealth.SAFE,
    val currencyCode: String = "USD",
    val searchQuery: String = "",
    val selectedCategory: ExpenseCategory? = null,
    val dateFilter: DateFilterOption = DateFilterOption.TODAY,
    val customDateMillis: Long? = null,
    val displayedExpenses: List<Expense> = emptyList(),
    val filteredTotal: Double = 0.0,
    val hasActiveFilterOrSearch: Boolean = false
)

class HomeViewModel(
    private val expenseRepository: ExpenseRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    private val dateFilter = MutableStateFlow(DateFilterOption.TODAY)
    private val customDateMillis = MutableStateFlow<Long?>(null)

    private data class FilterState(
        val query: String,
        val category: ExpenseCategory?,
        val dateFilter: DateFilterOption,
        val customDateMillis: Long?
    )

    private val filterFlow = combine(
        searchQuery,
        selectedCategory,
        dateFilter,
        customDateMillis
    ) { query, category, dateOpt, customDate ->
        FilterState(query, category, dateOpt, customDate)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        expenseRepository.observeAllExpenses(),
        settingsRepository.settingsFlow,
        filterFlow
    ) { allExpenses: List<Expense>, settings: UserSettings, filters: FilterState ->
        val now = System.currentTimeMillis()
        val todayStart = DateTimeUtils.startOfDay(now)
        val todayEnd = DateTimeUtils.endOfDay(now)
        val weekStart = DateTimeUtils.startOfWeek(now)
        val (curYear, curMonth) = DateTimeUtils.currentYearMonth()
        val (monthStart, monthEnd) = DateTimeUtils.monthRange(curYear, curMonth)

        val todayExpenses = allExpenses.filter { it.dateMillis in todayStart..todayEnd }
        val todayTotal = todayExpenses.sumOf { it.amount }
        val monthTotal = allExpenses
            .filter { it.dateMillis in monthStart..monthEnd }
            .sumOf { it.amount }

        val limit = settings.monthlyBudgetLimit
        val ratio = if (limit > 0.0) (monthTotal / limit).toFloat() else 0f
        val health = when {
            limit > 0.0 && monthTotal > limit -> BudgetHealth.EXCEEDED
            limit > 0.0 && ratio >= 0.8f -> BudgetHealth.NEAR_LIMIT
            else -> BudgetHealth.SAFE
        }

        val queryTrimmed = filters.query.trim()
        val filtered = allExpenses.filter { expense ->
            val matchesDate = when (filters.dateFilter) {
                DateFilterOption.TODAY -> expense.dateMillis in todayStart..todayEnd
                DateFilterOption.THIS_WEEK -> expense.dateMillis in weekStart..todayEnd
                DateFilterOption.THIS_MONTH -> expense.dateMillis in monthStart..monthEnd
                DateFilterOption.ALL -> true
                DateFilterOption.CUSTOM_DATE -> {
                    val custom = filters.customDateMillis
                    if (custom == null) true
                    else expense.dateMillis in DateTimeUtils.startOfDay(custom)..DateTimeUtils.endOfDay(custom)
                }
            }
            val matchesCategory = filters.category == null || expense.category == filters.category
            val matchesQuery = queryTrimmed.isEmpty() ||
                expense.note.contains(queryTrimmed, ignoreCase = true) ||
                expense.category.label.contains(queryTrimmed, ignoreCase = true)

            matchesDate && matchesCategory && matchesQuery
        }

        val hasExtraFilters = queryTrimmed.isNotEmpty() ||
            filters.category != null ||
            filters.dateFilter != DateFilterOption.TODAY

        HomeUiState(
            todayTotal = todayTotal,
            todayCount = todayExpenses.size,
            currentMonthTotal = monthTotal,
            monthlyBudgetLimit = limit,
            budgetProgress = ratio.coerceIn(0f, 1f),
            budgetHealth = health,
            currencyCode = settings.currencyCode,
            searchQuery = filters.query,
            selectedCategory = filters.category,
            dateFilter = filters.dateFilter,
            customDateMillis = filters.customDateMillis,
            displayedExpenses = filtered,
            filteredTotal = filtered.sumOf { it.amount },
            hasActiveFilterOrSearch = hasExtraFilters
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
        // When user types a search query while on Today filter, auto-broaden to All so older items are searchable right away
        if (query.isNotBlank() && dateFilter.value == DateFilterOption.TODAY) {
            dateFilter.value = DateFilterOption.ALL
        }
    }

    fun onCategoryFilterSelect(category: ExpenseCategory?) {
        selectedCategory.value = if (selectedCategory.value == category) null else category
    }

    fun onDateFilterSelect(option: DateFilterOption) {
        dateFilter.value = option
        if (option != DateFilterOption.CUSTOM_DATE) {
            customDateMillis.value = null
        }
    }

    fun onCustomDateSelected(localMillis: Long) {
        customDateMillis.value = localMillis
        dateFilter.value = DateFilterOption.CUSTOM_DATE
    }

    fun resetFilters() {
        searchQuery.value = ""
        selectedCategory.value = null
        dateFilter.value = DateFilterOption.TODAY
        customDateMillis.value = null
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expense)
        }
    }
}
