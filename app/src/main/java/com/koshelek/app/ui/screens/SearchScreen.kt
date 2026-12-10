package com.koshelek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.account
import com.koshelek.app.data.category
import com.koshelek.app.data.currencyOf
import com.koshelek.app.data.parentCategory
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.TransactionRow
import com.koshelek.app.ui.transactionBaseCents

@Composable
fun SearchScreen(
    data: AppData,
    onEditTransaction: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }

    val normalized = query.trim().lowercase()
    val filtered = data.transactions
        .filter { transaction ->
            val typeMatches = when (typeFilter) {
                "EXPENSE" -> transaction.type == TxType.EXPENSE
                "INCOME" -> transaction.type == TxType.INCOME
                "TRANSFER" -> transaction.type == TxType.TRANSFER
                else -> true
            }
            if (!typeMatches) return@filter false
            if (normalized.isEmpty()) return@filter true

            val category = data.category(transaction.categoryId)
            val parent = data.parentCategory(category)
            val account = data.account(transaction.accountId)
            val toAccount = data.account(transaction.toAccountId)
            val haystack = buildString {
                append(transaction.note.lowercase())
                append(' ')
                category?.name?.lowercase()?.let { append(it).append(' ') }
                parent?.name?.lowercase()?.let { append(it).append(' ') }
                account?.name?.lowercase()?.let { append(it).append(' ') }
                toAccount?.name?.lowercase()?.let { append(it).append(' ') }
                append(Formats.amountForInput(transaction.amountCents).lowercase())
                append(' ')
                append(Formats.amountForInput(transaction.amountCents).replace(',', ' '))
                append(' ')
                append(Formats.money(transaction.amountCents, withSymbol = false).replace("\u00A0", ""))
                append(' ')
                append(data.currencyOf(transaction.accountId).lowercase())
                append(' ')
                append(Formats.fullDate(transaction.dateMillis).lowercase())
                append(' ')
                append(Formats.toLocalDate(transaction.dateMillis).toString())
            }
            normalized.split(' ').filter { it.isNotBlank() }.all { haystack.contains(it) }
        }
        .sortedByDescending { it.dateMillis }

    val groups = filtered
        .groupBy { Formats.toLocalDate(it.dateMillis) }
        .entries
        .sortedByDescending { it.key }

    val filters = listOf(
        "ALL" to "Все",
        "EXPENSE" to "Расходы",
        "INCOME" to "Доходы",
        "TRANSFER" to "Переводы",
    )

    Scaffold(
        topBar = { BackTopBar("Поиск и история", onBack) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Заметка, категория, счёт, сумма, дата") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEach { (code, label) ->
                    FilterChip(
                        selected = typeFilter == code,
                        onClick = { typeFilter = code },
                        label = { Text(label) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (normalized.isEmpty() && typeFilter == "ALL") {
                        Formats.operations(filtered.size)
                    } else {
                        "Найдено: ${Formats.operations(filtered.size)}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (data.transactions.isEmpty()) {
                EmptyState(
                    icon = "other",
                    title = "Операций пока нет",
                    text = "Добавьте доход или расход — поиск появится здесь.",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else if (filtered.isEmpty()) {
                EmptyState(
                    icon = "other",
                    title = "Ничего не найдено",
                    text = "Попробуйте изменить запрос или сбросить фильтр.",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 24.dp),
                ) {
                    groups.forEach { (date, transactions) ->
                        item(key = "search-day-$date") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    Formats.dayHeader(date),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.weight(1f))
                                val dayExpense = transactions
                                    .filter { it.type == TxType.EXPENSE }
                                    .sumOf { transactionBaseCents(data, it) }
                                if (dayExpense > 0L) {
                                    Text(
                                        "\u2212" + Formats.money(dayExpense),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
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
    }
}
