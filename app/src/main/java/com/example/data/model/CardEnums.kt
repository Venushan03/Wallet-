package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class CardNetwork(val displayName: String, val badgeCode: String) {
  VISA("Visa", "VISA"),
  MASTERCARD("Mastercard", "MC"),
  AMEX("American Express", "AMEX"),
  RUPAY("RuPay", "RUPAY"),
  DISCOVER("Discover", "DISC"),
  VIRTUAL("Virtual Card", "VCW");

  companion object {
    fun detect(rawDigits: String): CardNetwork {
      val digits = rawDigits.filter { it.isDigit() }
      if (digits.isEmpty()) return VIRTUAL
      return when {
        digits.startsWith("4") -> VISA
        digits.startsWith("34") || digits.startsWith("37") -> AMEX
        digits.startsWith("60") || digits.startsWith("6521") || digits.startsWith("6522") -> RUPAY
        digits.startsWith("6011") || digits.startsWith("65") -> DISCOVER
        digits.take(2).toIntOrNull()?.let { it in 51..55 } == true -> MASTERCARD
        digits.take(4).toIntOrNull()?.let { it in 2221..2720 } == true -> MASTERCARD
        else -> VIRTUAL
      }
    }
  }
}

enum class CardStyle(
  val label: String,
  val gradientColors: List<Color>,
  val sheenColors: List<Color>,
  val accentColor: Color,
  val isGoldChip: Boolean,
) {
  AURORA_PRISM(
    label = "Aurora Prism",
    gradientColors = listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFFD946EF)),
    sheenColors = listOf(Color(0x66FFFFFF), Color(0x4467E8F9), Color(0x55F0ABFC)),
    accentColor = Color(0xFF67E8F9),
    isGoldChip = false,
  ),
  SOLAR_EMBER(
    label = "Solar Ember",
    gradientColors = listOf(Color(0xFFF43F5E), Color(0xFFF97316), Color(0xFFFACC15)),
    sheenColors = listOf(Color(0x66FFFBEB), Color(0x44FDE047), Color(0x44FDA4AF)),
    accentColor = Color(0xFFFDE047),
    isGoldChip = true,
  ),
  EMERALD_CYBER(
    label = "Emerald Cyber",
    gradientColors = listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF2DD4BF)),
    sheenColors = listOf(Color(0x55CCFBF1), Color(0x4434D399), Color(0x33A7F3D0)),
    accentColor = Color(0xFF5EEAD4),
    isGoldChip = true,
  ),
  OBSIDIAN_GOLD(
    label = "Obsidian Gold",
    gradientColors = listOf(Color(0xFF09090B), Color(0xFF1E293B), Color(0xFF78350F)),
    sheenColors = listOf(Color(0x66FDE68A), Color(0x44F59E0B), Color(0x33FFFFFF)),
    accentColor = Color(0xFFFBBF24),
    isGoldChip = true,
  ),
  ROYAL_AMETHYST(
    label = "Royal Amethyst",
    gradientColors = listOf(Color(0xFF311042), Color(0xFF7C3AED), Color(0xFFEC4899)),
    sheenColors = listOf(Color(0x55F5D0FE), Color(0x44C084FC), Color(0x44F9A8D4)),
    accentColor = Color(0xFFE879F9),
    isGoldChip = false,
  ),
  CRIMSON_RUBY(
    label = "Crimson Ruby",
    gradientColors = listOf(Color(0xFF450A0A), Color(0xFFBE123C), Color(0xFFFB7185)),
    sheenColors = listOf(Color(0x55FFE4E6), Color(0x44FDA4AF), Color(0x33FBBF24)),
    accentColor = Color(0xFFFDA4AF),
    isGoldChip = true,
  ),
  SAPPHIRE_WAVE(
    label = "Sapphire Wave",
    gradientColors = listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFF06B6D4)),
    sheenColors = listOf(Color(0x55BAE6FD), Color(0x4438BDF8), Color(0x33FFFFFF)),
    accentColor = Color(0xFF38BDF8),
    isGoldChip = false,
  ),
  ROSE_TITANIUM(
    label = "Rose Titanium",
    gradientColors = listOf(Color(0xFF831843), Color(0xFFDB2777), Color(0xFF8B5CF6)),
    sheenColors = listOf(Color(0x66FCE7F3), Color(0x44F472B6), Color(0x44C4B5FD)),
    accentColor = Color(0xFFF9A8D4),
    isGoldChip = false,
  ),
}

enum class CardCategory(val label: String) {
  PERSONAL("Personal"),
  SHOPPING("Shopping"),
  SUBSCRIPTIONS("Subscriptions"),
  TRAVEL("Travel"),
  BUSINESS("Business"),
}

enum class ExpiryStatus {
  HEALTHY,
  EXPIRING_SOON,
  EXPIRED,
}
