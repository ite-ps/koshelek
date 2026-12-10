package com.koshelek.app.ui

import com.koshelek.app.data.Account
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Budget
import com.koshelek.app.data.Category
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
}
