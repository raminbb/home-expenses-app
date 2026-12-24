package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurringExpenseEntity
import com.example.ui.components.CategoryVisuals
import com.example.util.PersianFormat

@Composable
fun RecurringScreen(
    state: HomeUiState,
    onSaveRule: (
        id: Long,
        title: String,
        amountToman: Long,
        categoryId: Long,
        dueDay: Int,
        paymentMethod: String,
        isActive: Boolean
    ) -> Unit,
    onToggleRuleActive: (RecurringExpenseEntity) -> Unit,
    onDeleteRule: (RecurringExpenseEntity) -> Unit,
    onTogglePaid: (ExpenseEntity) -> Unit,
    onUpdateActualAmount: (ExpenseEntity, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<RecurringExpenseEntity?>(null) }
    var editingActualExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val monthlyFixedTotal = remember(state.recurringRules) {
        state.recurringRules.filter { it.isActive }.sumOf { it.amountToman }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "هزینه‌های ثابت ماهانه",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "در ابتدای هر ماه شمسی به‌صورت خودکار ثبت می‌شوند",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_recurring_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("جدید")
                    }
                }
            }

            // Summary card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "جمع هزینه‌های ثابت فعال",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${PersianFormat.toPersianDigits(state.recurringRules.count { it.isActive }.toString())} مورد فعال",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                        Text(
                            text = PersianFormat.formatToman(monthlyFixedTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Current month checklist (auto-generated instances)
            if (state.allRecurringThisMonth.isNotEmpty()) {
                item {
                    Text(
                        text = "وضعیت پرداخت در ${state.selectedMonth.formatTitle()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(state.allRecurringThisMonth, key = { "inst_${it.id}" }) { exp ->
                    val cat = state.categoryMap[exp.categoryId]
                    val catColor = cat?.let { CategoryVisuals.colorFor(it.colorHex) } ?: MaterialTheme.colorScheme.primary
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (exp.isPaid) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onTogglePaid(exp) }) {
                                Icon(
                                    imageVector = if (exp.isPaid) Icons.Rounded.CheckCircle
                                    else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (exp.isPaid) "لغو تیک پرداخت" else "تیک پرداخت شد",
                                    tint = if (exp.isPaid) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exp.note.ifBlank { cat?.name ?: "هزینه ثابت" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "سررسید روز ${PersianFormat.toPersianDigits(exp.jalaliDay.toString())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (exp.isPaid) "• پرداخت شد" else "• در انتظار پرداخت",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (exp.isPaid) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editingActualExpense = exp }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = PersianFormat.formatToman(exp.amountToman),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = catColor
                                )
                                Text(
                                    text = "اصلاح مبلغ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Defined recurring rules
            item {
                Text(
                    text = "قوانین تکرارشونده",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (state.recurringRules.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventRepeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "هنوز هزینه ثابتی تعریف نکرده‌اید",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مثلاً اینترنت ماهانه، کرایه خانه یا شارژ ساختمان را تعریف کنید تا اول هر ماه خودکار اضافه شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.recurringRules, key = { "rule_${it.id}" }) { rule ->
                    val cat = state.categoryMap[rule.categoryId]
                    val catColor = cat?.let { CategoryVisuals.colorFor(it.colorHex) } ?: MaterialTheme.colorScheme.primary
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(catColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryVisuals.iconFor(cat?.iconKey ?: "bill"),
                                        contentDescription = cat?.name ?: "دسته",
                                        tint = catColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "روز ${PersianFormat.toPersianDigits(rule.dueDay.toString())} هر ماه • ${cat?.name ?: ""} • ${PaymentMethod.labelPersian(rule.paymentMethod)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = rule.isActive,
                                    onCheckedChange = { onToggleRuleActive(rule) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = PersianFormat.formatToman(rule.amountToman),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row {
                                    IconButton(onClick = { editingRule = rule }) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "ویرایش قانون",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteRule(rule) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "حذف قانون",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        RecurringEditorDialog(
            initial = null,
            categories = state.categories,
            onDismiss = { showCreateDialog = false },
            onSave = { title, amount, catId, dueDay, pm, active ->
                onSaveRule(0L, title, amount, catId, dueDay, pm, active)
                showCreateDialog = false
            }
        )
    }

    editingRule?.let { rule ->
        RecurringEditorDialog(
            initial = rule,
            categories = state.categories,
            onDismiss = { editingRule = null },
            onSave = { title, amount, catId, dueDay, pm, active ->
                onSaveRule(rule.id, title, amount, catId, dueDay, pm, active)
                editingRule = null
            }
        )
    }

    editingActualExpense?.let { expense ->
        AmountEditDialog(
            title = "اصلاح مبلغ واقعی",
            subtitle = expense.note.ifBlank { state.categoryMap[expense.categoryId]?.name.orEmpty() },
            initialAmount = expense.amountToman,
            onDismiss = { editingActualExpense = null },
            onSave = { newAmount ->
                onUpdateActualAmount(expense, newAmount)
                editingActualExpense = null
            }
        )
    }
}

@Composable
private fun RecurringEditorDialog(
    initial: RecurringExpenseEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Long, catId: Long, dueDay: Int, paymentMethod: String, isActive: Boolean) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var amountText by remember(initial) {
        mutableStateOf(if (initial != null && initial.amountToman > 0L) initial.amountToman.toString() else "")
    }
    var dueDayText by remember(initial) { mutableStateOf((initial?.dueDay ?: 1).toString()) }
    var selectedCatId by remember(initial, categories) {
        mutableStateOf(initial?.categoryId ?: categories.firstOrNull { it.iconKey == "rent" || it.iconKey == "bill" }?.id ?: categories.firstOrNull()?.id ?: 0L)
    }
    var paymentMethod by remember(initial) { mutableStateOf(initial?.paymentMethod ?: PaymentMethod.CARD) }

    val amount = PersianFormat.parseAmount(amountText)
    val dueDay = PersianFormat.toEnglishDigits(dueDayText).toIntOrNull()?.coerceIn(1, 31) ?: 1

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (initial == null) "افزودن هزینه ثابت ماهانه" else "ویرایش هزینه ثابت",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 50) title = it },
                    label = { Text("عنوان (مثلاً اینترنت یا کرایه)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = if (amount > 0L) PersianFormat.formatNumber(amount) else "",
                    onValueChange = { amountText = PersianFormat.toEnglishDigits(it).filter { c -> c.isDigit() }.take(12) },
                    label = { Text("مبلغ (تومان)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { dueDayText = PersianFormat.toEnglishDigits(it).filter { c -> c.isDigit() }.take(2) },
                    label = { Text("روز سررسید در ماه شمسی (۱ تا ۳۱)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("دسته‌بندی", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.CARD,
                        onClick = { paymentMethod = PaymentMethod.CARD },
                        label = { Text("کارت") }
                    )
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.CASH,
                        onClick = { paymentMethod = PaymentMethod.CASH },
                        label = { Text("نقدی") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), amount, selectedCatId, dueDay, paymentMethod, initial?.isActive ?: true) },
                enabled = title.trim().isNotEmpty() && amount > 0L && selectedCatId > 0L
            ) {
                Text("ثبت", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun AmountEditDialog(
    title: String,
    subtitle: String,
    initialAmount: Long,
    allowZero: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var raw by remember(initialAmount) {
        mutableStateOf(if (initialAmount > 0L) initialAmount.toString() else "")
    }
    val parsed = PersianFormat.parseAmount(raw)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = if (parsed > 0L) PersianFormat.formatNumber(parsed) else "",
                    onValueChange = { raw = PersianFormat.toEnglishDigits(it).filter { c -> c.isDigit() }.take(12) },
                    label = { Text("مبلغ به تومان") },
                    suffix = { Text("تومان") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(parsed) },
                enabled = if (allowZero) true else parsed > 0L
            ) {
                Text("ذخیره", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
