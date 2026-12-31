package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.data.local.CostSplitterDao
import com.lowbottgames.costsplitter.data.local.EventEntity
import com.lowbottgames.costsplitter.data.local.ItemEntity
import com.lowbottgames.costsplitter.data.local.PaymentEntity
import com.lowbottgames.costsplitter.data.local.PersonEntity
import com.lowbottgames.costsplitter.data.local.toModel
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomCostSplitterRepository(
    private val dao: CostSplitterDao
) : CostSplitterRepository {

    override fun observeEvents(): Flow<List<Event>> =
        dao.observeEvents().map { events -> events.map(EventEntity::toModel) }

    override fun observeEvent(eventId: Long): Flow<EventDetails?> =
        dao.observeEvent(eventId).map { event -> event?.toModel() }

    override suspend fun saveEvent(draft: EventDraft) {
        dao.saveEvent(
            event = EventEntity(
                id = draft.id,
                name = draft.name,
                currencySymbol = draft.currencySymbol
            ),
            people = draft.people.map { person ->
                PersonEntity(id = person.id, eventId = draft.id, name = person.name)
            }
        )
    }

    override suspend fun saveItem(draft: ItemDraft) {
        dao.saveItem(
            item = ItemEntity(
                id = draft.id,
                eventId = draft.eventId,
                name = draft.name,
                amountMinor = draft.amount.minorUnits
            ),
            participantIds = draft.participantIds,
            payments = draft.payments.map { payment ->
                PaymentEntity(
                    id = payment.id,
                    itemId = draft.id,
                    personId = payment.personId,
                    amountMinor = payment.amount.minorUnits
                )
            }
        )
    }
}
