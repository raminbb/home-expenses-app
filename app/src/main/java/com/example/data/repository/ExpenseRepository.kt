package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.ExpenseDatabase
import com.example.data.model.AppSettingEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.ExpenseEntity
import com.example.data.model.RecurringExpenseEntity
import com.example.data.model.ThemeMode
import com.example.util.JalaliYearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object SettingKeys {
    const val MONTHLY_BUDGET_TOMAN = "monthly_budget_toman"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val THEME_MODE = "theme_mode"
    fun recurringAppliedKey(ym: JalaliYearMonth): String = "recurring_applied_${ym.key}"
}

data class BackupSnapshot(
    val version: Int = 1,
    val exportedAtMillis: Long,
    val categories: List<CategoryEntity>,
    val expenses: List<ExpenseEntity>,
    val recurringExpenses: List<RecurringExpenseEntity>,
    val settings: List<AppSettingEntity>
)

sealed interface CategoryDeleteResult {
    data object Deleted : CategoryDeleteResult
    data class InUse(val expenseCount: Int, val recurringCount: Int) : CategoryDeleteResult
}

class ExpenseRepository(private val database: ExpenseDatabase) {

    private val categoryDao = database.categoryDao()
    private val expenseDao = database.expenseDao()
    private val recurringDao = database.recurringExpenseDao()
    private val settingDao = database.appSettingDao()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.observeAll()
    val recurringExpenses: Flow<List<RecurringExpenseEntity>> = recurringDao.observeAll()
    val settingsMap: Flow<Map<String, String>> = settingDao.observeAll().map { list ->
        list.associate { it.key to it.value }
    }

    fun observeExpensesForMonth(ym: JalaliYearMonth): Flow<List<ExpenseEntity>> =
        expenseDao.observeByDateRange(ym.startDateKey, ym.endDateKey)

    suspend fun ensureInitialSeed() {
        database.withTransaction {
            if (categoryDao.count() == 0) {
                categoryDao.insertAll(DefaultCategories.list)
            }
            if (settingDao.getValue(SettingKeys.THEME_MODE) == null) {
                settingDao.set(AppSettingEntity(SettingKeys.THEME_MODE, ThemeMode.SYSTEM))
            }
        }
    }

    /**
     * Automatically adds active recurring monthly expenses once per Jalali month.
     * Uses a per-month flag so deleted auto-generated items are not duplicated on restart.
     */
    suspend fun ensureRecurringGeneratedForMonth(ym: JalaliYearMonth) {
        database.withTransaction {
            val flagKey = SettingKeys.recurringAppliedKey(ym)
            if (settingDao.getValue(flagKey) == "true") return@withTransaction

            val activeRules = recurringDao.getActive()
            if (activeRules.isEmpty()) {
                return@withTransaction
            }

            val monthLen = ym.lengthOfMonth()
            activeRules.forEach { rule ->
                val exists = expenseDao.countRecurringInMonth(rule.id, ym.year, ym.month) > 0
                if (!exists) {
                    val day = rule.dueDay.coerceIn(1, monthLen)
                    expenseDao.insert(
                        ExpenseEntity(
                            amountToman = rule.amountToman,
                            categoryId = rule.categoryId,
                            jalaliYear = ym.year,
                            jalaliMonth = ym.month,
                            jalaliDay = day,
                            dateKey = ym.year * 10000 + ym.month * 100 + day,
                            note = rule.title,
                            paymentMethod = rule.paymentMethod,
                            recurringId = rule.id,
                            isPaid = false,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
            settingDao.set(AppSettingEntity(flagKey, "true"))
        }
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return if (expense.id == 0L) {
            expenseDao.insert(expense)
        } else {
            expenseDao.update(expense)
            expense.id
        }
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
    }

    suspend fun restoreExpense(expense: ExpenseEntity) {
        expenseDao.insert(expense)
    }

    suspend fun setExpensePaid(expenseId: Long, isPaid: Boolean) {
        expenseDao.setPaid(expenseId, isPaid)
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) {
            val maxOrder = categoryDao.getAll().maxOfOrNull { it.sortOrder } ?: -1
            categoryDao.insert(category.copy(sortOrder = maxOrder + 1))
        } else {
            categoryDao.update(category)
            category.id
        }
    }

    suspend fun deleteCategoryIfUnused(category: CategoryEntity): CategoryDeleteResult {
        val expenseCount = expenseDao.countByCategory(category.id)
        val recurringCount = recurringDao.countByCategory(category.id)
        return if (expenseCount > 0 || recurringCount > 0) {
            CategoryDeleteResult.InUse(expenseCount, recurringCount)
        } else {
            categoryDao.delete(category)
            CategoryDeleteResult.Deleted
        }
    }

    suspend fun saveRecurringExpense(
        item: RecurringExpenseEntity,
        currentMonth: JalaliYearMonth,
        alsoAddToCurrentMonth: Boolean
    ): Long {
        val isNew = item.id == 0L
        val savedId = if (isNew) {
            recurringDao.insert(item)
        } else {
            recurringDao.update(item)
            item.id
        }

        if (isNew && item.isActive && alsoAddToCurrentMonth) {
            val day = item.dueDay.coerceIn(1, currentMonth.lengthOfMonth())
            val exists = expenseDao.countRecurringInMonth(savedId, currentMonth.year, currentMonth.month) > 0
            if (!exists) {
                expenseDao.insert(
                    ExpenseEntity(
                        amountToman = item.amountToman,
                        categoryId = item.categoryId,
                        jalaliYear = currentMonth.year,
                        jalaliMonth = currentMonth.month,
                        jalaliDay = day,
                        dateKey = currentMonth.year * 10000 + currentMonth.month * 100 + day,
                        note = item.title,
                        paymentMethod = item.paymentMethod,
                        recurringId = savedId,
                        isPaid = false,
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
        return savedId
    }

    suspend fun deleteRecurringExpense(item: RecurringExpenseEntity) {
        recurringDao.delete(item)
    }

    suspend fun setMonthlyBudget(amountToman: Long) {
        settingDao.set(AppSettingEntity(SettingKeys.MONTHLY_BUDGET_TOMAN, amountToman.coerceAtLeast(0L).toString()))
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        settingDao.set(AppSettingEntity(SettingKeys.ONBOARDING_COMPLETED, completed.toString()))
    }

    suspend fun setThemeMode(mode: String) {
        settingDao.set(AppSettingEntity(SettingKeys.THEME_MODE, mode))
    }

    suspend fun getAllDataSnapshot(): BackupSnapshot {
        return BackupSnapshot(
            version = 1,
            exportedAtMillis = System.currentTimeMillis(),
            categories = categoryDao.getAll(),
            expenses = expenseDao.getAll(),
            recurringExpenses = recurringDao.getAll(),
            settings = settingDao.getAll()
        )
    }

    /**
     * Atomically replaces all local data with a validated backup snapshot.
     */
    suspend fun restoreFromSnapshot(snapshot: BackupSnapshot) {
        database.withTransaction {
            expenseDao.deleteAll()
            recurringDao.deleteAll()
            categoryDao.deleteAll()
            settingDao.deleteAll()

            categoryDao.insertAll(snapshot.categories)
            if (snapshot.recurringExpenses.isNotEmpty()) {
                recurringDao.insertAll(snapshot.recurringExpenses)
            }
            if (snapshot.expenses.isNotEmpty()) {
                expenseDao.insertAll(snapshot.expenses)
            }
            val mergedSettings = snapshot.settings.toMutableList()
            if (mergedSettings.none { it.key == SettingKeys.ONBOARDING_COMPLETED }) {
                mergedSettings.add(AppSettingEntity(SettingKeys.ONBOARDING_COMPLETED, "true"))
            }
            if (mergedSettings.none { it.key == SettingKeys.THEME_MODE }) {
                mergedSettings.add(AppSettingEntity(SettingKeys.THEME_MODE, ThemeMode.SYSTEM))
            }
            settingDao.setAll(mergedSettings)
        }
    }
}
