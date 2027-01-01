package com.lowbottgames.costsplitter.data.local

import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.Item
import com.lowbottgames.costsplitter.model.Money
import com.lowbottgames.costsplitter.model.Payment
import com.lowbottgames.costsplitter.model.Person
import com.lowbottgames.costsplitter.model.Repayment
import com.lowbottgames.costsplitter.model.Split
import com.lowbottgames.costsplitter.model.SplitMode

internal fun EventEntity.toModel(): Event = Event(
    id = id,
    name = name,
    currencySymbol = currencySymbol
)

internal fun EventWithRelations.toModel(): EventDetails = EventDetails(
    event = event.toModel(),
    people = people.sortedBy(PersonEntity::id).map(PersonEntity::toModel),
    items = items.sortedBy { it.item.id }.map(ItemWithRelations::toModel),
    repayments = repayments.sortedBy { it.id }.map {
        Repayment(it.fromId, it.toId, Money(it.amountMinor), it.id)
    }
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
    payments = payments.sortedBy(PaymentEntity::id).map(PaymentEntity::toModel),
    split = if (item.splitMode == SplitMode.Equal.name) Split() else Split(
        SplitMode.valueOf(item.splitMode),
        participants.associate { it.personId to it.splitValue }
    ),
    date = item.date,
    notes = item.notes,
    category = item.category
)
