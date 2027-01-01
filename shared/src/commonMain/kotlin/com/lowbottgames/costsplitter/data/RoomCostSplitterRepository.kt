package com.lowbottgames.costsplitter.data

import com.lowbottgames.costsplitter.data.local.CostSplitterDao
import com.lowbottgames.costsplitter.data.local.EventEntity
import com.lowbottgames.costsplitter.data.local.ItemEntity
import com.lowbottgames.costsplitter.data.local.PaymentEntity
import com.lowbottgames.costsplitter.data.local.PersonEntity
import com.lowbottgames.costsplitter.data.local.RepaymentEntity
import com.lowbottgames.costsplitter.data.local.toModel
import com.lowbottgames.costsplitter.model.Event
import com.lowbottgames.costsplitter.model.EventDetails
import com.lowbottgames.costsplitter.model.EventDraft
import com.lowbottgames.costsplitter.model.ItemDraft
import com.lowbottgames.costsplitter.model.Repayment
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
            removed = draft.removedPeople,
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
                amountMinor = draft.amount.minorUnits,
                splitMode = draft.split.mode.name,
                date = draft.date,
                notes = draft.notes,
                category = draft.category
            ),
            participantIds = draft.participantIds,
            splitValues = draft.split.values,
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

    override suspend fun deleteEvent(eventId: Long): UndoDeletion {
        val original = dao.removeEvent(eventId)
        return UndoDeletion { dao.restoreEvent(original) }
    }

    override suspend fun deleteItem(eventId: Long, itemId: Long): UndoDeletion {
        val original = dao.removeItem(eventId, itemId)
        return UndoDeletion { dao.restoreItem(original) }
    }

    override suspend fun recordRepayment(eventId: Long, repayment: Repayment) {
        dao.saveRepayment(
            RepaymentEntity(0, eventId, repayment.fromId, repayment.toId, repayment.amount.minorUnits)
        )
    }

    override suspend fun deleteRepayment(eventId: Long, id: Long): UndoDeletion {
        val original = dao.removeRepayment(eventId, id)
        return UndoDeletion { dao.saveRepayment(original) }
    }
}
