package com.example.grupodorna.ui.quotes

import java.math.BigDecimal
import com.example.grupodorna.core.ui.formatExactDecimal
import java.util.Locale

/** Locale formatting only: no currency, conversion, arithmetic or loss of decimal precision. */
internal fun formatQuoteDecimal(value: BigDecimal, locale: Locale = Locale.getDefault()): String =
    formatExactDecimal(value, locale)
