package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.ui.theme.HeroGradientEndDark
import com.example.ui.theme.HeroGradientEndLight
import com.example.ui.theme.HeroGradientStartDark
import com.example.ui.theme.HeroGradientStartLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberLight
import com.example.ui.viewmodel.BudgetHealth
import com.example.ui.viewmodel.DateFilterOption
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.HomeViewModel
import com.example.util.DateTimeUtils
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddExpenseClick: () -> Unit,
    onEditExpenseClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var expensePendingDelete by remember { mutableStateOf<Expense?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddExpenseClick,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.nav_add_expense),
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_expense_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") {
                    HomeTopHeader()
                }

                item(key = "hero_card") {
                    TodayHeroCard(state = state)
                }

                item(key = "budget_alert") {
                    AnimatedVisibility(
                        visible = state.budgetHealth != BudgetHealth.SAFE && state.monthlyBudgetLimit > 0.0,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        BudgetAlertBanner(state = state)
                    }
                }

                item(key = "search_bar") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.home_search_placeholder),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.home_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input")
                    )
                }

                item(key = "date_filters") {
                    DateFilterRow(
                        selectedFilter = state.dateFilter,
                        customDateMillis = state.customDateMillis,
                        onSelect = { option ->
                            if (option == DateFilterOption.CUSTOM_DATE) {
                                showDatePicker = true
                            } else {
                                viewModel.onDateFilterSelect(option)
                            }
                        }
                    )
                }

                item(key = "category_filters") {
                    CategoryFilterRow(
                        selectedCategory = state.selectedCategory,
                        onSelect = viewModel::onCategoryFilterSelect
                    )
                }

                item(key = "section_header") {
                    SectionSummaryRow(state = state)
                }

                if (state.displayedExpenses.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyExpensesCard(
                            hasFilters = state.hasActiveFilterOrSearch,
                            onResetFilters = viewModel::resetFilters,
                            onAddExpense = onAddExpenseClick
                        )
                    }
                } else {
                    items(
                        items = state.displayedExpenses,
                        key = { it.id }
                    ) { expense ->
                        ExpenseListItemCard(
                            expense = expense,
                            currencyCode = state.currencyCode,
                            onClick = { onEditExpenseClick(expense.id) },
                            onDeleteClick = { expensePendingDelete = expense }
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtc = DateTimeUtils.localMillisToUtcDatePickerMillis(
            state.customDateMillis ?: System.currentTimeMillis()
        )
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            viewModel.onCustomDateSelected(
                                DateTimeUtils.utcDatePickerMillisToLocalNoon(utcMillis)
                            )
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_filter_date_button")
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    expensePendingDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { expensePendingDelete = null },
            title = { Text(stringResource(R.string.home_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.home_delete_message,
                        DateTimeUtils.formatCurrency(expense.amount, state.currencyCode),
                        expense.note.ifBlank { expense.category.label }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExpense(expense)
                        expensePendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { expensePendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun HomeTopHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = DateTimeUtils.formatHeaderDate(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun TodayHeroCard(state: HomeUiState) {
    val isDark = LocalIsDarkTheme.current
    val gradientColors = if (isDark) {
        listOf(HeroGradientStartDark, HeroGradientEndDark)
    } else {
        listOf(HeroGradientStartLight, HeroGradientEndLight)
    }

    val diff = state.monthlyBudgetLimit - state.currentMonthTotal
    val progressColor = when (state.budgetHealth) {
        BudgetHealth.EXCEEDED -> Color(0xFFFFB4AB)
        BudgetHealth.NEAR_LIMIT -> Color(0xFFFCD34D)
        BudgetHealth.SAFE -> Color(0xFF86EFAC)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_today_spending),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    val countLabel = if (state.todayCount == 1) "1 entry" else "${state.todayCount} entries"
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = DateTimeUtils.formatCurrency(state.todayTotal, state.currencyCode),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("today_total_amount")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_monthly_budget),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = "${DateTimeUtils.formatCurrency(state.currentMonthTotal, state.currencyCode)} / " +
                        DateTimeUtils.formatCurrency(state.monthlyBudgetLimit, state.currencyCode),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { state.budgetProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = progressColor,
                trackColor = Color.White.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (diff >= 0.0) {
                    stringResource(
                        R.string.home_budget_left,
                        DateTimeUtils.formatCurrency(diff, state.currencyCode)
                    )
                } else {
                    stringResource(
                        R.string.home_budget_over,
                        DateTimeUtils.formatCurrency(abs(diff), state.currencyCode)
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (diff >= 0.0) Color.White.copy(alpha = 0.9f) else Color(0xFFFFDAD6),
                fontWeight = if (diff < 0.0) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun BudgetAlertBanner(state: HomeUiState) {
    val isDark = LocalIsDarkTheme.current
    val isExceeded = state.budgetHealth == BudgetHealth.EXCEEDED
    val containerColor = if (isExceeded) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = if (isExceeded) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    val iconTint = if (isExceeded) {
        MaterialTheme.colorScheme.error
    } else {
        if (isDark) WarningAmberDark else WarningAmberLight
    }

    val usedPct = if (state.monthlyBudgetLimit > 0.0) {
        ((state.currentMonthTotal / state.monthlyBudgetLimit) * 100).toInt()
    } else 0

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("budget_alert_banner")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isExceeded) {
                        stringResource(R.string.home_budget_crossed_title)
                    } else {
                        stringResource(R.string.home_budget_near_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isExceeded) {
                        stringResource(
                            R.string.home_budget_crossed_desc,
                            DateTimeUtils.formatCurrency(state.currentMonthTotal, state.currencyCode),
                            DateTimeUtils.formatCurrency(state.monthlyBudgetLimit, state.currencyCode)
                        )
                    } else {
                        stringResource(R.string.home_budget_near_desc, usedPct)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun DateFilterRow(
    selectedFilter: DateFilterOption,
    customDateMillis: Long?,
    onSelect: (DateFilterOption) -> Unit
) {
    val options = listOf(
        DateFilterOption.TODAY to stringResource(R.string.home_filter_today),
        DateFilterOption.THIS_WEEK to stringResource(R.string.home_filter_week),
        DateFilterOption.THIS_MONTH to stringResource(R.string.home_filter_month),
        DateFilterOption.ALL to stringResource(R.string.home_filter_all),
        DateFilterOption.CUSTOM_DATE to if (selectedFilter == DateFilterOption.CUSTOM_DATE && customDateMillis != null) {
            DateTimeUtils.formatCompactDate(customDateMillis)
        } else {
            stringResource(R.string.home_filter_custom_date)
        }
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(options) { (option, label) ->
            val selected = selectedFilter == option
            FilterChip(
                selected = selected,
                onClick = { onSelect(option) },
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = if (option == DateFilterOption.CUSTOM_DATE) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("date_filter_${option.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: ExpenseCategory?,
    onSelect: (ExpenseCategory?) -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "cat_all") {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.category_all), style = MaterialTheme.typography.labelMedium) },
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("category_filter_all")
            )
        }
        items(ExpenseCategory.entries, key = { it.name }) { category ->
            val selected = selectedCategory == category
            FilterChip(
                selected = selected,
                onClick = { onSelect(category) },
                label = { Text(category.label, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = if (selected) category.accentColor(isDark) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = category.containerColor(isDark),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("category_filter_${category.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun SectionSummaryRow(state: HomeUiState) {
    val title = when (state.dateFilter) {
        DateFilterOption.TODAY -> "Today's Expenses"
        DateFilterOption.THIS_WEEK -> "This Week's Expenses"
        DateFilterOption.THIS_MONTH -> "This Month's Expenses"
        DateFilterOption.ALL -> "All Expenses"
        DateFilterOption.CUSTOM_DATE -> state.customDateMillis?.let {
            "Expenses on ${DateTimeUtils.formatShortDate(it)}"
        } ?: "Filtered Expenses"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = DateTimeUtils.formatCurrency(state.filteredTotal, state.currencyCode),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ExpenseListItemCard(
    expense: Expense,
    currencyCode: String,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("expense_item_${expense.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(expense.category.containerColor(isDark)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = expense.category.icon,
                    contentDescription = expense.category.label,
                    tint = expense.category.accentColor(isDark),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.note.ifBlank { expense.category.label },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${expense.category.label} • ${DateTimeUtils.formatCompactDate(expense.dateMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = DateTimeUtils.formatCurrency(expense.amount, currencyCode),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_expense_${expense.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_expense),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyExpensesCard(
    hasFilters: Boolean,
    onResetFilters: () -> Unit,
    onAddExpense: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_expenses_1797235742704),
                contentDescription = stringResource(R.string.cd_empty_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(
                    if (hasFilters) R.string.home_empty_filtered_title else R.string.home_empty_today_title
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (hasFilters) R.string.home_empty_filtered_subtitle else R.string.home_empty_today_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (hasFilters) {
                OutlinedButton(
                    onClick = onResetFilters,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reset_filters_button")
                ) {
                    Text(stringResource(R.string.home_reset_filters))
                }
            } else {
                OutlinedButton(
                    onClick = onAddExpense,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("empty_add_expense_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.nav_add_expense))
                }
            }
        }
    }
}
