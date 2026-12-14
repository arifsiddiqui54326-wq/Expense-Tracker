package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, createdAt DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT * FROM expenses WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis " +
            "ORDER BY dateMillis DESC, createdAt DESC"
    )
    fun getExpensesBetween(startMillis: Long, endMillis: Long): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT * FROM expenses WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis " +
            "ORDER BY dateMillis DESC, createdAt DESC"
    )
    suspend fun getExpensesBetweenOnce(startMillis: Long, endMillis: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Query(
        "SELECT SUM(amount) FROM expenses WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis"
    )
    fun getTotalBetween(startMillis: Long, endMillis: Long): Flow<Double?>

    @Query(
        "SELECT SUM(amount) FROM expenses WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis"
    )
    suspend fun getTotalBetweenOnce(startMillis: Long, endMillis: Long): Double?

    @Query(
        "SELECT COUNT(*) FROM expenses WHERE dateMillis >= :startMillis AND dateMillis <= :endMillis"
    )
    suspend fun getCountBetweenOnce(startMillis: Long, endMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)
}
