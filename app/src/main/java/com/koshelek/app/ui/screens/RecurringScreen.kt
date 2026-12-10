package com.koshelek.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.Formats
import com.koshelek.app.data.Recurrence
import com.koshelek.app.data.RecurringRule
import com.koshelek.app.data.TxType
import com.koshelek.app.data.category
import com.koshelek.app.data.currencyOf
import com.koshelek.app.data.newId
import com.koshelek.app.ui.AppIcons
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.ConfirmDialog
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.FieldLabel
import com.koshelek.app.ui.components.IconBadge
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun RecurringScreen(
    data: AppData,
    onAddRule: () -> Unit,
    onEditRule: (String) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val rules = data.recurring.sortedWith(
        compareByDescending<RecurringRule> { it.active }.thenBy { it.nextDateEpochDay }
    )

    Scaffold(
        topBar = { BackTopBar("Регулярные платежи", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRule,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Платёж") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Регулярные операции добавляются автоматически при запуске приложения — начиная с выбранной даты.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    EmptyState(
                        icon = "subscriptions",
                        title = "Нет регулярных платежей",
                        text = "Добавьте аренду, подписки или зарплату — операции будут создаваться сами.",
                        actionLabel = "Добавить платёж",
                        onAction = onAddRule,
                    )
                }
            }

            items(rules, key = { it.id }) { rule ->
                val category = data.category(rule.categoryId)
                val title = category?.name
                    ?: rule.note.takeIf { it.isNotBlank() }
                    ?: if (rule.type == TxType.INCOME) "Доход" else "Платёж"
                val nextDate = LocalDate.ofEpochDay(rule.nextDateEpochDay)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditRule(rule.id) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(
                            category?.icon ?: "other",
                            category?.color ?: 0xFF90A4AEL,
                            size = 42.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                Formats.recurrenceLabel(rule.recurrence).lowercase() + " \u00B7 " +
                                    Formats.dateLabel(nextDate, withYear = true),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                Formats.signedMoney(
                                    rule.amountCents,
                                    rule.type,
                                    data.currencyOf(rule.accountId),
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (rule.type == TxType.INCOME) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = rule.active,
                            onCheckedChange = { onToggleRule(rule.id, it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecurringEditScreen(
    data: AppData,
    ruleId: String?,
    onSave: (RecurringRule) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val existing = data.recurring.firstOrNull { it.id == ruleId }
    val startType = existing?.type ?: TxType.EXPENSE
    val todayMillis = Formats.dateToMillis(LocalDate.now())

    var typeName by rememberSaveable { mutableStateOf(startType.name) }
    val type = runCatching { TxType.valueOf(typeName) }.getOrDefault(TxType.EXPENSE)
    var amountText by rememberSaveable {
        mutableStateOf(existing?.let { Formats.amountForInput(it.amountCents) } ?: "")
    }
    var categoryId by rememberSaveable {
        mutableStateOf(
            existing?.categoryId
                ?: data.categories.firstOrNull { it.type == startType }?.id
        )
    }
    var accountId by rememberSaveable {
        mutableStateOf(existing?.accountId ?: data.accounts.firstOrNull { !it.archived }?.id)
    }
    var recurrenceName by rememberSaveable {
        mutableStateOf(existing?.recurrence?.name ?: Recurrence.MONTHLY.name)
    }
    val recurrence = runCatching { Recurrence.valueOf(recurrenceName) }
        .getOrDefault(Recurrence.MONTHLY)
    var dateMillis by rememberSaveable {
        mutableLongStateOf(
            existing?.let { Formats.dateToMillis(LocalDate.ofEpochDay(it.nextDateEpochDay)) }
                ?: todayMillis
        )
    }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val categories = data.categories.filter { it.type == type }
    val amountCents = Formats.parseCents(amountText) ?: 0L
    val accountCurrency = data.currencyOf(accountId)
    val canSave = amountCents > 0L && accountId != null

    fun selectType(newType: TxType) {
        typeName = newType.name
        val current = data.category(categoryId)
        if (current == null || current.type != newType) {
            categoryId = data.categories.firstOrNull { it.type == newType }?.id
        }
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (existing != null) "Изменить платёж" else "Новый платёж",
                onBack = onBack,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == TxType.EXPENSE,
                    onClick = { selectType(TxType.EXPENSE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text("Расход") },
                )
                SegmentedButton(
                    selected = type == TxType.INCOME,
                    onClick = { selectType(TxType.INCOME) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text("Доход") },
                )
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { new ->
                    if (new.length <= 15 && new.all { it.isDigit() || it == ',' || it == '.' || it == ' ' }) {
                        amountText = new
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Сумма") },
                suffix = { Text(Currencies.symbol(accountCurrency)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                supportingText = {
                    Text("Сумма в валюте выбранного счёта ($accountCurrency)")
                },
            )

            Spacer(Modifier.height(16.dp))
            FieldLabel("Категория")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = category.id == categoryId,
                        onClick = { categoryId = category.id },
                        label = { Text(category.name, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                AppIcons.get(category.icon),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Счёт")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                data.accounts.forEach { account ->
                    FilterChip(
                        selected = account.id == accountId,
                        onClick = { accountId = account.id },
                        label = {
                            Text(
                                account.name + " " + Currencies.symbol(account.currency) +
                                    if (account.archived) " (архив)" else "",
                                maxLines = 1,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                AppIcons.get(account.icon),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Как часто")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Recurrence.entries.forEachIndexed { index, value ->
                    SegmentedButton(
                        selected = recurrence == value,
                        onClick = { recurrenceName = value.name },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = Recurrence.entries.size,
                        ),
                        label = {
                            Text(
                                when (value) {
                                    Recurrence.DAILY -> "День"
                                    Recurrence.WEEKLY -> "Неделя"
                                    Recurrence.MONTHLY -> "Месяц"
                                }
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Следующая операция")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { showDatePicker = true },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        Formats.fullDate(dateMillis),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Если дата уже наступила, операция появится сразу после сохранения.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 120) note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Заметка") },
                placeholder = { Text("Необязательно") },
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val currentAccount = accountId ?: return@Button
                    onSave(
                        RecurringRule(
                            id = existing?.id ?: newId(),
                            type = type,
                            amountCents = amountCents,
                            accountId = currentAccount,
                            categoryId = categoryId,
                            note = note.trim(),
                            recurrence = recurrence,
                            nextDateEpochDay = Formats.toLocalDate(dateMillis).toEpochDay(),
                            active = existing?.active ?: true,
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("Сохранить")
            }

            if (existing != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Удалить платёж", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        RuleDatePicker(
            initialMillis = dateMillis,
            onDateSelected = {
                dateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Удалить регулярный платёж?",
            text = "Автоматические операции по этому правилу больше не будут создаваться.",
            onConfirm = {
                showDelete = false
                onDelete(existing.id)
            },
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun RuleDatePicker(
    initialMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = Formats.utcDateMillis(Formats.toLocalDate(initialMillis)),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = state.selectedDateMillis
                    if (selected != null) {
                        val localDate = Instant.ofEpochMilli(selected).atZone(ZoneOffset.UTC).toLocalDate()
                        onDateSelected(Formats.dateToMillis(localDate))
                    } else {
                        onDismiss()
                    }
                },
            ) { Text("Готово") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    ) {
        DatePicker(state = state)
    }
}
