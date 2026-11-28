package com.example.grupodorna.core.ui

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** Decimal formatting only; preserves scale, sign and precision without assigning currency. */
internal fun formatExactDecimal(value: BigDecimal, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = value.scale().coerceAtLeast(0)
        maximumFractionDigits = value.scale().coerceAtLeast(0)
    }.format(value)
