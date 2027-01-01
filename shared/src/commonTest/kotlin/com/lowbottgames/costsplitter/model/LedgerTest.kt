package com.lowbottgames.costsplitter.model

import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LedgerTest {
    private val ids = listOf(1L, 2L, 3L)
    private val people = ids.map { Person(it, "Person $it") }

    @Test
    fun splitModesPreserveTheAmount() {
        val amount = Money(1001)
        val shares = Split(SplitMode.Shares, mapOf(1L to 2L, 2L to 1L, 3L to 1L))
        val percent = Split(SplitMode.Percent, mapOf(1L to 5000L, 2L to 2500L, 3L to 2500L))
        val exact = Split(SplitMode.Exact, mapOf(1L to 501L, 2L to 250L, 3L to 250L))
        for (split in listOf(shares, percent, exact)) {
            val amounts = assertNotNull(split.allocate(amount, ids, "$"))
            assertEquals(listOf(Money(501), Money(250), Money(250)), amounts.values.toList())
        }
        assertNull(exact.allocate(Money(1000), ids, "$"))
        assertNull(shares.copy(mode = SplitMode.Percent).allocate(amount, ids, "$"))
        assertNull(shares.allocate(amount, ids.drop(1), "$"))
        assertNull(Split(SplitMode.Shares, ids.associateWith { 0L }).allocate(amount, ids, "$"))
        val large = Money(99_999_999_999_999)
        assertEquals(large, assertNotNull(percent.allocate(large, ids, "$")).values.sum())
    }

    @Test
    fun wholeCurrenciesAllocateOnlyWholeUnits() {
        for (currency in listOf("¥", "₩")) {
            val amount = assertNotNull(Money.parse("10", currency))
            assertEquals("10", amount.toDecimalString(currency))
            assertNull(Money.parse("1.05", currency))
            val shares = assertNotNull(Split().allocate(amount, ids, currency))
            assertEquals(listOf(Money(400), Money(300), Money(300)), shares.values.toList())
        }
    }

    @Test
    fun datesAndSpreadsheetFieldsAreValidated() {
        assertTrue(isValidDate("2024-02-29"))
        assertTrue(isValidDate(""))
        assertFalse(isValidDate("2100-02-29"))
        assertFalse(isValidDate("2026-04-31"))
        val item = Item(1, "=SUM(A1)", Money(1200), ids, emptyList(), notes = "One, \"two\"\nThree")
        val event = EventDetails(Event(1, "Trip", "$"), people, listOf(item))
        assertTrue(event.summaryCsv().contains("\"'=SUM(A1)\""))
        assertTrue(event.summaryCsv().contains("\"One, \"\"two\"\"\nThree\""))
        assertTrue(event.summaryText().contains("Payment mismatch"))
        assertFalse(event.canSettle())
    }

    @Test
    fun repaymentsReduceBalancesAndNeverChangeSpending() = runTest {
        val item = Item(1, "Trip", Money(900), ids, listOf(Payment(1, 1, Money(900))))
        val event = EventDetails(Event(1, "Trip", "$"), people, listOf(item), listOf(Repayment(2, 1, Money(200))))
        assertEquals(listOf(400L, -100L, -300L), event.personBalances().map { it.balance.minorUnits })
        assertTrue(event.canSettle())
        val payments = minimumPayments(event.personBalances())
        assertEquals(2, payments.size)
        val settled = event.copy(repayments = event.repayments + payments)
        assertTrue(settled.personBalances().all { it.balance == Money.Zero })
        assertEquals(Money(900), settled.items.single().amount)
    }

    @Test
    fun settlementMatchesAnIndependentExhaustivePartitionSearch() = runTest {
        val random = Random(27)
        repeat(100) {
            val amounts = List(7) { random.nextLong(-10, 11) }
            val values = (amounts + -amounts.sum()).filter { it != 0L }
            val balances = values.mapIndexed { i, n -> PersonBalance(Person(i.toLong(), "P$i"), Money(n)) }
            val payments = minimumPayments(balances)
            val remaining = values.toMutableList()
            for (payment in payments) {
                val from = payment.fromId.toInt()
                val to = payment.toId.toInt()
                assertTrue(values[from] < 0 && values[to] > 0 && payment.amount > Money.Zero)
                remaining[from] += payment.amount.minorUnits
                remaining[to] -= payment.amount.minorUnits
            }
            assertTrue(remaining.all { it == 0L })
            assertEquals(values.size - zeroSumGroups(values), payments.size, values.toString())
        }
    }

    private fun zeroSumGroups(values: List<Long>): Int {
        if (values.isEmpty()) return 0
        var groups = 1
        for (mask in 1 until (1 shl values.size) step 2) {
            val (part, rest) = values.indices.partition { mask and (1 shl it) != 0 }
            if (part.sumOf { values[it] } == 0L) {
                groups = maxOf(groups, 1 + zeroSumGroups(rest.map { values[it] }))
            }
        }
        return groups
    }
}
