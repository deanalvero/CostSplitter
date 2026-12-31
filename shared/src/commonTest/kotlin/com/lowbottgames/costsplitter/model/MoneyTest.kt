package com.lowbottgames.costsplitter.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoneyTest {

    @Test
    fun parsesWholeAndFractionalAmounts() {
        assertEquals(Money(1200), Money.parse("12"))
        assertEquals(Money(1250), Money.parse("12.5"))
        assertEquals(Money(1205), Money.parse("12,05"))
        assertEquals(Money(50), Money.parse(".5"))
        assertEquals(Money(1200), Money.parse("12."))
        assertEquals(Money.Zero, Money.parse("0"))
    }

    @Test
    fun rejectsInvalidAmounts() {
        listOf("", " ", ".", "abc", "1.234", "-5", "1.2.3", "1234567890123").forEach { text ->
            assertNull(Money.parse(text), "Expected '$text' to be rejected")
        }
    }

    @Test
    fun acceptsPartialAmountsWhileTyping() {
        assertTrue(Money.isPartialAmount(""))
        assertTrue(Money.isPartialAmount("."))
        assertTrue(Money.isPartialAmount("12."))
        assertFalse(Money.isPartialAmount("12.345"))
        assertFalse(Money.isPartialAmount("12a"))
    }

    @Test
    fun formatsWithSignBeforeCurrency() {
        assertEquals("$ 12.05", Money(1205).format("$"))
        assertEquals("-₱ 0.05", Money(-5).format("₱"))
        assertEquals("$ 0.00", Money.Zero.format("$"))
    }

    @Test
    fun decimalStringRoundTrips() {
        val amount = Money(123456)
        assertEquals("1234.56", amount.toDecimalString())
        assertEquals(amount, Money.parse(amount.toDecimalString()))
    }
}
