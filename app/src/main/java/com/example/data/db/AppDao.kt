package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AppSettingEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.RecurringExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateKey DESC, createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT * FROM expenses WHERE dateKey BETWEEN :startKey AND :endKey " +
            "ORDER BY dateKey DESC, createdAtMillis DESC, id DESC"
    )
    fun observeByDateRange(startKey: Int, endKey: Int): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE dateKey BETWEEN :startKey AND :endKey")
    suspend fun getByDateRange(startKey: Int, endKey: Int): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY dateKey DESC, createdAtMillis DESC, id DESC")
    suspend fun getAll(): List<ExpenseEntity>

    @Query("SELECT COUNT(*) FROM expenses WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query(
        "SELECT COUNT(*) FROM expenses WHERE recurringId = :recurringId " +
            "AND jalaliYear = :year AND jalaliMonth = :month"
    )
    suspend fun countRecurringInMonth(recurringId: Long, year: Int, month: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("UPDATE expenses SET isPaid = :isPaid WHERE id = :id")
    suspend fun setPaid(id: Long, isPaid: Boolean)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface RecurringExpenseDao {
    @Query("SELECT * FROM recurring_expenses ORDER BY dueDay ASC, id ASC")
    fun observeAll(): Flow<List<RecurringExpenseEntity>>

    @Query("SELECT * FROM recurring_expenses WHERE isActive = 1 ORDER BY dueDay ASC, id ASC")
    suspend fun getActive(): List<RecurringExpenseEntity>

    @Query("SELECT * FROM recurring_expenses ORDER BY dueDay ASC, id ASC")
    suspend fun getAll(): List<RecurringExpenseEntity>

    @Query("SELECT COUNT(*) FROM recurring_expenses WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RecurringExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RecurringExpenseEntity>)

    @Update
    suspend fun update(item: RecurringExpenseEntity)

    @Delete
    suspend fun delete(item: RecurringExpenseEntity)

    @Query("DELETE FROM recurring_expenses")
    suspend fun deleteAll()
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings")
    fun observeAll(): Flow<List<AppSettingEntity>>

    @Query("SELECT * FROM app_settings")
    suspend fun getAll(): List<AppSettingEntity>

    @Query("SELECT value FROM app_settings WHERE `key` = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(setting: AppSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setAll(settings: List<AppSettingEntity>)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}
