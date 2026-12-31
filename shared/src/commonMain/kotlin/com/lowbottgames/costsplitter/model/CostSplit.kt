package com.lowbottgames.costsplitter.model

fun EventDetails.personBalances(): List<PersonBalance> = people.map { person ->
    PersonBalance(
        person = person,
        balance = itemBalances(person.id).map(ItemBalance::balance).sum()
    )
}

fun EventDetails.itemBalances(personId: Long): List<ItemBalance> = items.mapNotNull { item ->
    item.balanceOf(personId)?.let { balance -> ItemBalance(item, balance) }
}

fun Item.balanceOf(personId: Long): Money? {
    val personPayments = payments.filter { it.personId == personId }
    val participantIndex = participantIds.indexOf(personId)
    val isParticipant = participantIndex >= 0
    if (!isParticipant && personPayments.isEmpty()) return null

    val credited = minOf(personPayments.map(Payment::amount).sum(), amount)
    val share = if (isParticipant) shareAt(participantIndex) else Money.Zero
    return credited - share
}

private fun Item.shareAt(participantIndex: Int): Money {
    val baseShare = amount.minorUnits / participantIds.size
    val leftoverUnits = amount.minorUnits % participantIds.size
    return Money(if (participantIndex < leftoverUnits) baseShare + 1 else baseShare)
}
