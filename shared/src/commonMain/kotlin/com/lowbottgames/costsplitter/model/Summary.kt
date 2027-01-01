package com.lowbottgames.costsplitter.model

internal fun EventDetails.summaryText(): String = buildString {
    val currency = event.currencySymbol
    val names = people.associate { it.id to it.name }
    appendLine(event.name)
    appendLine("Total: " + items.map { it.amount }.sum().format(currency))
    appendLine()
    appendLine("Balances")
    for ((person, balance) in personBalances()) {
        val status = when {
            balance < Money.Zero -> "owes"
            balance > Money.Zero -> "gets back"
            else -> "settled"
        }
        val magnitude = if (balance < Money.Zero) Money.Zero - balance else balance
        appendLine("${person.name} · $status ${magnitude.format(currency)}")
    }
    appendLine()
    appendLine("Items")
    for (item in items) {
        appendLine(listOf(item.name, item.amount.format(currency), item.date, item.category)
            .filter(String::isNotEmpty).joinToString(" · "))
        if (item.paid != item.amount) appendLine("Payment mismatch: ${item.paid.format(currency)} paid")
        if (item.notes.isNotBlank()) appendLine(item.notes)
    }
    if (repayments.isNotEmpty()) {
        appendLine()
        appendLine("Repayments")
        for (payment in repayments) {
            appendLine("${names[payment.fromId]} to ${names[payment.toId]} · ${payment.amount.format(currency)}")
        }
    }
}

internal fun EventDetails.summaryCsv(): String = buildString {
    fun field(text: String): String {
        val safe = if (text.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$text" else text
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
    val currency = event.currencySymbol
    val names = people.associate { it.id to it.name }
    fun row(type: String, name: String, amount: Money, item: Item? = null, to: String = "") {
        appendLine(
            listOf(
                type, field(event.name), field(name), field(to), amount.toDecimalString(currency),
                field(currency), item?.paid?.toDecimalString(currency).orEmpty(), field(item?.date.orEmpty()),
                field(item?.category.orEmpty()), field(item?.notes.orEmpty())
            ).joinToString(",")
        )
    }
    appendLine("Type,Event,Name,To,Amount,Currency,Paid,Date,Category,Notes")
    row("Total", event.name, items.map { it.amount }.sum())
    items.forEach { row("Item", it.name, it.amount, it) }
    personBalances().forEach { row("Balance", it.person.name, it.balance) }
    repayments.forEach { row("Repayment", names[it.fromId].orEmpty(), it.amount, to = names[it.toId].orEmpty()) }
}
