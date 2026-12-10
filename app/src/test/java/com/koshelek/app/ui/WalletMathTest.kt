package com.koshelek.app.ui

import com.koshelek.app.data.Account
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Budget
import com.koshelek.app.data.Category
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.Formats
import com.koshelek.app.data.Transaction
import com.koshelek.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class WalletMathTest {

    private val month = YearMonth.of(2026, 12)

    private fun day(day: Int): Long = Formats.dateToMillis(LocalDate.of(2026, 12, day))

    private fun data(): AppData {
        val cash = Account(id = "cash", name = "Наличные", initialBalanceCents = 100000)
        val card = Account(id = "card", name = "Карта", initialBalanceCents = 0)
        val food = Category(id = "food", name = "Продукты", type = TxType.EXPENSE)
        val funCat = Category(id = "fun", name = "Развлечения", type = TxType.EXPENSE)
        val salary = Category(id = "salary", name = "Зарплата", type = TxType.INCOME)
        return AppData(
            accounts = listOf(cash, card),
            categories = listOf(food, funCat, salary),
            budgets = listOf(
                Budget(id = "budget-food", categoryId = food.id, limitCents = 100000),
                Budget(id = "budget-fun", categoryId = funCat.id, limitCents = 50000),
            ),
            transactions = listOf(
                Transaction(type = TxType.INCOME, amountCents = 50000, accountId = "card", categoryId = salary.id, dateMillis = day(1)),
                Transaction(type = TxType.EXPENSE, amountCents = 20000, accountId = "cash", categoryId = food.id, dateMillis = day(2)),
                Transaction(type = TxType.EXPENSE, amountCents = 5000, accountId = "card", categoryId = funCat.id, dateMillis = day(3)),
                Transaction(type = TxType.TRANSFER, amountCents = 30000, accountId = "cash", toAccountId = "card", dateMillis = day(4)),
                Transaction(
                    type = TxType.EXPENSE,
                    amountCents = 50000,
                    accountId = "cash",
                    categoryId = food.id,
                    dateMillis = Formats.dateToMillis(LocalDate.of(2026, 11, 30)),
                ),
            ),
        )
    }

    @Test
    fun accountBalancesIncludeTransfersAndAllHistory() {
        val data = data()
        assertEquals(0L, accountBalance(data, "cash"))
        assertEquals(75000L, accountBalance(data, "card"))
        assertEquals(75000L, totalBalance(data))
    }

    @Test
    fun monthlyTotalsIgnoreTransfers() {
        val data = data()
        assertEquals(50000L, incomeOfMonth(data, month))
        assertEquals(25000L, expenseOfMonth(data, month))
    }

    @Test
    fun budgetProgressUsesCurrentMonthExpenses() {
        val data = data()
        val progress = budgetProgress(data, month)
        assertEquals(2, progress.size)
        val food = progress.first { it.category.id == "food" }
        assertEquals(20000L, food.spent)
        assertEquals(100000L, food.limit)
        assertEquals(0.2f, food.fraction, 0.001f)
        assertEquals(false, food.overspent)
    }

    @Test
    fun overspentBudgetIsFlagged() {
        val data = data().copy(
            transactions = data().transactions + Transaction(
                type = TxType.EXPENSE,
                amountCents = 90000,
                accountId = "card",
                categoryId = "food",
                dateMillis = day(9),
            )
        )
        val food = budgetProgress(data, month).first { it.category.id == "food" }
        assertEquals(110000L, food.spent)
        assertTrue(food.overspent)
        assertEquals(1f, food.fraction, 0.001f)
    }

    @Test
    fun convertsBetweenCurrencies() {
        val rates = Currencies.defaultRates()
        assertEquals(900000L, convertCurrency(10000, "USD", "RUB", rates))
        assertEquals(10000L, convertCurrency(900000, "RUB", "USD", rates))
        assertEquals(9000L, convertCurrency(10000, "USD", "EUR", rates))
    }

    @Test
    fun foreignAccountsAreConvertedInTotalBalance() {
        val data = AppData(
            accounts = listOf(
                Account(id = "rub", name = "Рубли", initialBalanceCents = 500000),
                Account(id = "usd", name = "Доллары", initialBalanceCents = 10000, currency = "USD"),
            ),
            rates = Currencies.defaultRates(),
        )
        assertEquals(1400000L, totalBalance(data))
    }

    @Test
    fun crossCurrencyTransferUsesReceivedAmount() {
        val data = AppData(
            accounts = listOf(
                Account(id = "usd", name = "Доллары", currency = "USD"),
                Account(id = "rub", name = "Рубли"),
            ),
            rates = Currencies.defaultRates(),
            transactions = listOf(
                Transaction(
                    type = TxType.TRANSFER,
                    amountCents = 10000,
                    accountId = "usd",
                    toAccountId = "rub",
                    toAmountCents = 850000,
                    dateMillis = day(1),
                )
            ),
        )
        assertEquals(-10000L, accountBalance(data, "usd"))
        assertEquals(850000L, accountBalance(data, "rub"))
    }

    @Test
    fun crossCurrencyTransferAutoConvertsWhenReceivedAmountMissing() {
        val data = AppData(
            accounts = listOf(
                Account(id = "usd", name = "Доллары", currency = "USD"),
                Account(id = "rub", name = "Рубли"),
            ),
            rates = Currencies.defaultRates(),
            transactions = listOf(
                Transaction(
                    type = TxType.TRANSFER,
                    amountCents = 10000,
                    accountId = "usd",
                    toAccountId = "rub",
                    dateMillis = day(1),
                )
            ),
        )
        assertEquals(900000L, accountBalance(data, "rub"))
    }

    @Test
    fun budgetSpendingIsConvertedToBaseCurrency() {
        val food = Category(id = "food", name = "Продукты", type = TxType.EXPENSE)
        val data = AppData(
            accounts = listOf(
                Account(id = "usd", name = "Доллары", currency = "USD"),
                Account(id = "rub", name = "Рубли"),
            ),
            categories = listOf(food),
            budgets = listOf(Budget(id = "b", categoryId = "food", limitCents = 1000000)),
            rates = Currencies.defaultRates(),
            transactions = listOf(
                Transaction(type = TxType.EXPENSE, amountCents = 10000, accountId = "usd", categoryId = "food", dateMillis = day(2)),
                Transaction(type = TxType.EXPENSE, amountCents = 5000, accountId = "rub", categoryId = "food", dateMillis = day(3)),
            ),
        )
        val progress = budgetProgress(data, month).first()
        assertEquals(905000L, progress.spent)
        assertEquals(0.905f, progress.fraction, 0.001f)
    }

    @Test
    fun subcategoryExpensesRollUpToParentBudget() {
        val products = Category(id = "products", name = "Продукты", type = TxType.EXPENSE)
        val magnit = Category(
            id = "magnit",
            name = "Магнит",
            type = TxType.EXPENSE,
            parentId = products.id,
        )
        val data = AppData(
            accounts = listOf(Account(id = "cash", name = "Наличные")),
            categories = listOf(products, magnit),
            budgets = listOf(Budget(id = "budget", categoryId = products.id, limitCents = 100000)),
            transactions = listOf(
                Transaction(
                    type = TxType.EXPENSE,
                    amountCents = 25000,
                    accountId = "cash",
                    categoryId = magnit.id,
                    dateMillis = day(2),
                )
            ),
        )

        assertEquals(mapOf(products.id to 25000L), spentByCategory(data, month))
        val progress = budgetProgress(data, month).first()
        assertEquals(products.id, progress.category.id)
        assertEquals(25000L, progress.spent)
    }
}
