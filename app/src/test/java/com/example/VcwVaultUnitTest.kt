package com.example

import com.example.data.model.CardCategory
import com.example.data.model.CardNetwork
import com.example.data.model.CardStyle
import com.example.data.model.ExpiryStatus
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.data.repository.CardRepository
import com.example.nfc.NfcTapSessionManager
import com.example.reminders.ExpiryCalculator
import com.example.util.CurrencyFormatter
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VcwVaultUnitTest {

  @Test
  fun `generated virtual card numbers pass Luhn validation and network detection`() {
    listOf(CardNetwork.VISA, CardNetwork.MASTERCARD, CardNetwork.AMEX, CardNetwork.RUPAY).forEach { net ->
      val num = CardRepository.generateVirtualCardNumber(net)
      assertTrue("Expected valid Luhn for $net ($num)", VirtualCard.isValidLuhn(num))
      assertEquals(net, CardNetwork.detect(num))
    }
  }

  @Test
  fun `expiry calculator classifies expired, expiring soon, and healthy cards`() {
    val now = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 9, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val expiredCard =
      VirtualCard(
        nickname = "Old Card",
        holderName = "TEST USER",
        cardNumber = "4111111111111111",
        expiryMonth = 11,
        expiryYear = 2026,
        cvv = "123",
        network = CardNetwork.VISA,
        style = CardStyle.AURORA_PRISM,
        category = CardCategory.PERSONAL,
        spendingLimit = 1000.0,
        spentAmount = 0.0,
        isFrozen = false,
        reminderEnabled = true,
      )
    assertEquals(ExpiryStatus.EXPIRED, ExpiryCalculator.statusForCard(expiredCard, 30, now))

    val soonCard = expiredCard.copy(expiryMonth = 12, expiryYear = 2026)
    assertEquals(ExpiryStatus.EXPIRING_SOON, ExpiryCalculator.statusForCard(soonCard, 30, now))

    val healthyCard = expiredCard.copy(expiryMonth = 6, expiryYear = 2028)
    assertEquals(ExpiryStatus.HEALTHY, ExpiryCalculator.statusForCard(healthyCard, 30, now))
  }

  @Test
  fun `nfc tap session manager arms single use token and disarms cleanly`() {
    val card =
      VirtualCard(
        id = 7L,
        nickname = "NFC Test Card",
        holderName = "TEST USER",
        cardNumber = "4111111111114829",
        expiryMonth = 6,
        expiryYear = 2029,
        cvv = "321",
        network = CardNetwork.VISA,
        style = CardStyle.AURORA_PRISM,
        category = CardCategory.PERSONAL,
        spendingLimit = 1000.0,
        spentAmount = 0.0,
        isFrozen = false,
        reminderEnabled = true,
      )
    val session = NfcTapSessionManager.armCard(card, durationSeconds = 30)
    assertTrue(session.singleUseToken.startsWith("VCW-NFC-4829-"))
    assertNotNull(NfcTapSessionManager.getValidArmedSession())

    NfcTapSessionManager.recordTerminalTap()
    assertEquals(1, NfcTapSessionManager.getValidArmedSession()?.tapDetectedCount)

    NfcTapSessionManager.disarm()
    assertNull(NfcTapSessionManager.getValidArmedSession())
  }

  @Test
  fun `currency formatter renders Sri Lankan Rupees with Rs prefix`() {
    assertEquals("Rs. 0.00", CurrencyFormatter.formatLkr(0.0))
    assertEquals("Rs. 1,250.50", CurrencyFormatter.formatLkr(1250.5))
    assertEquals("Rs. 25,000.00", CurrencyFormatter.formatLkr(25000.0))
  }

  @Test
  fun `pinned cards sort first with most recently pinned card at top`() {
    val base =
      VirtualCard(
        nickname = "Card",
        holderName = "USER",
        cardNumber = "4111111111111111",
        expiryMonth = 12,
        expiryYear = 2029,
        cvv = "123",
        network = CardNetwork.VISA,
        style = CardStyle.AURORA_PRISM,
        category = CardCategory.PERSONAL,
        spendingLimit = 10000.0,
        spentAmount = 0.0,
        isFrozen = false,
        reminderEnabled = true,
      )
    val firstUnpinned = base.copy(id = 1L, createdAt = 100L, pinnedAt = 0L)
    val olderPin = base.copy(id = 2L, createdAt = 200L, pinnedAt = 500L)
    val latestPin = base.copy(id = 3L, createdAt = 300L, pinnedAt = 900L)

    assertFalse(firstUnpinned.isPinned)
    assertTrue(latestPin.isPinned)

    val sorted =
      listOf(firstUnpinned, olderPin, latestPin).sortedWith(
        compareBy<VirtualCard> { if (it.pinnedAt > 0L) 0 else 1 }
          .thenByDescending { it.pinnedAt }
          .thenBy { it.createdAt }
      )
    assertEquals(listOf(3L, 2L, 1L), sorted.map { it.id })
  }

  @Test
  fun `payment record defaults channel and preserves NFC payment channel`() {
    val nfcPayment =
      PaymentRecord(
        cardId = 1L,
        cardNickname = "Daily",
        cardLast4 = "4829",
        merchantName = "Colombo Mart",
        amount = 1850.0,
        category = "Contactless NFC",
        tokenPreview = "VCW-NFC-4829-ABC123",
        authMethod = "Biometric NFC",
        paymentChannel = "NFC Tap-to-Pay",
      )
    assertEquals("NFC Tap-to-Pay", nfcPayment.paymentChannel)
  }
}
