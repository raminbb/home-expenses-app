package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.model.CategoryEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurringExpenseEntity
import com.example.data.model.ThemeMode
import com.example.data.repository.BackupSnapshot
import com.example.data.repository.CategoryDeleteResult
import com.example.data.repository.ExpenseRepository
import com.example.data.repository.SettingKeys
import com.example.ui.components.CategoryBreakdownItem
import com.example.util.JalaliDate
import com.example.util.JalaliYearMonth
import com.example.util.PersianFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppUiEvent {
    data class ShowMessage(val text: String) : AppUiEvent
    data class ExpenseDeleted(val expense: ExpenseEntity, val message: String) : AppUiEvent
    data class BackupImportReady(val snapshot: BackupSnapshot) : AppUiEvent
}

data class DailyExpenseGroup(
    val date: JalaliDate,
    val totalToman: Long,
    val items: List<ExpenseEntity>
)

data class HomeUiState(
    val isReady: Boolean = false,
    val onboardingCompleted: Boolean = true,
    val themeMode: String = ThemeMode.SYSTEM,
    val selectedMonth: JalaliYearMonth = JalaliYearMonth.current(),
    val today: JalaliDate = JalaliDate.today(),
    val monthlyBudgetToman: Long = 0L,
    val categories: List<CategoryEntity> = emptyList(),
    val categoryMap: Map<Long, CategoryEntity> = emptyMap(),
    val monthExpenses: List<ExpenseEntity> = emptyList(),
    val dailyGroups: List<DailyExpenseGroup> = emptyList(),
    val monthTotalToman: Long = 0L,
    val previousMonthTotalToman: Long = 0L,
    val monthPercentChange: Int? = null,
    val dailyAverageToman: Long = 0L,
    val cardTotalToman: Long = 0L,
    val cashTotalToman: Long = 0L,
    val categoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val unpaidRecurringThisMonth: List<ExpenseEntity> = emptyList(),
    val allRecurringThisMonth: List<ExpenseEntity> = emptyList(),
    val recurringRules: List<RecurringExpenseEntity> = emptyList()
)

class MainViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(JalaliYearMonth.current())
    private val _isInitialized = MutableStateFlow(false)
    private val _events = MutableSharedFlow<AppUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<AppUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialSeed()
            repository.ensureRecurringGeneratedForMonth(_selectedMonth.value)
            _isInitialized.value = true
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        _isInitialized,
        _selectedMonth,
        repository.categories,
        repository.allExpenses,
        repository.recurringExpenses,
        repository.settingsMap
    ) { values ->
        val initialized = values[0] as Boolean
        val selectedMonth = values[1] as JalaliYearMonth
        @Suppress("UNCHECKED_CAST")
        val categories = values[2] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val allExpenses = values[3] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val recurringRules = values[4] as List<RecurringExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val settings = values[5] as Map<String, String>

        val today = JalaliDate.today()
        val budget = settings[SettingKeys.MONTHLY_BUDGET_TOMAN]?.toLongOrNull() ?: 0L
        val onboardingDone = settings[SettingKeys.ONBOARDING_COMPLETED] == "true"
        val themeMode = settings[SettingKeys.THEME_MODE] ?: ThemeMode.SYSTEM

        val catMap = categories.associateBy { it.id }

        val monthStart = selectedMonth.startDateKey
        val monthEnd = selectedMonth.endDateKey
        val monthExpenses = allExpenses.filter { it.dateKey in monthStart..monthEnd }

        val prevMonth = selectedMonth.previous()
        val prevTotal = allExpenses
            .filter { it.dateKey in prevMonth.startDateKey..prevMonth.endDateKey }
            .sumOf { it.amountToman }

        val monthTotal = monthExpenses.sumOf { it.amountToman }
        val cardTotal = monthExpenses
            .filter { it.paymentMethod != PaymentMethod.CASH }
            .sumOf { it.amountToman }
        val cashTotal = monthExpenses
            .filter { it.paymentMethod == PaymentMethod.CASH }
            .sumOf { it.amountToman }

        val elapsedDays = when {
            selectedMonth == today.yearMonth -> today.day.coerceAtLeast(1)
            selectedMonth < today.yearMonth -> selectedMonth.lengthOfMonth()
            else -> 1
        }
        val dailyAvg = if (monthTotal > 0L) monthTotal / elapsedDays.toLong() else 0L
        val percentChange = PersianFormat.computePercentChange(monthTotal, prevTotal)

        val breakdown = monthExpenses
            .groupBy { it.categoryId }
            .mapNotNull { (catId, list) ->
                val cat = catMap[catId] ?: return@mapNotNull null
                val total = list.sumOf { it.amountToman }
                CategoryBreakdownItem(
                    category = cat,
                    totalToman = total,
                    count = list.size,
                    sharePercent = PersianFormat.computeSharePercent(total, monthTotal)
                )
            }
            .sortedByDescending { it.totalToman }

        val groups = monthExpenses
            .groupBy { it.dateKey }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, list) ->
                DailyExpenseGroup(
                    date = JalaliDate.fromDateKey(dateKey),
                    totalToman = list.sumOf { it.amountToman },
                    items = list
                )
            }

        val allRecurringInMonth = monthExpenses
            .filter { it.recurringId != null }
            .sortedBy { it.jalaliDay }
        val unpaidRecurringInMonth = allRecurringInMonth.filter { !it.isPaid }

        HomeUiState(
            isReady = initialized,
            onboardingCompleted = onboardingDone,
            themeMode = themeMode,
            selectedMonth = selectedMonth,
            today = today,
            monthlyBudgetToman = budget,
            categories = categories,
            categoryMap = catMap,
            monthExpenses = monthExpenses,
            dailyGroups = groups,
            monthTotalToman = monthTotal,
            previousMonthTotalToman = prevTotal,
            monthPercentChange = percentChange,
            dailyAverageToman = dailyAvg,
            cardTotalToman = cardTotal,
            cashTotalToman = cashTotal,
            categoryBreakdown = breakdown,
            unpaidRecurringThisMonth = unpaidRecurringInMonth,
            allRecurringThisMonth = allRecurringInMonth,
            recurringRules = recurringRules
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun goToPreviousMonth() {
        val next = _selectedMonth.value.previous()
        _selectedMonth.value = next
        viewModelScope.launch {
            repository.ensureRecurringGeneratedForMonth(next)
        }
    }

    fun goToNextMonth() {
        val next = _selectedMonth.value.next()
        _selectedMonth.value = next
        viewModelScope.launch {
            repository.ensureRecurringGeneratedForMonth(next)
        }
    }

    fun goToCurrentMonth() {
        val current = JalaliYearMonth.current()
        _selectedMonth.value = current
        viewModelScope.launch {
            repository.ensureRecurringGeneratedForMonth(current)
        }
    }

    fun saveExpense(
        id: Long = 0L,
        amountToman: Long,
        categoryId: Long,
        date: JalaliDate,
        note: String,
        paymentMethod: String,
        recurringId: Long? = null,
        isPaid: Boolean = true
    ) {
        if (amountToman <= 0L) {
            _events.tryEmit(AppUiEvent.ShowMessage("لطفاً مبلغ را وارد کنید"))
            return
        }
        viewModelScope.launch {
            val entity = ExpenseEntity(
                id = id,
                amountToman = amountToman,
                categoryId = categoryId,
                jalaliYear = date.year,
                jalaliMonth = date.month,
                jalaliDay = date.day,
                dateKey = date.dateKey,
                note = note.trim(),
                paymentMethod = paymentMethod,
                recurringId = recurringId,
                isPaid = isPaid,
                createdAtMillis = System.currentTimeMillis()
            )
            repository.saveExpense(entity)
            // Switch to expense's month so user immediately sees it
            if (id == 0L && date.yearMonth != _selectedMonth.value) {
                _selectedMonth.value = date.yearMonth
            }
            _events.tryEmit(AppUiEvent.ShowMessage(if (id == 0L) "خرج با موفقیت ثبت شد" else "تغییرات ذخیره شد"))
        }
    }

    fun deleteExpenseWithUndo(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            val catName = uiState.value.categoryMap[expense.categoryId]?.name ?: "خرج"
            val label = expense.note.ifBlank { catName }
            _events.tryEmit(AppUiEvent.ExpenseDeleted(expense, "«$label» حذف شد"))
        }
    }

    fun undoDeleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.restoreExpense(expense)
        }
    }

    fun toggleExpensePaid(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.setExpensePaid(expense.id, !expense.isPaid)
        }
    }

    fun updateRecurringInstanceAmount(expense: ExpenseEntity, newAmount: Long) {
        if (newAmount <= 0L) return
        viewModelScope.launch {
            repository.saveExpense(expense.copy(amountToman = newAmount))
            _events.tryEmit(AppUiEvent.ShowMessage("مبلغ واقعی به‌روزرسانی شد"))
        }
    }

    fun saveCategory(id: Long = 0L, name: String, colorHex: Long, iconKey: String, isDefault: Boolean = false) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _events.tryEmit(AppUiEvent.ShowMessage("نام دسته‌بندی را وارد کنید"))
            return
        }
        viewModelScope.launch {
            repository.saveCategory(
                CategoryEntity(
                    id = id,
                    name = cleanName,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    isDefault = isDefault
                )
            )
            _events.tryEmit(AppUiEvent.ShowMessage(if (id == 0L) "دسته‌بندی جدید اضافه شد" else "دسته‌بندی ویرایش شد"))
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            when (val result = repository.deleteCategoryIfUnused(category)) {
                is CategoryDeleteResult.Deleted -> {
                    _events.tryEmit(AppUiEvent.ShowMessage("دسته‌بندی «${category.name}» حذف شد"))
                }
                is CategoryDeleteResult.InUse -> {
                    val count = PersianFormat.toPersianDigits((result.expenseCount + result.recurringCount).toString())
                    _events.tryEmit(
                        AppUiEvent.ShowMessage("این دسته در $count مورد استفاده شده و قابل حذف نیست")
                    )
                }
            }
        }
    }

    fun saveRecurringExpense(
        id: Long = 0L,
        title: String,
        amountToman: Long,
        categoryId: Long,
        dueDay: Int,
        paymentMethod: String,
        isActive: Boolean
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _events.tryEmit(AppUiEvent.ShowMessage("عنوان هزینه ثابت را وارد کنید"))
            return
        }
        if (amountToman <= 0L) {
            _events.tryEmit(AppUiEvent.ShowMessage("مبلغ هزینه ثابت را وارد کنید"))
            return
        }
        viewModelScope.launch {
            repository.saveRecurringExpense(
                item = RecurringExpenseEntity(
                    id = id,
                    title = cleanTitle,
                    amountToman = amountToman,
                    categoryId = categoryId,
                    dueDay = dueDay.coerceIn(1, 31),
                    paymentMethod = paymentMethod,
                    isActive = isActive
                ),
                currentMonth = _selectedMonth.value,
                alsoAddToCurrentMonth = true
            )
            _events.tryEmit(AppUiEvent.ShowMessage(if (id == 0L) "هزینه ثابت اضافه شد" else "هزینه ثابت ویرایش شد"))
        }
    }

    fun toggleRecurringActive(item: RecurringExpenseEntity) {
        viewModelScope.launch {
            repository.saveRecurringExpense(
                item = item.copy(isActive = !item.isActive),
                currentMonth = _selectedMonth.value,
                alsoAddToCurrentMonth = false
            )
        }
    }

    fun deleteRecurringExpense(item: RecurringExpenseEntity) {
        viewModelScope.launch {
            repository.deleteRecurringExpense(item)
            _events.tryEmit(AppUiEvent.ShowMessage("قانون هزینه ثابت «${item.title}» حذف شد"))
        }
    }

    fun updateMonthlyBudget(amountToman: Long) {
        viewModelScope.launch {
            repository.setMonthlyBudget(amountToman)
            _events.tryEmit(AppUiEvent.ShowMessage("بودجه ماهانه ذخیره شد"))
        }
    }

    fun completeOnboarding(budgetToman: Long?) {
        viewModelScope.launch {
            if (budgetToman != null && budgetToman > 0L) {
                repository.setMonthlyBudget(budgetToman)
            }
            repository.setOnboardingCompleted(true)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun exportJsonAndShare(context: Context) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.getAllDataSnapshot()
                val json = withContext(Dispatchers.Default) { BackupManager.serializeToJson(snapshot) }
                val fileName = BackupManager.defaultBackupFileName("json")
                BackupManager.shareFile(context, fileName, json, "application/json")
            }.onFailure {
                _events.tryEmit(AppUiEvent.ShowMessage("خطا در ساخت فایل پشتیبان JSON"))
            }
        }
    }

    fun exportCsvAndShare(context: Context) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.getAllDataSnapshot()
                val csv = withContext(Dispatchers.Default) { BackupManager.serializeToCsv(snapshot) }
                val fileName = BackupManager.defaultBackupFileName("csv")
                BackupManager.shareFile(context, fileName, csv, "text/csv")
            }.onFailure {
                _events.tryEmit(AppUiEvent.ShowMessage("خطا در ساخت فایل گزارش CSV"))
            }
        }
    }

    fun inspectImportUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("خواندن فایل ممکن نبود")
                    BackupManager.parseAndValidateJson(content).getOrThrow()
                }
            }
            result.onSuccess { snapshot ->
                _events.tryEmit(AppUiEvent.BackupImportReady(snapshot))
            }.onFailure { err ->
                _events.tryEmit(
                    AppUiEvent.ShowMessage("فایل پشتیبان معتبر نیست: ${err.message ?: "خطای ناشناخته"}")
                )
            }
        }
    }

    fun confirmImportBackup(snapshot: BackupSnapshot) {
        viewModelScope.launch {
            runCatching {
                repository.restoreFromSnapshot(snapshot)
            }.onSuccess {
                _events.tryEmit(
                    AppUiEvent.ShowMessage(
                        "بازیابی انجام شد: ${PersianFormat.toPersianDigits(snapshot.expenses.size.toString())} تراکنش وارد شد"
                    )
                )
            }.onFailure {
                _events.tryEmit(AppUiEvent.ShowMessage("خطا در بازیابی اطلاعات"))
            }
        }
    }

    class Factory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
