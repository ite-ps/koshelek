package com.koshelek.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvTest {

    private fun date(month: Int, day: Int): Long =
        Formats.dateToMillis(LocalDate.of(2026, month, day))

    private fun sampleData(): AppData {
        val card = Account(id = "acc-card", name = "Карта")
        val cash = Account(id = "acc-cash", name = "Наличные")
        val food = Category(id = "cat-food", name = "Продукты", type = TxType.EXPENSE)
        val salary = Category(id = "cat-salary", name = "Зарплата", type = TxType.INCOME)
        return AppData(
            accounts = listOf(card, cash),
            categories = listOf(food, salary),
            transactions = listOf(
                Transaction(
                    id = "t1",
                    type = TxType.EXPENSE,
                    amountCents = 123456,
                    accountId = card.id,
                    categoryId = food.id,
                    note = "Молоко; хлеб \"домашний\"",
                    dateMillis = date(12, 5),
                ),
                Transaction(
                    id = "t2",
                    type = TxType.INCOME,
                    amountCents = 500000,
                    accountId = card.id,
                    categoryId = salary.id,
                    note = "Аванс",
                    dateMillis = date(12, 5),
                ),
                Transaction(
                    id = "t3",
                    type = TxType.TRANSFER,
                    amountCents = 100000,
                    accountId = card.id,
                    toAccountId = cash.id,
                    note = "На карман",
                    dateMillis = date(12, 6),
                ),
            ),
        )
    }

    @Test
    fun roundTripPreservesTransactions() {
        val data = sampleData()
        val csv = Csv.export(data)
        assertTrue(csv.startsWith("\uFEFFДата;Тип;Сумма"))
        assertTrue(csv.contains("Перевод"))

        val (imported, result) = Csv.import(csv, AppData())
        assertEquals(3, result.added)
        assertEquals(0, result.skipped)
        assertEquals(3, imported.transactions.size)

        val expense = imported.transactions.first { it.type == TxType.EXPENSE }
        assertEquals(123456L, expense.amountCents)
        assertEquals("Молоко; хлеб \"домашний\"", expense.note)
        assertEquals(date(12, 5), expense.dateMillis)
        assertEquals("Продукты", imported.categories.first { it.id == expense.categoryId }.name)

        val transfer = imported.transactions.first { it.type == TxType.TRANSFER }
        assertEquals("Карта", imported.accounts.first { it.id == transfer.accountId }.name)
        assertEquals("Наличные", imported.accounts.first { it.id == transfer.toAccountId }.name)
        assertNotEquals(transfer.accountId, transfer.toAccountId)
    }

    @Test
    fun importIntoExistingDataReusesAccountsAndCategories() {
        val data = sampleData()
        val csv = Csv.export(data)
        val (imported, result) = Csv.import(csv, data)
        assertEquals(3, result.added)
        assertEquals(2, imported.accounts.size)
        assertEquals(2, imported.categories.size)
        assertEquals(6, imported.transactions.size)
    }

    @Test
    fun importSkipsRowsWithoutAccount() {
        val csv = """
            Дата;Тип;Сумма;Категория;Счёт;Счёт получателя;Заметка
            2026-01-01 12:00;Расход;100,00;Продукты;;;
            2026-01-02 12:00;Доход;500,00;Зарплата;Карта;;
        """.trimIndent()

        val (imported, result) = Csv.import(csv, AppData())
        assertEquals(1, result.added)
        assertEquals(1, result.skipped)
        assertEquals(1, imported.transactions.size)
        assertEquals(TxType.INCOME, imported.transactions.first().type)
    }

    @Test
    fun importDoesNotDuplicateOnRepeatedImport() {
        val csv = Csv.export(sampleData())
        val first = Csv.import(csv, AppData()).first
        val second = Csv.import(csv, first).first
        assertEquals(6, second.transactions.size)
        assertEquals(2, second.accounts.size)
    }

    @Test
    fun currencyRoundTrip() {
        val data = AppData(
            accounts = listOf(
                Account(id = "usd", name = "Доллары", currency = "USD"),
                Account(id = "eur", name = "Евро", currency = "EUR"),
            ),
            transactions = listOf(
                Transaction(
                    type = TxType.EXPENSE,
                    amountCents = 1250,
                    accountId = "usd",
                    note = "Кофе",
                    dateMillis = date(12, 7),
                ),
                Transaction(
                    type = TxType.TRANSFER,
                    amountCents = 1000,
                    accountId = "usd",
                    toAccountId = "eur",
                    toAmountCents = 900,
                    note = "Обмен",
                    dateMillis = date(12, 8),
                ),
            ),
        )

        val csv = Csv.export(data)
        val (imported, result) = Csv.import(csv, AppData())
        assertEquals(2, result.added)

        val accounts = imported.accounts.associateBy { it.name }
        assertEquals("USD", accounts["Доллары"]!!.currency)
        assertEquals("EUR", accounts["Евро"]!!.currency)

        val transfer = imported.transactions.first { it.type == TxType.TRANSFER }
        assertEquals(1000L, transfer.amountCents)
        assertEquals(900L, transfer.toAmountCents)
    }

    @Test
    fun subcategoryRoundTrip() {
        val parent = Category(id = "parent-food", name = "Продукты", type = TxType.EXPENSE)
        val child = Category(
            id = "child-magnit",
            name = "Магнит",
            type = TxType.EXPENSE,
            parentId = parent.id,
        )
        val data = AppData(
            accounts = listOf(Account(id = "card", name = "Карта")),
            categories = listOf(parent, child),
            transactions = listOf(
                Transaction(
                    type = TxType.EXPENSE,
                    amountCents = 150000,
                    accountId = "card",
                    categoryId = child.id,
                    note = "Продукты на неделю",
                    dateMillis = date(12, 9),
                )
            ),
        )

        val csv = Csv.export(data)
        assertTrue(csv.contains("Подкатегория"))

        val (imported, result) = Csv.import(csv, AppData())
        assertEquals(1, result.added)
        val transactionCategoryId = imported.transactions.first().categoryId
        val transactionCategory = imported.categories.first { it.id == transactionCategoryId }
        assertEquals("Магнит", transactionCategory.name)
        assertEquals(
            "Продукты",
            imported.categories.first { it.id == transactionCategory.parentId }.name,
        )
    }
}
