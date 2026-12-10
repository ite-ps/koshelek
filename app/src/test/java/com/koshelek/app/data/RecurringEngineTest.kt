package com.koshelek.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurringEngineTest {

    private fun rule(
        id: String = "rule",
        recurrence: Recurrence = Recurrence.MONTHLY,
        nextDate: LocalDate,
        active: Boolean = true,
        type: TxType = TxType.EXPENSE,
    ) = RecurringRule(
        id = id,
        type = type,
        amountCents = 150000,
        accountId = "acc",
        categoryId = "cat",
        note = "Аренда",
        recurrence = recurrence,
        nextDateEpochDay = nextDate.toEpochDay(),
        active = active,
    )

    @Test
    fun monthlyCatchesUpAndAdvances() {
        val today = LocalDate.of(2026, 12, 10)
        val data = AppData(recurring = listOf(rule(nextDate = LocalDate.of(2026, 9, 15))))

        val result = RecurringEngine.applyDue(data, today)

        assertEquals(3, result.transactions.size)
        val dates = result.transactions.map { Formats.toLocalDate(it.dateMillis) }.sorted()
        assertEquals(
            listOf(
                LocalDate.of(2026, 9, 15),
                LocalDate.of(2026, 10, 15),
                LocalDate.of(2026, 11, 15),
            ),
            dates,
        )
        assertEquals(
            LocalDate.of(2026, 12, 15).toEpochDay(),
            result.recurring.first().nextDateEpochDay,
        )
    }

    @Test
    fun dailyGeneratesAllDaysUntilToday() {
        val data = AppData(
            recurring = listOf(
                rule(recurrence = Recurrence.DAILY, nextDate = LocalDate.of(2026, 12, 8)),
            )
        )
        val result = RecurringEngine.applyDue(data, LocalDate.of(2026, 12, 10))
        assertEquals(3, result.transactions.size)
        assertEquals(
            LocalDate.of(2026, 12, 11).toEpochDay(),
            result.recurring.first().nextDateEpochDay,
        )
    }

    @Test
    fun inactiveRuleIsIgnored() {
        val data = AppData(
            recurring = listOf(
                rule(nextDate = LocalDate.of(2026, 1, 1), active = false),
            )
        )
        val result = RecurringEngine.applyDue(data, LocalDate.of(2026, 12, 10))
        assertTrue(result.transactions.isEmpty())
        assertEquals(
            LocalDate.of(2026, 1, 1).toEpochDay(),
            result.recurring.first().nextDateEpochDay,
        )
    }

    @Test
    fun futureRuleIsNotPosted() {
        val data = AppData(
            recurring = listOf(rule(nextDate = LocalDate.of(2027, 1, 1))),
        )
        val result = RecurringEngine.applyDue(data, LocalDate.of(2026, 12, 10))
        assertTrue(result.transactions.isEmpty())
    }

    @Test
    fun incomeRuleProducesIncomeTransaction() {
        val data = AppData(
            recurring = listOf(
                rule(nextDate = LocalDate.of(2026, 12, 1), type = TxType.INCOME),
            )
        )
        val result = RecurringEngine.applyDue(data, LocalDate.of(2026, 12, 10))
        assertEquals(1, result.transactions.size)
        assertEquals(TxType.INCOME, result.transactions.first().type)
    }
}
