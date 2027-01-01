@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.lowbottgames.costsplitter.model

internal actual fun localizedNumber(value: String, digits: Int): String =
    formatDecimal(value, digits)

private fun formatDecimal(value: String, digits: Int): String =
    js("new Intl.NumberFormat(undefined, {minimumFractionDigits: digits, maximumFractionDigits: digits}).format(value)")
