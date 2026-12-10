package com.koshelek.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.account
import com.koshelek.app.ui.accountBalances
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.IconBadge
import com.koshelek.app.ui.components.ScreenTopBar
import com.koshelek.app.ui.components.SectionTitle
import com.koshelek.app.ui.components.TransactionRow
import com.koshelek.app.ui.expenseOfMonth
import com.koshelek.app.ui.incomeOfMonth
import com.koshelek.app.ui.toBaseCents
import com.koshelek.app.ui.transactionBaseCents
import com.koshelek.app.ui.transactionsOfMonth
import java.time.YearMonth

@Composable
fun HomeScreen(
    data: AppData,
    onAddTransaction: () -> Unit,
    onOpenAccounts: () -> Unit,
    onEditAccount: (String) -> Unit,
    onEditTransaction: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val month = YearMonth.now()
    val balances = accountBalances(data)
    val activeAccounts = data.accounts.filterNot { it.archived }
    val monthIncome = incomeOfMonth(data, month)
    val monthExpense = expenseOfMonth(data, month)
    val monthTransactions = transactionsOfMonth(data, month).sortedByDescending { it.dateMillis }
    val groups = monthTransactions
        .groupBy { Formats.toLocalDate(it.dateMillis) }
        .entries
        .sortedByDescending { it.key }

    Scaffold(
        topBar = {
            ScreenTopBar(
                "Кошелёк",
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "Поиск")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTransaction,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Добавить") },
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
        ) {
            item {
                BalanceCard(
                    total = activeAccounts.sumOf { balances[it.id] ?: 0L },
                    income = monthIncome,
                    expense = monthExpense,
                    monthName = Formats.monthName(month),
                    hasForeignCurrencies = activeAccounts.any { it.currency != Currencies.BASE },
                    onClick = onOpenAccounts,
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                SectionTitle("Счета")
            }

            item {
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activeAccounts, key = { it.id }) { account ->
                        AccountMiniCard(
                            name = account.name,
                            icon = account.icon,
                            color = account.color,
                            balance = balances[account.id] ?: 0L,
                            currency = account.currency,
                            onClick = { onEditAccount(account.id) },
                        )
                    }
                    item {
                        ManageAccountsCard(onClick = onOpenAccounts)
                    }
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
                SectionTitle("Операции", hint = Formats.monthName(month))
            }

            if (groups.isEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    EmptyState(
                        icon = "other",
                        title = "Пока пусто",
                        text = "Добавьте первый доход или расход — всё остальное приложение посчитает само.",
                        actionLabel = "Добавить операцию",
                        onAction = onAddTransaction,
                    )
                }
            }

            groups.forEach { (date, transactions) ->
                item(key = "day-$date") {
                    DayHeader(
                        label = Formats.dayHeader(date),
                        expense = transactions
                            .filter { it.type == TxType.EXPENSE }
                            .sumOf { transactionBaseCents(data, it) },
                    )
                }
                items(transactions, key = { it.id }) { transaction ->
                    TransactionRow(
                        data = data,
                        transaction = transaction,
                        onClick = { onEditTransaction(transaction.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(
    total: Long,
    income: Long,
    expense: Long,
    monthName: String,
    hasForeignCurrencies: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Все счета",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    monthName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = Formats.money(total),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
            )
            if (hasForeignCurrencies) {
                Text(
                    "в пересчёте на рубли",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Доходы",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    )
                    Text(
                        "+" + Formats.money(income),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Расходы",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    )
                    Text(
                        "\u2212" + Formats.money(expense),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountMiniCard(
    name: String,
    icon: String,
    color: Long,
    balance: Long,
    currency: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(148.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(14.dp)) {
            IconBadge(icon, color, size = 36.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                Formats.moneyIn(balance, currency),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ManageAccountsCard(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(148.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text("Все счета", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Управление",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayHeader(label: String, expense: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        if (expense > 0L) {
            Text(
                "\u2212" + Formats.money(expense),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
