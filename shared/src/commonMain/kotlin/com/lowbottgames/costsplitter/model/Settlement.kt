package com.lowbottgames.costsplitter.model

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield

private data class Group(val ids: List<Long>, val balance: Long)

suspend fun minimumPayments(balances: List<PersonBalance>): List<Repayment> {
    val context = currentCoroutineContext()
    val amounts = balances.associate { it.person.id to it.balance.minorUnits }.filterValues { it != 0L }
    require(amounts.values.sum() == 0L)
    val choices = mutableMapOf<List<Long>, Long>()
    val costs = mutableMapOf<List<Long>, Int>()

    var visited = 0

    suspend fun cost(values: List<Long>): Int {
        context.ensureActive()
        if (values.isEmpty()) return 0
        costs[values]?.let { return it }
        if (++visited % 512 == 0) yield()
        val first = values.first()
        var best = values.size
        var selected = 0L
        val positives = values.count { it > 0 }
        val lowerBound = maxOf(positives, values.size - positives)
        val others = values.drop(1)
        val candidates = others.filter { (it < 0) != (first < 0) }.distinct()
        for (candidate in candidates.sortedBy { if (it == -first) 0 else 1 }) {
            val next = (others - candidate).toMutableList()
            if (candidate + first != 0L) next.add(candidate + first)
            val count = 1 + cost(next.sorted())
            if (count < best) {
                best = count
                selected = candidate
            }
            if (best == lowerBound || first == -candidate) break
        }
        choices[values] = selected
        costs[values] = best
        return best
    }

    val groups = amounts.map { Group(listOf(it.key), it.value) }.toMutableList()
    val result = mutableListOf<Repayment>()
    while (groups.isNotEmpty()) {
        groups.sortBy { it.balance }
        val key = groups.map { it.balance }
        cost(key)
        val first = groups.removeAt(0)
        val other = groups.removeAt(groups.indexOfFirst { it.balance == choices.getValue(key) })
        val merged = Group(first.ids + other.ids, first.balance + other.balance)
        if (merged.balance != 0L) {
            groups.add(merged)
            continue
        }
        val remaining = merged.ids.associateWith { amounts.getValue(it) }.toMutableMap()
        val creditors = remaining.filterValues { it > 0 }.keys.iterator()
        var creditor = creditors.next()
        for (debtor in merged.ids.filter { amounts.getValue(it) < 0 }) {
            var owed = -remaining.getValue(debtor)
            while (owed > 0L) {
                if (remaining.getValue(creditor) == 0L) creditor = creditors.next()
                val transfer = minOf(owed, remaining.getValue(creditor))
                result += Repayment(debtor, creditor, Money(transfer))
                remaining[creditor] = remaining.getValue(creditor) - transfer
                owed -= transfer
            }
        }
    }
    return result
}
