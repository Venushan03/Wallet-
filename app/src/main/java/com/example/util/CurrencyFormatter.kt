package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyFormatter {
  private val symbols = DecimalFormatSymbols(Locale.US)

  fun formatLkr(amount: Double): String {
    val formatter = DecimalFormat("#,##0.00", symbols)
    return "Rs. ${formatter.format(amount)}"
  }
}
