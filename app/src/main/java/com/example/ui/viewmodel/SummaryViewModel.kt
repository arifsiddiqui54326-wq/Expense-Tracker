package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.ExpenseRepository
import com.example.util.DateTimeUtils
import com.example.util.PdfExpenseExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class SummaryChartType {
    PIE,
    BAR
}

data class CategorySpendSummary(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val count: Int,
    val percentage: Float
)

data class SummaryUiState(
    val year: Int = DateTimeUtils.currentYearMonth().first,
    val monthZeroBased: Int = DateTimeUtils.currentYearMonth().second,
    val monthLabel: String = DateTimeUtils.formatMonthYear(
        DateTimeUtils.currentYearMonth().first,
        DateTimeUtils.currentYearMonth().second
    ),
    val canGoNextMonth: Boolean = false,
    val totalSpent: Double = 0.0,
    val monthlyBudgetLimit: Double = 1500.0,
    val budgetProgress: Float = 0f,
    val budgetHealth: BudgetHealth = BudgetHealth.SAFE,
    val dailyAverage: Double = 0.0,
    val transactionCount: Int = 0,
    val topCategory: ExpenseCategory? = null,
    val currencyCode: String = "USD",
    val chartType: SummaryChartType = SummaryChartType.PIE,
    val categoryBreakdown: List<CategorySpendSummary> = emptyList(),
    val monthExpenses: List<Expense> = emptyList()
)

class SummaryViewModel(
    private val expenseRepository: ExpenseRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedYearMonth = MutableStateFlow(DateTimeUtils.currentYearMonth())
    private val selectedChartType = MutableStateFlow(SummaryChartType.PIE)

    val uiState: StateFlow<SummaryUiState> = combine(
        expenseRepository.observeAllExpenses(),
        settingsRepository.settingsFlow,
        selectedYearMonth,
        selectedChartType
    ) { allExpenses, settings, (year, month), chartType ->
        val (startMillis, endMillis) = DateTimeUtils.monthRange(year, month)
        val monthExpenses = allExpenses.filter { it.dateMillis in startMillis..endMillis }
        val total = monthExpenses.sumOf { it.amount }

        val (curYear, curMonth) = DateTimeUtils.currentYearMonth()
        val isCurrentMonth = year == curYear && month == curMonth
        val elapsedDays = if (isCurrentMonth) {
            Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        } else {
            DateTimeUtils.daysInMonth(year, month).coerceAtLeast(1)
        }

        val breakdown = ExpenseCategory.entries.map { category ->
            val items = monthExpenses.filter { it.category == category }
            val sum = items.sumOf { it.amount }
            val pct = if (total > 0.0) (sum / total).toFloat() else 0f
            CategorySpendSummary(
                category = category,
                totalAmount = sum,
                count = items.size,
                percentage = pct
            )
        }.sortedByDescending { it.totalAmount }

        val limit = settings.monthlyBudgetLimit
        val ratio = if (limit > 0.0) (total / limit).toFloat() else 0f
        val health = when {
            limit > 0.0 && total > limit -> BudgetHealth.EXCEEDED
            limit > 0.0 && ratio >= 0.8f -> BudgetHealth.NEAR_LIMIT
            else -> BudgetHealth.SAFE
        }

        val canGoNext = (year < curYear) || (year == curYear && month < curMonth)

        SummaryUiState(
            year = year,
            monthZeroBased = month,
            monthLabel = DateTimeUtils.formatMonthYear(year, month),
            canGoNextMonth = canGoNext,
            totalSpent = total,
            monthlyBudgetLimit = limit,
            budgetProgress = ratio.coerceIn(0f, 1f),
            budgetHealth = health,
            dailyAverage = total / elapsedDays,
            transactionCount = monthExpenses.size,
            topCategory = breakdown.firstOrNull { it.totalAmount > 0.0 }?.category,
            currencyCode = settings.currencyCode,
            chartType = chartType,
            categoryBreakdown = breakdown,
            monthExpenses = monthExpenses
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SummaryUiState()
    )

    fun selectChartType(type: SummaryChartType) {
        selectedChartType.value = type
    }

    fun previousMonth() {
        val (y, m) = selectedYearMonth.value
        selectedYearMonth.value = if (m == 0) (y - 1) to 11 else y to (m - 1)
    }

    fun nextMonth() {
        val (y, m) = selectedYearMonth.value
        val (curY, curM) = DateTimeUtils.currentYearMonth()
        if (y < curY || (y == curY && m < curM)) {
            selectedYearMonth.value = if (m == 11) (y + 1) to 0 else y to (m + 1)
        }
    }

    fun suggestedPdfFileName(): String {
        val state = uiState.value
        val key = DateTimeUtils.monthKey(state.year, state.monthZeroBased)
        return "PocketLedger_$key.pdf"
    }

    suspend fun exportPdfToUri(context: Context, destinationUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val state = uiState.value
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    PdfExpenseExporter.exportToStream(
                        outputStream = out,
                        monthLabel = state.monthLabel,
                        expenses = state.monthExpenses,
                        monthlyBudget = state.monthlyBudgetLimit,
                        currencyCode = state.currencyCode
                    )
                } ?: return@withContext false
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun createShareablePdfUri(context: Context): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val state = uiState.value
                PdfExpenseExporter.exportToShareableUri(
                    context = context,
                    monthLabel = state.monthLabel,
                    fileName = suggestedPdfFileName(),
                    expenses = state.monthExpenses,
                    monthlyBudget = state.monthlyBudgetLimit,
                    currencyCode = state.currencyCode
                )
            } catch (_: Exception) {
                null
            }
        }
}
