package com.example.data.model

data class Expense(
    val id: Long = 0L,
    val amount: Double,
    val category: ExpenseCategory,
    val dateMillis: Long,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)
