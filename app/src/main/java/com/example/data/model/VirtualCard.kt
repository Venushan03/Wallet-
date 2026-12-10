package com.example.data.model

data class VirtualCard(
  val id: Long = 0L,
  val nickname: String,
  val holderName: String,
  val cardNumber: String,
  val expiryMonth: Int,
  val expiryYear: Int,
  val cvv: String,
  val network: CardNetwork,
  val style: CardStyle,
  val category: CardCategory,
  val spendingLimit: Double,
  val spentAmount: Double,
  val isFrozen: Boolean,
  val reminderEnabled: Boolean,
  val notes: String = "",
  val pinnedAt: Long = 0L,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val isPinned: Boolean
    get() = pinnedAt > 0L
  val digitsOnly: String
    get() = cardNumber.filter { it.isDigit() }

  val last4: String
    get() = digitsOnly.takeLast(4).padStart(4, '•')

  val formattedExpiry: String
    get() = "${expiryMonth.toString().padStart(2, '0')}/${(expiryYear % 100).toString().padStart(2, '0')}"

  val maskedNumber: String
    get() =
      if (network == CardNetwork.AMEX && digitsOnly.length == 15) {
        "•••• •••••• •${digitsOnly.takeLast(4)}"
      } else {
        "•••• •••• •••• $last4"
      }

  val formattedFullNumber: String
    get() = formatCardNumber(digitsOnly, network)

  val remainingLimit: Double
    get() = (spendingLimit - spentAmount).coerceAtLeast(0.0)

  val spendProgress: Float
    get() =
      if (spendingLimit <= 0.0) 0f
      else (spentAmount / spendingLimit).toFloat().coerceIn(0f, 1f)

  companion object {
    fun formatCardNumber(rawDigits: String, network: CardNetwork = CardNetwork.detect(rawDigits)): String {
      val digits = rawDigits.filter { it.isDigit() }
      if (digits.isEmpty()) return ""
      return if (network == CardNetwork.AMEX) {
        buildString {
          digits.forEachIndexed { idx, c ->
            if (idx == 4 || idx == 10) append(' ')
            append(c)
          }
        }
      } else {
        digits.chunked(4).joinToString(" ")
      }
    }

    fun isValidLuhn(rawDigits: String): Boolean {
      val digits = rawDigits.filter { it.isDigit() }
      if (digits.length < 13 || digits.length > 19) return false
      var sum = 0
      var alternate = false
      for (i in digits.length - 1 downTo 0) {
        var n = digits[i] - '0'
        if (alternate) {
          n *= 2
          if (n > 9) n -= 9
        }
        sum += n
        alternate = !alternate
      }
      return sum % 10 == 0
    }
  }
}
