package com.example.data.repository

import com.example.data.local.ExpenseDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.Expense
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExpenseRepository(
    private val expenseDao: ExpenseDao
) {
    fun observeAllExpenses(): Flow<List<Expense>> =
        expenseDao.getAllExpenses().map { list -> list.map { it.toDomain() } }

    fun observeExpensesBetween(startMillis: Long, endMillis: Long): Flow<List<Expense>> =
        expenseDao.getExpensesBetween(startMillis, endMillis).map { list ->
            list.map { it.toDomain() }
        }

    fun observeTotalBetween(startMillis: Long, endMillis: Long): Flow<Double> =
        expenseDao.getTotalBetween(startMillis, endMillis).map { it ?: 0.0 }

    suspend fun getExpensesBetweenOnce(startMillis: Long, endMillis: Long): List<Expense> =
        expenseDao.getExpensesBetweenOnce(startMillis, endMillis).map { it.toDomain() }

    suspend fun getTotalBetweenOnce(startMillis: Long, endMillis: Long): Double =
        expenseDao.getTotalBetweenOnce(startMillis, endMillis) ?: 0.0

    suspend fun getCountBetweenOnce(startMillis: Long, endMillis: Long): Int =
        expenseDao.getCountBetweenOnce(startMillis, endMillis)

    suspend fun getExpenseById(id: Long): Expense? =
        expenseDao.getExpenseById(id)?.toDomain()

    suspend fun addExpense(expense: Expense): Long =
        expenseDao.insertExpense(expense.toEntity())

    suspend fun updateExpense(expense: Expense) =
        expenseDao.updateExpense(expense.toEntity())

    suspend fun deleteExpense(expense: Expense) =
        expenseDao.deleteExpense(expense.toEntity())

    suspend fun deleteExpenseById(id: Long) =
        expenseDao.deleteExpenseById(id)
}
