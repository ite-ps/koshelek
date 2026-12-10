package com.koshelek.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.Formats
import com.koshelek.app.data.Transaction
import com.koshelek.app.data.TxType
import com.koshelek.app.data.category
import com.koshelek.app.data.currencyOf
import com.koshelek.app.data.newId
import com.koshelek.app.ui.AppIcons
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.ConfirmDialog
import com.koshelek.app.ui.components.FieldLabel
import com.koshelek.app.ui.components.IconBadge
import com.koshelek.app.ui.convertCurrency
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun TransactionEditScreen(
    data: AppData,
    transactionId: String?,
    initialTypeName: String?,
    onSave: (Transaction) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val existing = data.transactions.firstOrNull { it.id == transactionId }
    val startType = existing?.type
        ?: runCatching { TxType.valueOf(initialTypeName ?: "") }.getOrDefault(TxType.EXPENSE)
    val startCategory = existing?.categoryId
        ?: data.categories.firstOrNull { it.type == startType }?.id

    var typeName by rememberSaveable { mutableStateOf(startType.name) }
    val type = runCatching { TxType.valueOf(typeName) }.getOrDefault(TxType.EXPENSE)
    var amountText by rememberSaveable {
        mutableStateOf(existing?.let { Formats.amountForInput(it.amountCents) } ?: "")
    }
    var categoryId by rememberSaveable { mutableStateOf(startCategory) }
    var accountId by rememberSaveable {
        mutableStateOf(existing?.accountId ?: data.accounts.firstOrNull { !it.archived }?.id)
    }
    var toAccountId by rememberSaveable {
        mutableStateOf(
            existing?.toAccountId
                ?: data.accounts.firstOrNull { !it.archived && it.id != accountId }?.id
        )
    }
    var toAmountText by rememberSaveable {
        mutableStateOf(existing?.toAmountCents?.let { Formats.amountForInput(it) } ?: "")
    }
    var dateMillis by rememberSaveable {
        mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis())
    }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val accounts = data.accounts.sortedBy { it.archived }
    val categories = data.categories.filter { it.type == type }
    val amountCents = Formats.parseCents(amountText) ?: 0L
    val amountInvalid = amountText.isNotBlank() && Formats.parseCents(amountText) == null
    val sourceCurrency = data.currencyOf(accountId)
    val destinationCurrency = data.currencyOf(toAccountId)
    val isCrossCurrency = type == TxType.TRANSFER && sourceCurrency != destinationCurrency
    val convertedReceived = convertCurrency(
        amountCents,
        sourceCurrency,
        destinationCurrency,
        data.rates,
    )
    val manualReceived = Formats.parseCents(toAmountText)
    val receivedInvalid = isCrossCurrency && toAmountText.isNotBlank() && manualReceived == null
    val receivedCents = if (type == TxType.TRANSFER) {
        if (isCrossCurrency) manualReceived ?: convertedReceived else amountCents
    } else {
        null
    }
    val canSave = amountCents > 0L &&
        accountId != null &&
        !receivedInvalid &&
        (type != TxType.TRANSFER || (toAccountId != null && toAccountId != accountId))

    fun selectType(newType: TxType) {
        typeName = newType.name
        if (newType != TxType.TRANSFER) {
            val current = data.category(categoryId)
            if (current == null || current.type != newType) {
                categoryId = data.categories.firstOrNull { it.type == newType }?.id
            }
        }
        if (newType == TxType.TRANSFER && (toAccountId == null || toAccountId == accountId)) {
            toAccountId = data.accounts.firstOrNull { !it.archived && it.id != accountId }?.id
                ?: data.accounts.firstOrNull { it.id != accountId }?.id
        }
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (existing != null) "Операция" else "Новая операция",
                onBack = onBack,
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { showDelete = true }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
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
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    label = { Text("Расход") },
                )
                SegmentedButton(
                    selected = type == TxType.INCOME,
                    onClick = { selectType(TxType.INCOME) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    label = { Text("Доход") },
                )
                SegmentedButton(
                    selected = type == TxType.TRANSFER,
                    onClick = { selectType(TxType.TRANSFER) },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    label = { Text("Перевод") },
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
                textStyle = MaterialTheme.typography.displaySmall.copy(textAlign = TextAlign.Center),
                placeholder = {
                    Text(
                        "0",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.displaySmall,
                    )
                },
                suffix = { Text(Currencies.symbol(sourceCurrency), style = MaterialTheme.typography.titleLarge) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
                isError = amountInvalid,
                supportingText = if (amountInvalid) {
                    { Text("Введите корректную сумму") }
                } else {
                    null
                },
            )

            if (type != TxType.TRANSFER) {
                Spacer(Modifier.height(16.dp))
                FieldLabel("Категория")
                if (categories.isEmpty()) {
                    Text(
                        "Категорий пока нет — операцию можно сохранить без категории.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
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
                }
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel(if (type == TxType.TRANSFER) "Со счёта" else "Счёт")
            if (accounts.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        "Сначала добавьте счёт в разделе «Счета».",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { account ->
                        FilterChip(
                            selected = account.id == accountId,
                            onClick = {
                                accountId = account.id
                                if (type == TxType.TRANSFER && toAccountId == account.id) {
                                    toAccountId = data.accounts.firstOrNull {
                                        !it.archived && it.id != account.id
                                    }?.id ?: data.accounts.firstOrNull { it.id != account.id }?.id
                                }
                            },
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
            }

            if (type == TxType.TRANSFER) {
                Spacer(Modifier.height(16.dp))
                FieldLabel("На счёт")
                if (accounts.none { it.id != accountId }) {
                    Text(
                        "Для перевода нужен второй счёт. Добавьте его в разделе «Счета».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.filter { it.id != accountId }.forEach { account ->
                            FilterChip(
                                selected = account.id == toAccountId,
                                onClick = { toAccountId = account.id },
                                label = {
                                    Text(
                                        account.name + " " + Currencies.symbol(account.currency),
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
                }
            }

            if (isCrossCurrency) {
                Spacer(Modifier.height(16.dp))
                FieldLabel("Зачислено на счёт ($destinationCurrency)")
                OutlinedTextField(
                    value = toAmountText,
                    onValueChange = { new ->
                        if (new.length <= 15 && new.all { it.isDigit() || it == ',' || it == '.' || it == ' ' }) {
                            toAmountText = new
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(Formats.amountForInput(convertedReceived)) },
                    suffix = { Text(Currencies.symbol(destinationCurrency)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    isError = receivedInvalid,
                    supportingText = {
                        Text(
                            if (receivedInvalid) {
                                "Введите корректную сумму"
                            } else {
                                "По курсу: ${Formats.moneyIn(convertedReceived, destinationCurrency)}. " +
                                    "Оставьте пустым для автопересчёта."
                            }
                        )
                    },
                )
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Дата")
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
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Когда",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            Formats.fullDate(dateMillis),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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
                        Transaction(
                            id = existing?.id ?: newId(),
                            type = type,
                            amountCents = amountCents,
                            accountId = currentAccount,
                            toAccountId = if (type == TxType.TRANSFER) toAccountId else null,
                            toAmountCents = if (type == TxType.TRANSFER) receivedCents else null,
                            categoryId = if (type == TxType.TRANSFER) null else categoryId,
                            note = note.trim(),
                            dateMillis = dateMillis,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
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

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        TransactionDatePicker(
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
            title = "Удалить операцию?",
            text = "Операция на ${Formats.moneyIn(existing.amountCents, data.currencyOf(existing.accountId))} будет удалена безвозвратно.",
            onConfirm = {
                showDelete = false
                onDelete(existing.id)
            },
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun TransactionDatePicker(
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
