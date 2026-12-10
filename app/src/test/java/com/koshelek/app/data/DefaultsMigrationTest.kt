package com.koshelek.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultsMigrationTest {

    @Test
    fun seedContainsRequestedSubcategories() {
        val categories = Defaults.defaultCategories()

        val groceries = categories.firstOrNull { it.name == "Продукты" && it.parentId == null }
        assertNotNull(groceries)
        val groceryChildren = categories.filter { it.parentId == groceries!!.id }.map { it.name }
        assertTrue("Магнит" in groceryChildren)
        assertTrue("Пятёрочка" in groceryChildren)
        assertTrue("Перекрёсток" in groceryChildren)

        val transport = categories.firstOrNull { it.name == "Транспорт" && it.parentId == null }
        assertNotNull(transport)
        val transportChildren = categories.filter { it.parentId == transport!!.id }.map { it.name }
        assertTrue("Такси" in transportChildren)
        assertTrue("Автобус" in transportChildren)

        val marketplace = categories.firstOrNull { it.name == "Маркетплейсы" && it.parentId == null }
        assertNotNull(marketplace)
        val marketplaceChildren = categories.filter { it.parentId == marketplace!!.id }.map { it.name }
        assertTrue("Ozon" in marketplaceChildren)
        assertTrue("Wildberries" in marketplaceChildren)
        assertTrue("AliExpress" in marketplaceChildren)

        val people = categories.firstOrNull { it.name == "Переводы людям" && it.parentId == null }
        assertNotNull(people)
        assertEquals(TxType.EXPENSE, people!!.type)
        val peopleChildren = categories.filter { it.parentId == people.id }.map { it.name }
        assertTrue("Другу" in peopleChildren)
        assertTrue("По номеру телефона" in peopleChildren)
    }

    @Test
    fun migrationAddsSubcategoriesToOldData() {
        val groceries = Category(
            id = "existing-groceries",
            name = "Продукты",
            type = TxType.EXPENSE,
            icon = "groceries",
            color = 0xFFE57373,
        )
        val old = AppData(categories = listOf(groceries), schema = 2)

        val migrated = Defaults.migrateCategories(old)

        assertEquals(3, migrated.schema)
        val magnit = migrated.categories.firstOrNull { it.name == "Магнит" }
        assertNotNull(magnit)
        assertEquals(groceries.id, magnit!!.parentId)
        assertTrue(migrated.categories.any { it.name == "Маркетплейсы" && it.parentId == null })
        assertTrue(migrated.categories.any { it.name == "Переводы людям" && it.parentId == null })
    }

    @Test
    fun migrationIsIdempotent() {
        val first = Defaults.migrateCategories(AppData(schema = 2))
        val second = Defaults.migrateCategories(first)
        assertEquals(first.categories.size, second.categories.size)
        assertEquals(3, second.schema)
    }
}
