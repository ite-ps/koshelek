package com.koshelek.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class TxType { EXPENSE, INCOME, TRANSFER }

@Serializable
enum class Recurrence { DAILY, WEEKLY, MONTHLY }

@Serializable
enum class AppTheme { SYSTEM, LIGHT, DARK }

@Serializable
data class Account(
    val id: String = newId(),
    val name: String,
    val icon: String = "wallet",
    val color: Long = 0xFF6E8B74,
    val initialBalanceCents: Long = 0L,
    val archived: Boolean = false,
    val currency: String = Currencies.BASE,
)

@Serializable
data class Category(
    val id: String = newId(),
    val name: String,
    val type: TxType,
    val icon: String = "other",
    val color: Long = 0xFF90A4AE,
    val parentId: String? = null,
)

@Serializable
data class Transaction(
    val id: String = newId(),
    val type: TxType,
    val amountCents: Long,
    val accountId: String,
    val toAccountId: String? = null,
    val toAmountCents: Long? = null,
    val categoryId: String? = null,
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
data class Budget(
    val id: String = newId(),
    val categoryId: String,
    val limitCents: Long,
)

@Serializable
data class RecurringRule(
    val id: String = newId(),
    val type: TxType,
    val amountCents: Long,
    val accountId: String,
    val categoryId: String? = null,
    val note: String = "",
    val recurrence: Recurrence,
    val nextDateEpochDay: Long,
    val active: Boolean = true,
)

@Serializable
data class Preferences(
    val theme: AppTheme = AppTheme.SYSTEM,
    val dynamicColor: Boolean = true,
)

@Serializable
data class AppData(
    val schema: Int = 3,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val recurring: List<RecurringRule> = emptyList(),
    val rates: List<CurrencyRate> = Currencies.defaultRates(),
    val preferences: Preferences = Preferences(),
    val seeded: Boolean = false,
)

fun newId(): String = UUID.randomUUID().toString()

fun AppData.account(id: String?): Account? = accounts.firstOrNull { it.id == id }
fun AppData.category(id: String?): Category? = categories.firstOrNull { it.id == id }
fun AppData.budgetFor(categoryId: String?): Budget? = budgets.firstOrNull { it.categoryId == categoryId }
fun AppData.currencyOf(accountId: String?): String =
    account(accountId)?.currency ?: Currencies.BASE

fun AppData.parentCategory(category: Category?): Category? =
    category?.parentId?.let { parentId -> categories.firstOrNull { it.id == parentId } }

fun AppData.rootCategory(category: Category?): Category? =
    parentCategory(category) ?: category

fun AppData.childCategories(parentId: String?): List<Category> =
    if (parentId == null) emptyList() else categories.filter { it.parentId == parentId }

fun AppData.rootCategoryId(categoryId: String?): String? =
    category(categoryId)?.let { it.parentId ?: it.id }

fun AppData.deleteCategoryCascade(id: String): AppData {
    val removedIds = categories
        .filter { it.id == id || it.parentId == id }
        .map { it.id }
        .toSet()
    return copy(
        categories = categories.filterNot { it.id in removedIds },
        transactions = transactions.map {
            if (it.categoryId in removedIds) it.copy(categoryId = null) else it
        },
        budgets = budgets.filterNot { it.categoryId in removedIds },
        recurring = recurring.map {
            if (it.categoryId in removedIds) it.copy(categoryId = null) else it
        },
    )
}
