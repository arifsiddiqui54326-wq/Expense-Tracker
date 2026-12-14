package com.example.ui.navigation

object NavRoutes {
    const val HOME = "home"
    const val SUMMARY = "summary"
    const val SETTINGS = "settings"
    const val ADD_EXPENSE = "add_expense"
    const val EDIT_EXPENSE = "add_expense/{expenseId}"

    fun editExpenseRoute(expenseId: Long): String = "add_expense/$expenseId"
}
