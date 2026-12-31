package com.lowbottgames.costsplitter.data.local

import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Payment
import com.lowbottgames.costsplitter.model.Person

internal fun EventEntity.toModel(): Event = Event(
    id = id,
    name = name,
    currencySymbol = currencySymbol
)

internal fun EventWithRelations.toModel(): EventDetails = EventDetails(
    event = event.toModel(),
    people = people.sortedBy(PersonEntity::id).map(PersonEntity::toModel),
    items = items.sortedBy { it.item.id }.map(ItemWithRelations::toModel)
)

private fun PersonEntity.toModel(): Person = Person(id = id, name = name)

private fun PaymentEntity.toModel(): Payment = Payment(
    id = id,
    personId = personId,
    amount = Money(amountMinor)
)

private fun ItemWithRelations.toModel(): Item = Item(
    id = item.id,
    name = item.name,
    amount = Money(item.amountMinor),
    participantIds = participants.map(ItemParticipantEntity::personId).sorted(),
    payments = payments.sortedBy(PaymentEntity::id).map(PaymentEntity::toModel)
)
