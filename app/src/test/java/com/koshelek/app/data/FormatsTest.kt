package com.koshelek.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatsTest {

    @Test
    fun parseAmountVariants() {
        assertEquals(123456L, Formats.parseCents("1 234,56"))
        assertEquals(123456L, Formats.parseCents("1234.56"))
        assertEquals(123456L, Formats.parseCents("1234,56"))
        assertEquals(100000L, Formats.parseCents("1000"))
        assertEquals(150L, Formats.parseCents("1,5"))
        assertEquals(-150000L, Formats.parseCents("-1500"))
        assertNull(Formats.parseCents(""))
        assertNull(Formats.parseCents("abc"))
        assertNull(Formats.parseCents("1,234,56"))
        assertNull(Formats.parseCents("-"))
        assertNull(Formats.parseCents("1,234"))
    }

    @Test
    fun formatMoney() {
        assertEquals("1\u00A0234,56 \u20BD", Formats.money(123456))
        assertEquals("1\u00A0234,56", Formats.money(123456, withSymbol = false))
        assertEquals("0 \u20BD", Formats.money(0))
        assertEquals("\u22121\u00A0000 \u20BD", Formats.money(-100000))
        assertEquals("1\u00A0000,00 \u20BD", Formats.money(100000, forceDecimals = true))
    }

    @Test
    fun amountForInput() {
        assertEquals("1234,56", Formats.amountForInput(123456))
        assertEquals("1000", Formats.amountForInput(100000))
        assertEquals("-50,50", Formats.amountForInput(-5050))
    }

    @Test
    fun russianPlural() {
        assertEquals("1 операция", Formats.operations(1))
        assertEquals("2 операции", Formats.operations(2))
        assertEquals("5 операций", Formats.operations(5))
        assertEquals("11 операций", Formats.operations(11))
        assertEquals("21 операция", Formats.operations(21))
    }
}
