package com.lowbottgames.costsplitter.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CostSplitTest {

    private val people = listOf(Person(1, "Alex"), Person(2, "Sam"), Person(3, "Kim"))

    @Test
    fun payerGetsBackWhatOthersOwe() {
        val item = item(amount = 9000, participants = listOf(1, 2, 3), payments = listOf(1L to 9000L))

        assertEquals(Money(6000), item.balanceOf(1))
        assertEquals(Money(-3000), item.balanceOf(2))
        assertEquals(Money(-3000), item.balanceOf(3))
    }

    @Test
    fun payerWhoIsNotReceiverGetsFullAmountBack() {
        val item = item(amount = 5000, participants = listOf(2), payments = listOf(1L to 5000L))

        assertEquals(Money(5000), item.balanceOf(1))
        assertEquals(Money(-5000), item.balanceOf(2))
        assertNull(item.balanceOf(3))
    }

    @Test
    fun multiplePaymentsBySamePersonAreAdded() {
        val item = item(
            amount = 10000,
            participants = listOf(1, 2),
            payments = listOf(1L to 2500L, 1L to 3500L, 2L to 4000L)
        )

        assertEquals(Money(1000), item.balanceOf(1))
        assertEquals(Money(-1000), item.balanceOf(2))
    }

    @Test
    fun creditIsCappedAtItemAmount() {
        val item = item(amount = 5000, participants = listOf(1, 2), payments = listOf(1L to 8000L))

        assertEquals(Money(2500), item.balanceOf(1))
    }

    @Test
    fun unevenSharesStillAddUpToItemAmount() {
        val item = item(amount = 10000, participants = listOf(1, 2, 3), payments = emptyList())
        val shares = people.map { person -> checkNotNull(item.balanceOf(person.id)) }

        assertEquals(listOf(Money(-3334), Money(-3333), Money(-3333)), shares)
        assertEquals(Money(-10000), shares.sum())
    }

    @Test
    fun personBalancesAddUpItems() {
        val details = EventDetails(
            event = Event(1, "Trip", "$"),
            people = people,
            items = listOf(
                item(id = 1, amount = 9000, participants = listOf(1, 2, 3), payments = listOf(1L to 9000L)),
                item(id = 2, amount = 4000, participants = listOf(1, 2), payments = listOf(2L to 4000L))
            )
        )

        assertEquals(
            listOf(Money(4000), Money(-1000), Money(-3000)),
            details.personBalances().map(PersonBalance::balance)
        )
        assertEquals(listOf(1L), details.itemBalances(personId = 3).map { it.item.id })
    }

    private fun item(
        amount: Long,
        participants: List<Long>,
        payments: List<Pair<Long, Long>>,
        id: Long = 1
    ) = Item(
        id = id,
        name = "Item $id",
        amount = Money(amount),
        participantIds = participants,
        payments = payments.mapIndexed { index, (personId, paid) ->
            Payment(id = index + 1L, personId = personId, amount = Money(paid))
        }
    )
}
