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
    val payments: List<Payment>,
    val split: Split = Split(),
    val date: String = "",
    val notes: String = "",
    val category: String = ""
)

data class EventDetails(
    val event: Event,
    val people: List<Person>,
    val items: List<Item>,
    val repayments: List<Repayment> = emptyList()
)

data class PersonBalance(
    val person: Person,
    val balance: Money
)

data class ItemBalance(
    val item: Item,
    val balance: Money
)

@Serializable
data class Repayment(
    val fromId: Long,
    val toId: Long,
    val amount: Money,
    val id: Long = 0
)
