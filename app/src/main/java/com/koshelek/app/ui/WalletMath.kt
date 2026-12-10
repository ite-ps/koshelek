package com.koshelek.app.ui

import com.koshelek.app.data.AppData
import com.koshelek.app.data.Budget
import com.koshelek.app.data.Category
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.CurrencyRate
import com.koshelek.app.data.Formats
import com.koshelek.app.data.Transaction
import com.koshelek.app.data.TxType
import com.koshelek.app.data.account
import com.koshelek.app.data.category
import com.koshelek.app.data.currencyOf
import com.koshelek.app.data.rootCategory
import java.time.YearMonth
import kotlin.math.roundToLong

fun convertCurrency(
    cents: Long,
    from: String,
    to: String,
    rates: List<CurrencyRate>,
): Long {
    if (from == to || cents == 0L) return cents
    val fromRate = Currencies.rateFor(rates, from)
    val toRate = Currencies.rateFor(rates, to)
    if (fromRate <= 0.0 || toRate <= 0.0) return cents
    return (cents.toDouble() * fromRate / toRate).roundToLong()
}

fun toBaseCents(data: AppData, cents: Long, currency: String): Long =
    convertCurrency(cents, currency, Currencies.BASE, data.rates)

fun transactionBaseCents(data: AppData, transaction: Transaction): Long =
    toBaseCents(data, transaction.amountCents, data.currencyOf(transaction.accountId))

fun transferReceivedCents(data: AppData, transaction: Transaction): Long {
    if (transaction.type != TxType.TRANSFER) return 0L
    val destination = data.account(transaction.toAccountId) ?: return transaction.amountCents
    return transaction.toAmountCents ?: convertCurrency(
        transaction.amountCents,
        data.currencyOf(transaction.accountId),
        destination.currency,
        data.rates,
    )
}

fun accountBalance(data: AppData, accountId: String): Long {
    val account = data.account(accountId) ?: return 0L
    var balance = account.initialBalanceCents
    for (transaction in data.transactions) {
        if (transaction.type == TxType.TRANSFER) {
            if (transaction.accountId == accountId) balance -= transaction.amountCents
            if (transaction.toAccountId == accountId) balance += transferReceivedCents(data, transaction)
        } else if (transaction.accountId == accountId) {
            balance += if (transaction.type == TxType.INCOME) {
                transaction.amountCents
            } else {
                -transaction.amountCents
            }
        }
    }
    return balance
}

fun accountBalances(data: AppData): Map<String, Long> =
    data.accounts.associate { it.id to accountBalance(data, it.id) }

fun totalBalance(data: AppData): Long =
    data.accounts.filterNot { it.archived }.sumOf {
        toBaseCents(data, accountBalance(data, it.id), it.currency)
    }

fun transactionsOfMonth(data: AppData, month: YearMonth): List<Transaction> =
    data.transactions.filter { Formats.monthOf(it.dateMillis) == month }

fun incomeOfMonth(data: AppData, month: YearMonth): Long =
    transactionsOfMonth(data, month)
        .filter { it.type == TxType.INCOME }
        .sumOf { transactionBaseCents(data, it) }

fun expenseOfMonth(data: AppData, month: YearMonth): Long =
    transactionsOfMonth(data, month)
        .filter { it.type == TxType.EXPENSE }
        .sumOf { transactionBaseCents(data, it) }

fun spentByCategory(data: AppData, month: YearMonth): Map<String, Long> {
    val rootIds = data.categories.associate { it.id to (it.parentId ?: it.id) }
    return transactionsOfMonth(data, month)
        .filter { it.type == TxType.EXPENSE && it.categoryId != null }
        .groupBy { rootIds[it.categoryId] ?: it.categoryId!! }
        .mapValues { entry ->
            entry.value.sumOf { transactionBaseCents(data, it) }
        }
}

data class BudgetProgress(
    val budget: Budget,
    val category: Category,
    val spent: Long,
) {
    val limit: Long get() = budget.limitCents
    val fraction: Float
        get() = if (limit <= 0L) 0f else (spent.toFloat() / limit).coerceIn(0f, 1f)
    val overspent: Boolean get() = spent > limit
}

fun budgetProgress(data: AppData, month: YearMonth): List<BudgetProgress> {
    val spent = spentByCategory(data, month)
    return data.budgets
        .mapNotNull { budget ->
            val category = data.category(budget.categoryId)?.let { data.rootCategory(it) }
                ?: return@mapNotNull null
            if (category.type != TxType.EXPENSE) return@mapNotNull null
            BudgetProgress(budget, category, spent[category.id] ?: 0L)
        }
        .sortedByDescending { if (it.limit > 0) it.spent.toFloat() / it.limit else 0f }
}
