package com.lowbottgames.costsplitter.model

import kotlinx.serialization.Serializable

data class Event(
    val id: Long,
    val name: String,
    val currencySymbol: String
)

@Serializable
data class Person(
    val id: Long,
    val name: String
)

data class Payment(
    val id: Long,
    val personId: Long,
    val amount: Money
)

data class Item(
    val id: Long,
    val name: String,
    val amount: Money,
    val participantIds: List<Long>,
    val payments: List<Payment>
)

data class EventDetails(
    val event: Event,
    val people: List<Person>,
    val items: List<Item>
)

data class PersonBalance(
    val person: Person,
    val balance: Money
)

data class ItemBalance(
    val item: Item,
    val balance: Money
)
