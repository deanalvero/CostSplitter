package com.lowbottgames.costsplitter

import com.lowbottgames.costsplitter.model.Money
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleTest {
    @Test
    fun usesDeviceSeparatorsAndCurrencyPrecision() {
        val original = Locale.getDefault(Locale.Category.FORMAT)
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY)
            assertEquals("€ 1.234,56", Money(123456).format("€"))
            assertEquals("¥ 1.234", Money(123400).format("¥"))
            Locale.setDefault(Locale.Category.FORMAT, Locale.US)
            assertEquals("-₩ 1,234", Money(-123400).format("₩"))
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, original)
        }
    }
}
