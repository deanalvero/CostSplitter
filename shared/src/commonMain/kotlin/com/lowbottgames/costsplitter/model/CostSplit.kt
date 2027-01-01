package com.lowbottgames.costsplitter.model

val Item.paid: Money get() = payments.map(Payment::amount).sum()

fun EventDetails.personBalances(): List<PersonBalance> {
    val totals = mutableMapOf<Long, Money>()
    fun add(id: Long, value: Money) {
        totals[id] = (totals[id] ?: Money.Zero) + value
    }
    items.forEach { item ->
        item.balances(event.currencySymbol).forEach { (id, amount) -> add(id, amount) }
    }
    repayments.forEach {
        add(it.fromId, it.amount)
        add(it.toId, Money.Zero - it.amount)
    }
    return people.map { PersonBalance(it, totals[it.id] ?: Money.Zero) }
}

fun EventDetails.itemBalances(personId: Long): List<ItemBalance> = items.mapNotNull { item ->
    item.balanceOf(personId, event.currencySymbol)?.let { balance -> ItemBalance(item, balance) }
}

fun Item.balanceOf(personId: Long, currency: String = ""): Money? = balances(currency)[personId]

private fun Item.balances(currency: String): Map<Long, Money> {
    val credits = payments.groupingBy { it.personId }.fold(Money.Zero) { sum, payment ->
        minOf(sum + payment.amount, amount)
    }.toMutableMap()
    split.allocate(amount, participantIds, currency)?.forEach { (id, share) ->
        credits[id] = (credits[id] ?: Money.Zero) - share
    }
    return credits
}

fun EventDetails.canSettle(): Boolean =
    items.all { item ->
        item.paid == item.amount &&
            item.split.allocate(item.amount, item.participantIds, event.currencySymbol) != null &&
            (!event.currencySymbol.isWholeCurrency() ||
                (item.amount.minorUnits % 100 == 0L && item.payments.all { it.amount.minorUnits % 100 == 0L }))
    } && (!event.currencySymbol.isWholeCurrency() || repayments.all { it.amount.minorUnits % 100 == 0L }) &&
        personBalances().map { it.balance }.sum() == Money.Zero
