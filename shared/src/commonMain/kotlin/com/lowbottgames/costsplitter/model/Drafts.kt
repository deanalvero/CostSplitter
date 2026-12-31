package com.lowbottgames.costsplitter.model

import kotlinx.serialization.Serializable

const val UNSAVED_ID = 0L

@Serializable
data class PersonDraft(
    val name: String,
    val id: Long = UNSAVED_ID
)

@Serializable
data class PaymentDraft(
    val personId: Long,
    val amount: Money,
    val id: Long = UNSAVED_ID
)

data class EventDraft(
    val name: String,
    val currencySymbol: String,
    val people: List<PersonDraft>,
    val id: Long = UNSAVED_ID
)

data class ItemDraft(
    val eventId: Long,
    val name: String,
    val amount: Money,
    val participantIds: Set<Long>,
    val payments: List<PaymentDraft>,
    val id: Long = UNSAVED_ID
)
