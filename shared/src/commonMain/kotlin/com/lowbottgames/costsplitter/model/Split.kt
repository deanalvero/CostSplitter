package com.lowbottgames.costsplitter.model

import kotlinx.serialization.Serializable

@Serializable
enum class SplitMode { Equal, Shares, Percent, Exact }

@Serializable
data class Split(
    val mode: SplitMode = SplitMode.Equal,
    val values: Map<Long, Long> = emptyMap()
) {
    fun allocate(amount: Money, ids: List<Long>, currency: String): Map<Long, Money>? {
        if (ids.isEmpty() || ids.distinct().size != ids.size || amount < Money.Zero) return null
        val step = if (currency.isWholeCurrency() && amount.minorUnits % 100 == 0L) 100L else 1L
        if (mode != SplitMode.Equal && values.keys != ids.toSet()) return null
        if (mode == SplitMode.Exact) {
            var remaining = amount.minorUnits
            for (value in values.values) {
                if (value !in 0..remaining || value % step != 0L) return null
                remaining -= value
            }
            return values.mapValues { Money(it.value) }.takeIf { remaining == 0L }
        }
        val weights = ids.map { if (mode == SplitMode.Equal) 1L else values.getValue(it) }
        if (weights.any { it !in 0L..Int.MAX_VALUE.toLong() }) return null
        val total = weights.sum()
        if (total !in 1L..Int.MAX_VALUE.toLong()) return null
        if (mode == SplitMode.Percent && total != 10_000L) return null
        val units = amount.minorUnits / step
        val whole = units / total
        val remainder = units % total
        val shares = weights.map { weight -> whole * weight + remainder * weight / total }.toMutableList()
        val extra = (units - shares.sum()).toInt()
        val order = ids.indices.sortedByDescending { remainder * weights[it] % total }
        repeat(extra) { shares[order[it]]++ }
        return ids.indices.associate { ids[it] to Money(shares[it] * step) }
    }
}

fun String.isWholeCurrency(): Boolean = this == "¥" || this == "₩"

fun isValidDate(date: String): Boolean {
    if (date.isEmpty()) return true
    if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(date)) return false
    val (year, month, day) = date.split('-').map(String::toInt)
    val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
    val lastDay = when (month) {
        2 -> if (leap) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    return year > 0 && month in 1..12 && day in 1..lastDay
}
