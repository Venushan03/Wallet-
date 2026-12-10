package com.example

import com.example.data.model.CardCategory
import com.example.data.model.CardNetwork
import com.example.data.model.CardStyle
import com.example.data.model.ExpiryStatus
import com.example.data.model.VirtualCard
import com.example.data.repository.CardRepository
import com.example.nfc.NfcTapSessionManager
import com.example.reminders.ExpiryCalculator
import java.util.Calendar
import org.junit.Assert.assertEquals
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
}
