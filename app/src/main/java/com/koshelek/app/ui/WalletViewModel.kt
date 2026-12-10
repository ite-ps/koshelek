package com.koshelek.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.koshelek.app.WalletApp
import com.koshelek.app.data.Account
import com.koshelek.app.data.AppData
import com.koshelek.app.data.AppTheme
import com.koshelek.app.data.Budget
import com.koshelek.app.data.Category
import com.koshelek.app.data.Csv
import com.koshelek.app.data.CurrencyRate
import com.koshelek.app.data.Defaults
import com.koshelek.app.data.Formats
import com.koshelek.app.data.RecurringRule
import com.koshelek.app.data.Transaction
import com.koshelek.app.data.WalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WalletViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WalletRepository = (application as WalletApp).repository

    val state: StateFlow<AppData?> = repository.state
    val data: AppData? get() = repository.state.value

    fun refreshRecurring() = repository.refreshRecurring()

    // --- Transactions ---

    fun saveTransaction(transaction: Transaction) = repository.update { data ->
        val exists = data.transactions.any { it.id == transaction.id }
        val transactions = if (exists) {
            data.transactions.map { if (it.id == transaction.id) transaction else it }
        } else {
            data.transactions + transaction
        }
        data.copy(transactions = transactions)
    }

    fun deleteTransaction(id: String) = repository.update { data ->
        data.copy(transactions = data.transactions.filterNot { it.id == id })
    }

    // --- Accounts ---

    fun saveAccount(account: Account) = repository.update { data ->
        val exists = data.accounts.any { it.id == account.id }
        val accounts = if (exists) {
            data.accounts.map { if (it.id == account.id) account else it }
        } else {
            data.accounts + account
        }
        data.copy(accounts = accounts)
    }

    fun deleteAccount(id: String) = repository.update { data ->
        data.copy(
            accounts = data.accounts.filterNot { it.id == id },
            transactions = data.transactions.filterNot { it.accountId == id || it.toAccountId == id },
            recurring = data.recurring.filterNot { it.accountId == id },
        )
    }

    // --- Categories ---

    fun saveCategory(category: Category) = repository.update { data ->
        val exists = data.categories.any { it.id == category.id }
        val categories = if (exists) {
            data.categories.map { if (it.id == category.id) category else it }
        } else {
            data.categories + category
        }
        data.copy(categories = categories)
    }

    fun deleteCategory(id: String) = repository.update { data ->
        val removedIds = data.categories.filter { it.id == id || it.parentId == id }.map { it.id }.toSet()
        data.copy(
            categories = data.categories.filterNot { it.id in removedIds },
            transactions = data.transactions.map {
                if (it.categoryId in removedIds) it.copy(categoryId = null) else it
            },
            budgets = data.budgets.filterNot { it.categoryId in removedIds },
            recurring = data.recurring.map {
                if (it.categoryId in removedIds) it.copy(categoryId = null) else it
            },
        )
    }

    // --- Budgets ---

    fun saveBudget(budget: Budget) = repository.update { data ->
        val budgets = data.budgets.filterNot {
            it.id == budget.id || it.categoryId == budget.categoryId
        }
        data.copy(budgets = budgets + budget)
    }

    fun deleteBudget(id: String) = repository.update { data ->
        data.copy(budgets = data.budgets.filterNot { it.id == id })
    }

    // --- Recurring ---

    fun saveRule(rule: RecurringRule) {
        repository.update { data ->
            val exists = data.recurring.any { it.id == rule.id }
            val rules = if (exists) {
                data.recurring.map { if (it.id == rule.id) rule else it }
            } else {
                data.recurring + rule
            }
            data.copy(recurring = rules)
        }
        repository.refreshRecurring()
    }

    fun toggleRule(id: String, active: Boolean) {
        repository.update { data ->
            data.copy(
                recurring = data.recurring.map {
                    if (it.id == id) it.copy(active = active) else it
                }
            )
        }
        if (active) repository.refreshRecurring()
    }

    fun deleteRule(id: String) = repository.update { data ->
        data.copy(recurring = data.recurring.filterNot { it.id == id })
    }

    // --- Preferences ---

    fun setTheme(theme: AppTheme) = repository.update { data ->
        data.copy(preferences = data.preferences.copy(theme = theme))
    }

    fun setDynamicColor(enabled: Boolean) = repository.update { data ->
        data.copy(preferences = data.preferences.copy(dynamicColor = enabled))
    }

    fun setRates(rates: List<CurrencyRate>) = repository.update { data ->
        data.copy(rates = rates)
    }

    fun resetAll() {
        repository.replaceAll(Defaults.seed())
    }

    // --- CSV ---

    fun exportCsv(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val snapshot = data ?: error("Данные ещё загружаются")
                    val resolver = getApplication<Application>().contentResolver
                    val stream = resolver.openOutputStream(uri)
                        ?: error("Не удалось открыть файл")
                    stream.use { it.write(Csv.export(snapshot).toByteArray(Charsets.UTF_8)) }
                    snapshot.transactions.size
                }
            }
            onResult(
                result.fold(
                    onSuccess = { "Экспортировано: ${Formats.operations(it)}" },
                    onFailure = { "Ошибка экспорта: ${it.message ?: "неизвестная ошибка"}" },
                )
            )
        }
    }

    fun importCsv(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    val text = resolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Не удалось прочитать файл")
                    val snapshot = data ?: error("Данные ещё загружаются")
                    val (updated, importResult) = Csv.import(text, snapshot)
                    repository.replaceAll(updated)
                    importResult
                }
            }
            onResult(
                result.fold(
                    onSuccess = { r ->
                        if (r.added == 0 && r.skipped == 0) {
                            "В файле не найдено операций"
                        } else {
                            val skippedText = if (r.skipped > 0) ", пропущено: ${r.skipped}" else ""
                            "Импортировано: ${r.added}$skippedText"
                        }
                    },
                    onFailure = { "Ошибка импорта: ${it.message ?: "неизвестная ошибка"}" },
                )
            )
        }
    }
}
