package com.lowbottgames.costsplitter.model

import java.math.RoundingMode
import java.text.NumberFormat

internal actual fun localizedNumber(value: String, digits: Int): String =
    NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = digits
        maximumFractionDigits = digits
        roundingMode = RoundingMode.HALF_UP
    }.format(value.toBigDecimal())
