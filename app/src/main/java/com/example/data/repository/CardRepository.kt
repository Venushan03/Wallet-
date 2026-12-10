package com.example.data.repository

import com.example.data.local.CardEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.VaultDao
import com.example.data.model.CardCategory
import com.example.data.model.CardNetwork
import com.example.data.model.CardStyle
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.data.security.VaultCrypto
import com.example.reminders.ExpiryCalculator
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CardRepository(private val dao: VaultDao) {
  val allCards: Flow<List<VirtualCard>> =
    dao.observeAllCards().map { list -> list.map { it.toDomain() } }

  val allPayments: Flow<List<PaymentRecord>> =
    dao.observeAllPayments().map { list -> list.map { it.toDomain() } }

  fun observeCard(cardId: Long): Flow<VirtualCard?> =
    dao.observeCardById(cardId).map { it?.toDomain() }

  fun observePaymentsForCard(cardId: Long): Flow<List<PaymentRecord>> =
    dao.observePaymentsForCard(cardId).map { list -> list.map { it.toDomain() } }

  suspend fun getAllCardsOnce(): List<VirtualCard> =
    dao.getAllCardsOnce().map { it.toDomain() }

  suspend fun addCard(card: VirtualCard): Long {
    return dao.insertCard(card.toEntity())
  }

  suspend fun updateCard(card: VirtualCard) {
    dao.updateCard(card.toEntity())
  }

  suspend fun deleteCard(cardId: Long) {
    dao.deletePaymentsForCard(cardId)
    dao.deleteCardById(cardId)
  }

  suspend fun setCardFrozen(cardId: Long, frozen: Boolean) {
    dao.setCardFrozen(cardId, frozen)
  }

  suspend fun setCardReminderEnabled(cardId: Long, enabled: Boolean) {
    dao.setReminderEnabled(cardId, enabled)
  }

  suspend fun setCardPinned(cardId: Long, pinned: Boolean) {
    dao.setCardPinnedAt(cardId, if (pinned) System.currentTimeMillis() else 0L)
  }

  suspend fun authorizeOfflinePayment(
    card: VirtualCard,
    merchantName: String,
    amount: Double,
    category: String,
    authMethod: String,
    paymentChannel: String = "Virtual Card Pay",
  ): Result<PaymentRecord> {
    if (card.isFrozen) {
      return Result.failure(IllegalStateException("Card is frozen. Unfreeze it before paying."))
    }
    if (ExpiryCalculator.daysUntilExpiry(card.expiryMonth, card.expiryYear) < 0) {
      return Result.failure(IllegalStateException("Card is expired. Update expiry or use another card."))
    }
    if (amount <= 0.0) {
      return Result.failure(IllegalArgumentException("Enter a valid payment amount."))
    }
    if (card.spendingLimit > 0.0 && card.spentAmount + amount > card.spendingLimit) {
      return Result.failure(IllegalStateException("Amount exceeds remaining card spending limit."))
    }

    val token =
      if (paymentChannel.startsWith("NFC")) generateNfcToken(card.last4)
      else generateOfflineToken(card.last4)
    val entity =
      PaymentEntity(
        cardId = card.id,
        cardNickname = card.nickname,
        cardLast4 = card.last4,
        merchantName = merchantName.trim(),
        amount = amount,
        category = category,
        authMethod = authMethod,
        paymentChannel = paymentChannel,
        tokenPreview = token,
        timestamp = System.currentTimeMillis(),
      )
    val id = dao.insertPayment(entity)
    dao.addCardSpend(card.id, amount)
    return Result.success(entity.copy(id = id).toDomain())
  }

  private fun generateOfflineToken(last4: String): String {
    val random = SecureRandom()
    val hex = (1..6).joinToString("") { "%X".format(random.nextInt(16)) }
    return "VCW-$last4-$hex"
  }

  private fun generateNfcToken(last4: String): String {
    val random = SecureRandom()
    val hex = (1..6).joinToString("") { "%X".format(random.nextInt(16)) }
    return "VCW-NFC-$last4-$hex"
  }

  companion object {
    fun generateVirtualCardNumber(network: CardNetwork = CardNetwork.VISA): String {
      val random = SecureRandom()
      val prefix =
        when (network) {
          CardNetwork.VISA -> "4" + (1..3).joinToString("") { random.nextInt(10).toString() }
          CardNetwork.MASTERCARD -> "5" + (1 + random.nextInt(5)).toString() + (1..2).joinToString("") { random.nextInt(10).toString() }
          CardNetwork.AMEX -> if (random.nextBoolean()) "34" else "37"
          CardNetwork.RUPAY -> "6074"
          CardNetwork.DISCOVER -> "6011"
          CardNetwork.VIRTUAL -> "4859"
        }
      val totalLength = if (network == CardNetwork.AMEX) 15 else 16
      val body = StringBuilder(prefix)
      while (body.length < totalLength - 1) {
        body.append(random.nextInt(10))
      }
      val checkDigit = computeLuhnCheckDigit(body.toString())
      body.append(checkDigit)
      return body.toString()
    }

    private fun computeLuhnCheckDigit(partial: String): Int {
      var sum = 0
      var alternate = true
      for (i in partial.length - 1 downTo 0) {
        var n = partial[i] - '0'
        if (alternate) {
          n *= 2
          if (n > 9) n -= 9
        }
        sum += n
        alternate = !alternate
      }
      return (10 - (sum % 10)) % 10
    }
  }
}

private fun CardEntity.toDomain(): VirtualCard {
  val network = CardNetwork.entries.firstOrNull { it.name == networkName } ?: CardNetwork.VIRTUAL
  val style = CardStyle.entries.firstOrNull { it.name == styleName } ?: CardStyle.AURORA_PRISM
  val category = CardCategory.entries.firstOrNull { it.name == categoryName } ?: CardCategory.PERSONAL
  return VirtualCard(
    id = id,
    nickname = nickname,
    holderName = holderName,
    cardNumber = VaultCrypto.decrypt(encryptedNumber),
    expiryMonth = expiryMonth,
    expiryYear = expiryYear,
    cvv = VaultCrypto.decrypt(encryptedCvv),
    network = network,
    style = style,
    category = category,
    spendingLimit = spendingLimit,
    spentAmount = spentAmount,
    isFrozen = isFrozen,
    reminderEnabled = reminderEnabled,
    notes = VaultCrypto.decrypt(encryptedNotes),
    pinnedAt = pinnedAt,
    createdAt = createdAt,
  )
}

private fun VirtualCard.toEntity(): CardEntity {
  return CardEntity(
    id = id,
    nickname = nickname.trim(),
    holderName = holderName.trim().uppercase(),
    encryptedNumber = VaultCrypto.encrypt(digitsOnly),
    expiryMonth = expiryMonth,
    expiryYear = expiryYear,
    encryptedCvv = VaultCrypto.encrypt(cvv.filter { it.isDigit() }),
    networkName = network.name,
    styleName = style.name,
    categoryName = category.name,
    spendingLimit = spendingLimit,
    spentAmount = spentAmount,
    isFrozen = isFrozen,
    reminderEnabled = reminderEnabled,
    encryptedNotes = VaultCrypto.encrypt(notes.trim()),
    pinnedAt = pinnedAt,
    createdAt = createdAt,
  )
}

private fun PaymentEntity.toDomain(): PaymentRecord {
  return PaymentRecord(
    id = id,
    cardId = cardId,
    cardNickname = cardNickname,
    cardLast4 = cardLast4,
    merchantName = merchantName,
    amount = amount,
    category = category,
    authMethod = authMethod,
    paymentChannel = paymentChannel,
    tokenPreview = tokenPreview,
    timestamp = timestamp,
  )
}
