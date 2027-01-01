package com.lowbottgames.costsplitter.model

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline
import kotlin.math.absoluteValue

private const val MINOR_UNITS_PER_MAJOR = 100L
private const val FRACTION_DIGITS = 2
private const val MAX_WHOLE_DIGITS = 12

@Serializable
@JvmInline
value class Money(val minorUnits: Long) : Comparable<Money> {

    operator fun plus(other: Money): Money = Money(minorUnits + other.minorUnits)

    operator fun minus(other: Money): Money = Money(minorUnits - other.minorUnits)

    override fun compareTo(other: Money): Int = minorUnits.compareTo(other.minorUnits)

    fun toDecimalString(currencySymbol: String = ""): String {
        if (currencySymbol.isWholeCurrency() && minorUnits % 100 == 0L) return (minorUnits / 100).toString()
        val sign = if (minorUnits < 0) "-" else ""
        return sign + magnitude()
    }

    fun format(currencySymbol: String): String {
        val sign = if (minorUnits < 0) "-" else ""
        val digits = if (currencySymbol.isWholeCurrency()) 0 else FRACTION_DIGITS
        return "$sign$currencySymbol ${localizedNumber(magnitude(), digits)}"
    }

    private fun magnitude(): String {
        val whole = (minorUnits / MINOR_UNITS_PER_MAJOR).absoluteValue
        val fraction = (minorUnits % MINOR_UNITS_PER_MAJOR).absoluteValue
        return "$whole.${fraction.toString().padStart(FRACTION_DIGITS, '0')}"
    }

    companion object {
        val Zero = Money(0)

        private val AmountPattern = Regex("""(\d{0,$MAX_WHOLE_DIGITS})(?:[.,](\d{0,$FRACTION_DIGITS}))?""")

        fun isPartialAmount(text: CharSequence): Boolean = AmountPattern.matches(text)

        fun parse(text: CharSequence, currencySymbol: String = ""): Money? {
            val match = AmountPattern.matchEntire(text.trim()) ?: return null
            val (whole, fraction) = match.destructured
            if (whole.isEmpty() && fraction.isEmpty()) return null
            val wholeUnits = whole.ifEmpty { "0" }.toLong() * MINOR_UNITS_PER_MAJOR
            val units = wholeUnits + fraction.padEnd(FRACTION_DIGITS, '0').toLong()
            if (currencySymbol.isWholeCurrency() && units % 100 != 0L) return null
            return Money(units)
        }
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.Zero, Money::plus)

internal expect fun localizedNumber(value: String, digits: Int): String
