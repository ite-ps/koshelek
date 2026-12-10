package com.koshelek.app.ui

import com.koshelek.app.data.AppData
import com.koshelek.app.data.Budget
import com.koshelek.app.data.Category
import com.koshelek.app.data.Formats
import com.koshelek.app.data.Transaction
import com.koshelek.app.data.TxType
import com.koshelek.app.data.account
import com.koshelek.app.data.category
import java.time.YearMonth

fun accountBalance(data: AppData, accountId: String): Long {
    val account = data.account(accountId) ?: return 0L
    var balance = account.initialBalanceCents
    for (transaction in data.transactions) {
        if (transaction.type == TxType.TRANSFER) {
            if (transaction.accountId == accountId) balance -= transaction.amountCents
            if (transaction.toAccountId == accountId) balance += transaction.amountCents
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
    data.accounts.filterNot { it.archived }.sumOf { accountBalance(data, it.id) }

fun transactionsOfMonth(data: AppData, month: YearMonth): List<Transaction> =
    data.transactions.filter { Formats.monthOf(it.dateMillis) == month }

fun incomeOfMonth(data: AppData, month: YearMonth): Long =
    transactionsOfMonth(data, month).filter { it.type == TxType.INCOME }.sumOf { it.amountCents }

fun expenseOfMonth(data: AppData, month: YearMonth): Long =
    transactionsOfMonth(data, month).filter { it.type == TxType.EXPENSE }.sumOf { it.amountCents }

fun spentByCategory(data: AppData, month: YearMonth): Map<String, Long> =
    transactionsOfMonth(data, month)
        .filter { it.type == TxType.EXPENSE && it.categoryId != null }
        .groupBy { it.categoryId!! }
        .mapValues { entry -> entry.value.sumOf { it.amountCents } }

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
            val category = data.category(budget.categoryId) ?: return@mapNotNull null
            if (category.type != TxType.EXPENSE) return@mapNotNull null
            BudgetProgress(budget, category, spent[category.id] ?: 0L)
        }
        .sortedByDescending { if (it.limit > 0) it.spent.toFloat() / it.limit else 0f }
}
