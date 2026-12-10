package com.koshelek.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryDeletionTest {

    private val products = Category(id = "products", name = "Продукты", type = TxType.EXPENSE)
    private val magnit = Category(
        id = "magnit",
        name = "Магнит",
        type = TxType.EXPENSE,
        parentId = products.id,
    )
    private val other = Category(id = "other", name = "Другое", type = TxType.EXPENSE)

    private fun data(): AppData = AppData(
        categories = listOf(products, magnit, other),
        transactions = listOf(
            Transaction(
                id = "tx-magnit",
                type = TxType.EXPENSE,
                amountCents = 10000,
                accountId = "cash",
                categoryId = magnit.id,
                dateMillis = 0,
            ),
            Transaction(
                id = "tx-other",
                type = TxType.EXPENSE,
                amountCents = 5000,
                accountId = "cash",
                categoryId = other.id,
                dateMillis = 0,
            ),
        ),
        budgets = listOf(
            Budget(id = "budget-products", categoryId = products.id, limitCents = 100000),
            Budget(id = "budget-other", categoryId = other.id, limitCents = 50000),
        ),
        recurring = listOf(
            RecurringRule(
                id = "rule-magnit",
                type = TxType.EXPENSE,
                amountCents = 2000,
                accountId = "cash",
                categoryId = magnit.id,
                recurrence = Recurrence.MONTHLY,
                nextDateEpochDay = 0,
            )
        ),
    )

    @Test
    fun deletingParentCascadesToSubcategories() {
        val cleaned = data().deleteCategoryCascade(products.id)

        assertTrue(cleaned.categories.none { it.id == products.id || it.id == magnit.id })
        assertTrue(cleaned.categories.any { it.id == other.id })

        assertNull(cleaned.transactions.first { it.id == "tx-magnit" }.categoryId)
        assertEquals(other.id, cleaned.transactions.first { it.id == "tx-other" }.categoryId)

        assertTrue(cleaned.budgets.none { it.id == "budget-products" })
        assertTrue(cleaned.budgets.any { it.id == "budget-other" })
        assertNull(cleaned.recurring.first().categoryId)
    }

    @Test
    fun deletingSubcategoryKeepsParent() {
        val cleaned = data().deleteCategoryCascade(magnit.id)

        assertTrue(cleaned.categories.any { it.id == products.id })
        assertTrue(cleaned.categories.none { it.id == magnit.id })
        assertNull(cleaned.transactions.first { it.id == "tx-magnit" }.categoryId)
        assertTrue(cleaned.budgets.any { it.id == "budget-products" })
    }
}
