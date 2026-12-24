package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExpenseEntity
import com.example.data.repository.BackupSnapshot
import com.example.ui.screens.AmountEditDialog
import com.example.ui.screens.AppUiEvent
import com.example.ui.screens.CategoryManagerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpenseListScreen
import com.example.ui.screens.MainViewModel
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.QuickAddExpenseSheet
import com.example.ui.screens.RecurringScreen
import com.example.ui.screens.ReportsAndBackupScreen
import com.example.ui.theme.KhaneExpenseTheme
import com.example.util.JalaliDate
import com.example.util.PersianFormat

enum class MainDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "داشبورد", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    EXPENSES("expenses", "مخارج", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    RECURRING("recurring", "ثابت‌ها", Icons.Rounded.EventRepeat, Icons.Outlined.EventRepeat),
    REPORTS("reports", "گزارش", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
}

@Composable
fun KhaneExpenseApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(MainDestination.DASHBOARD) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var pendingImportSnapshot by remember { mutableStateOf<BackupSnapshot?>(null) }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectImportUri(context, uri)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AppUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is AppUiEvent.ExpenseDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "بازگردانی",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteExpense(event.expense)
                    }
                }
                is AppUiEvent.BackupImportReady -> {
                    pendingImportSnapshot = event.snapshot
                }
            }
        }
    }

    KhaneExpenseTheme(themeMode = state.themeMode) {
        if (!state.isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@KhaneExpenseTheme
        }

        if (!state.onboardingCompleted) {
            OnboardingScreen(onFinish = { budget -> viewModel.completeOnboarding(budget) })
            return@KhaneExpenseTheme
        }

        // Handle back press from secondary tabs back to dashboard
        if (!showCategoryManager && currentTab != MainDestination.DASHBOARD) {
            BackHandler { currentTab = MainDestination.DASHBOARD }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (!showCategoryManager && (currentTab == MainDestination.DASHBOARD || currentTab == MainDestination.EXPENSES)) {
                        FloatingActionButton(
                            onClick = {
                                editingExpense = null
                                showQuickAdd = true
                            },
                            shape = RoundedCornerShape(20.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .size(62.dp)
                                .testTag("fab_add_expense")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "افزودن سریع خرج",
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavigationRail && !showCategoryManager) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MainDestination.entries.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail && !showCategoryManager) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            MainDestination.entries.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (showCategoryManager) {
                            CategoryManagerScreen(
                                categories = state.categories,
                                onBack = { showCategoryManager = false },
                                onSaveCategory = viewModel::saveCategory,
                                onDeleteCategory = viewModel::deleteCategory
                            )
                        } else {
                            Crossfade(targetState = currentTab, label = "tab_crossfade") { dest ->
                                when (dest) {
                                    MainDestination.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        onPrevMonth = viewModel::goToPreviousMonth,
                                        onNextMonth = viewModel::goToNextMonth,
                                        onGoToday = viewModel::goToCurrentMonth,
                                        onEditBudget = { showBudgetDialog = true },
                                        onQuickAdd = {
                                            editingExpense = null
                                            showQuickAdd = true
                                        },
                                        onOpenExpenses = { currentTab = MainDestination.EXPENSES },
                                        onOpenRecurring = { currentTab = MainDestination.RECURRING },
                                        onTogglePaid = viewModel::toggleExpensePaid
                                    )
                                    MainDestination.EXPENSES -> ExpenseListScreen(
                                        state = state,
                                        onPrevMonth = viewModel::goToPreviousMonth,
                                        onNextMonth = viewModel::goToNextMonth,
                                        onEditExpense = { exp ->
                                            editingExpense = exp
                                            showQuickAdd = true
                                        },
                                        onDeleteExpense = viewModel::deleteExpenseWithUndo,
                                        onTogglePaid = viewModel::toggleExpensePaid
                                    )
                                    MainDestination.RECURRING -> RecurringScreen(
                                        state = state,
                                        onSaveRule = viewModel::saveRecurringExpense,
                                        onToggleRuleActive = viewModel::toggleRecurringActive,
                                        onDeleteRule = viewModel::deleteRecurringExpense,
                                        onTogglePaid = viewModel::toggleExpensePaid,
                                        onUpdateActualAmount = viewModel::updateRecurringInstanceAmount
                                    )
                                    MainDestination.REPORTS -> ReportsAndBackupScreen(
                                        state = state,
                                        onPrevMonth = viewModel::goToPreviousMonth,
                                        onNextMonth = viewModel::goToNextMonth,
                                        onOpenCategories = { showCategoryManager = true },
                                        onEditBudget = { showBudgetDialog = true },
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onExportJson = { viewModel.exportJsonAndShare(context) },
                                        onExportCsv = { viewModel.exportCsvAndShare(context) },
                                        onImportJson = {
                                            importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showQuickAdd) {
                val defaultDate = remember(state.selectedMonth, state.today) {
                    if (state.selectedMonth == state.today.yearMonth) state.today
                    else state.selectedMonth.atDay(1)
                }
                QuickAddExpenseSheet(
                    categories = state.categories,
                    initialExpense = editingExpense,
                    defaultDate = defaultDate,
                    onDismiss = {
                        showQuickAdd = false
                        editingExpense = null
                    },
                    onSave = { id, amount, catId, date, note, pm, recId, isPaid ->
                        viewModel.saveExpense(id, amount, catId, date, note, pm, recId, isPaid)
                        showQuickAdd = false
                        editingExpense = null
                    }
                )
            }

            if (showBudgetDialog) {
                AmountEditDialog(
                    title = "تنظیم بودجه ماهانه",
                    subtitle = "برای حذف سقف بودجه، مقدار را خالی بگذارید و ذخیره کنید.",
                    initialAmount = state.monthlyBudgetToman,
                    allowZero = true,
                    onDismiss = { showBudgetDialog = false },
                    onSave = { newBudget ->
                        viewModel.updateMonthlyBudget(newBudget)
                        showBudgetDialog = false
                    }
                )
            }

            pendingImportSnapshot?.let { snapshot ->
                AlertDialog(
                    onDismissRequest = { pendingImportSnapshot = null },
                    shape = RoundedCornerShape(24.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    title = {
                        Text("تأیید جایگزینی داده‌ها", fontWeight = FontWeight.Bold)
                    },
                    text = {
                        val expCount = PersianFormat.toPersianDigits(snapshot.expenses.size.toString())
                        val catCount = PersianFormat.toPersianDigits(snapshot.categories.size.toString())
                        val recCount = PersianFormat.toPersianDigits(snapshot.recurringExpenses.size.toString())
                        Text(
                            "با وارد کردن این فایل پشتیبان، همه داده‌های فعلی گوشی پاک شده و اطلاعات فایل جدید جایگزین می‌شوند.\n\n" +
                                "محتوای فایل:\n" +
                                "• $expCount تراکنش\n" +
                                "• $catCount دسته‌بندی\n" +
                                "• $recCount هزینه ثابت ماهانه\n\n" +
                                "آیا مطمئن هستید؟"
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.confirmImportBackup(snapshot)
                                pendingImportSnapshot = null
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("بله، جایگزین شود", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingImportSnapshot = null }) {
                            Text("انصراف")
                        }
                    }
                )
            }
        }
    }
}
