package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val category: String,
    val dateMillis: Long,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

fun ExpenseEntity.toDomain(): Expense = Expense(
    id = id,
    amount = amount,
    category = ExpenseCategory.fromName(category),
    dateMillis = dateMillis,
    note = note,
    createdAt = createdAt
)

fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(
    id = id,
    amount = amount,
    category = category.name,
    dateMillis = dateMillis,
    note = note,
    createdAt = createdAt
)
