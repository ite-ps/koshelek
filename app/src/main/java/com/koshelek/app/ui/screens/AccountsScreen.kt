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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.koshelek.app.data.Account
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.Defaults
import com.koshelek.app.data.Formats
import com.koshelek.app.data.newId
import com.koshelek.app.ui.AppIcons
import com.koshelek.app.ui.accountBalance
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.ColorPicker
import com.koshelek.app.ui.components.ConfirmDialog
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.FieldLabel
import com.koshelek.app.ui.components.IconBadge
import com.koshelek.app.ui.components.IconPicker
import com.koshelek.app.ui.components.ScreenTopBar
import com.koshelek.app.ui.components.SectionTitle
import com.koshelek.app.ui.totalBalance

@Composable
fun AccountsScreen(
    data: AppData,
    onAddAccount: () -> Unit,
    onEditAccount: (String) -> Unit,
    onBack: () -> Unit,
) {
    val active = data.accounts.filterNot { it.archived }
    val archived = data.accounts.filter { it.archived }
    val total = totalBalance(data)
    val hasForeign = active.any { it.currency != Currencies.BASE }

    Scaffold(
        topBar = { BackTopBar("Счета", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddAccount,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Счёт") },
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
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Column(Modifier.padding(22.dp)) {
                        Text(
                            "Всего на счетах",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            Formats.money(total),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (hasForeign) {
                            Text(
                                "В пересчёте на рубли по курсам",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${Formats.plural(active.size, "активный счёт", "активных счёта", "активных счетов")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            if (data.accounts.isEmpty()) {
                item {
                    EmptyState(
                        icon = "wallet",
                        title = "Нет счетов",
                        text = "Добавьте наличные, карту или вклад, чтобы видеть общий баланс.",
                        actionLabel = "Добавить счёт",
                        onAction = onAddAccount,
                    )
                }
            }

            if (active.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionTitle("Активные")
                }
                active.forEach { account ->
                    item(key = account.id) {
                        AccountCard(
                            name = account.name,
                            icon = account.icon,
                            color = account.color,
                            balance = accountBalance(data, account.id),
                            currency = account.currency,
                            archived = false,
                            onClick = { onEditAccount(account.id) },
                        )
                    }
                }
            }

            if (archived.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionTitle("Архив")
                }
                archived.forEach { account ->
                    item(key = account.id) {
                        AccountCard(
                            name = account.name,
                            icon = account.icon,
                            color = account.color,
                            balance = accountBalance(data, account.id),
                            currency = account.currency,
                            archived = true,
                            onClick = { onEditAccount(account.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCard(
    name: String,
    icon: String,
    color: Long,
    balance: Long,
    currency: String,
    archived: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon, color, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (archived) "В архиве \u00B7 $currency" else "Баланс \u00B7 $currency",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                Formats.moneyIn(balance, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = if (archived) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun AccountEditScreen(
    data: AppData,
    accountId: String?,
    onSave: (Account) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val existing = data.accounts.firstOrNull { it.id == accountId }
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var balanceText by rememberSaveable {
        mutableStateOf(existing?.initialBalanceCents?.let { Formats.amountForInput(it) } ?: "0")
    }
    var icon by rememberSaveable { mutableStateOf(existing?.icon ?: "wallet") }
    var color by rememberSaveable {
        mutableStateOf(existing?.color ?: Defaults.accountColors.first())
    }
    var archived by rememberSaveable { mutableStateOf(existing?.archived ?: false) }
    var currency by rememberSaveable { mutableStateOf(existing?.currency ?: Currencies.BASE) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val balanceCents = Formats.parseCents(balanceText) ?: 0L
    val canSave = name.isNotBlank()
    val relatedTransactions = if (existing != null) {
        data.transactions.count { it.accountId == existing.id || it.toAccountId == existing.id }
    } else {
        0
    }
    val currencyLocked = relatedTransactions > 0

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (existing != null) "Изменить счёт" else "Новый счёт",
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
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Название") },
                placeholder = { Text("Например, Карта Сбербанка") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )

            Spacer(Modifier.height(14.dp))
            FieldLabel("Валюта")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Currencies.all.forEach { info ->
                    FilterChip(
                        selected = currency == info.code,
                        enabled = !currencyLocked,
                        onClick = { currency = info.code },
                        label = { Text("${info.code} ${info.symbol}") },
                    )
                }
            }
            if (currencyLocked) {
                Text(
                    "У счёта уже есть операции — валюта зафиксирована.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = balanceText,
                onValueChange = { new ->
                    if (new.length <= 14 && new.all { it.isDigit() || it == ',' || it == '.' || it == ' ' }) {
                        balanceText = new
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Начальный баланс") },
                suffix = { Text(Currencies.symbol(currency)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                supportingText = {
                    Text("Сколько денег было на счёте изначально (${Currencies.name(currency)})")
                },
            )

            Spacer(Modifier.height(20.dp))
            FieldLabel("Иконка")
            IconPicker(
                selected = icon,
                icons = AppIcons.accountIcons,
                onSelect = { icon = it },
            )

            Spacer(Modifier.height(20.dp))
            FieldLabel("Цвет")
            ColorPicker(
                selected = color,
                colors = Defaults.accountColors,
                onSelect = { color = it },
            )

            if (existing != null) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { archived = !archived }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("В архиве", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Счёт скроется с главного экрана",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = archived, onCheckedChange = { archived = it })
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    onSave(
                        Account(
                            id = existing?.id ?: newId(),
                            name = name.trim(),
                            icon = icon,
                            color = color,
                            initialBalanceCents = balanceCents,
                            archived = archived,
                            currency = currency,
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
                    Text("Удалить счёт", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Удалить счёт?",
            text = "Счёт «${existing.name}» и связанные операции ($relatedTransactions) будут удалены безвозвратно.",
            onConfirm = {
                showDelete = false
                onDelete(existing.id)
            },
            onDismiss = { showDelete = false },
        )
    }
}
