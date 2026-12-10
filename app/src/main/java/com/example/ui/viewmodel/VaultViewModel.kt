package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultPreferences
import com.example.data.local.VaultSettingsState
import com.example.data.model.CardCategory
import com.example.data.model.CardNetwork
import com.example.data.model.CardStyle
import com.example.data.model.ExpiryStatus
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.data.repository.CardRepository
import com.example.data.security.PinHasher
import com.example.nfc.ArmedNfcSession
import com.example.nfc.NfcSoundFeedback
import com.example.nfc.NfcTapSessionManager
import com.example.reminders.ExpiryCalculator
import com.example.reminders.ExpiryNotificationHelper
import com.example.reminders.ExpiryReminderWorker
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExpirySummary(
  val expiredCards: List<VirtualCard> = emptyList(),
  val expiringSoonCards: List<VirtualCard> = emptyList(),
  val healthyCards: List<VirtualCard> = emptyList(),
) {
  val alertCount: Int
    get() = expiredCards.size + expiringSoonCards.size
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val database = VaultDatabase.getInstance(appContext)
  private val repository = CardRepository(database.vaultDao())
  private val preferences = VaultPreferences(appContext)

  val cards: StateFlow<List<VirtualCard>> =
    repository.allCards.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val payments: StateFlow<List<PaymentRecord>> =
    repository.allPayments.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val settings: StateFlow<VaultSettingsState> =
    preferences.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = VaultSettingsState(),
    )

  val expirySummary: StateFlow<ExpirySummary> =
    combine(cards, settings) { cardList, prefs ->
        val expired = mutableListOf<VirtualCard>()
        val soon = mutableListOf<VirtualCard>()
        val healthy = mutableListOf<VirtualCard>()
        cardList.forEach { card ->
          when (ExpiryCalculator.statusForCard(card, prefs.expiryLeadDays)) {
            ExpiryStatus.EXPIRED -> expired.add(card)
            ExpiryStatus.EXPIRING_SOON -> soon.add(card)
            ExpiryStatus.HEALTHY -> healthy.add(card)
          }
        }
        ExpirySummary(
          expiredCards = expired,
          expiringSoonCards = soon,
          healthyCards = healthy,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpirySummary(),
      )

  val nfcArmedSession: StateFlow<ArmedNfcSession?> = NfcTapSessionManager.armedSession

  private val _isUnlocked = MutableStateFlow(false)
  val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

  private val _revealedCardIds = MutableStateFlow<Set<Long>>(emptySet())
  val revealedCardIds: StateFlow<Set<Long>> = _revealedCardIds.asStateFlow()

  private val _selectedCardIndex = MutableStateFlow(0)
  val selectedCardIndex: StateFlow<Int> = _selectedCardIndex.asStateFlow()

  private val _pendingScrollCardId = MutableStateFlow<Long?>(null)
  val pendingScrollCardId: StateFlow<Long?> = _pendingScrollCardId.asStateFlow()

  private val _mintCelebrationStyle = MutableStateFlow<CardStyle?>(null)
  val mintCelebrationStyle: StateFlow<CardStyle?> = _mintCelebrationStyle.asStateFlow()

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  private val revealTimers = mutableMapOf<Long, Job>()
  private var idleLockJob: Job? = null
  private var nfcTimeoutJob: Job? = null

  init {
    viewModelScope.launch {
      settings.collect { current ->
        if (current.expiryRemindersEnabled) {
          ExpiryReminderWorker.scheduleDaily(appContext)
        } else {
          ExpiryReminderWorker.cancel(appContext)
        }
      }
    }
  }

  fun observeCard(cardId: Long): Flow<VirtualCard?> = repository.observeCard(cardId)

  fun observePaymentsForCard(cardId: Long): Flow<List<PaymentRecord>> =
    repository.observePaymentsForCard(cardId)

  fun setSelectedCardIndex(index: Int) {
    _selectedCardIndex.value = index.coerceAtLeast(0)
  }

  fun clearPendingScrollCardId() {
    _pendingScrollCardId.value = null
  }

  fun unlockVault() {
    _authError.value = null
    _selectedCardIndex.value = 0 // Always start from first card on app open/unlock
    _isUnlocked.value = true
    viewModelScope.launch { preferences.resetPinFailures() }
    resetIdleAutoLock()
  }

  fun lockVault() {
    _isUnlocked.value = false
    idleLockJob?.cancel()
    hideAllCards()
    disarmNfcTap()
  }

  fun onUserInteraction() {
    if (_isUnlocked.value) {
      resetIdleAutoLock()
    }
  }

  private fun resetIdleAutoLock() {
    idleLockJob?.cancel()
    idleLockJob =
      viewModelScope.launch {
        delay(120_000L)
        lockVault()
      }
  }

  fun onAppBackgrounded() {
    disarmNfcTap()
    if (settings.value.autoLockOnBackground && _isUnlocked.value) {
      lockVault()
    }
  }

  fun verifyPinAndUnlock(pin: String): Boolean {
    val current = settings.value
    if (!current.hasPin) return false
    val remainingMillis = current.pinLockoutUntilMillis - System.currentTimeMillis()
    if (remainingMillis > 0L) {
      val sec = (remainingMillis / 1000L).coerceAtLeast(1L)
      _authError.value = "Too many wrong attempts. Wait ${sec}s before retrying."
      return false
    }
    val ok = PinHasher.verifyPin(pin, current.pinSalt, current.pinHash)
    if (ok) {
      unlockVault()
    } else {
      val nextAttempt = current.failedPinAttempts + 1
      val remainingTries = (5 - nextAttempt).coerceAtLeast(0)
      _authError.value =
        if (remainingTries == 0) {
          "Too many wrong attempts. Locked for 30s."
        } else {
          "Incorrect Vault PIN ($remainingTries attempts left)."
        }
      viewModelScope.launch { preferences.recordFailedPinAttempt() }
    }
    return ok
  }

  fun verifyPin(pin: String): Boolean {
    val current = settings.value
    if (!current.hasPin) return false
    val remainingMillis = current.pinLockoutUntilMillis - System.currentTimeMillis()
    if (remainingMillis > 0L) return false
    val ok = PinHasher.verifyPin(pin, current.pinSalt, current.pinHash)
    viewModelScope.launch {
      if (ok) preferences.resetPinFailures() else preferences.recordFailedPinAttempt()
    }
    return ok
  }

  fun setAuthError(message: String?) {
    _authError.value = message
  }

  fun revealCardTemporarily(cardId: Long) {
    _revealedCardIds.update { it + cardId }
    revealTimers[cardId]?.cancel()
    revealTimers[cardId] =
      viewModelScope.launch {
        delay(15_000L)
        _revealedCardIds.update { it - cardId }
      }
  }

  fun hideCard(cardId: Long) {
    revealTimers[cardId]?.cancel()
    _revealedCardIds.update { it - cardId }
  }

  private fun hideAllCards() {
    revealTimers.values.forEach { it.cancel() }
    revealTimers.clear()
    _revealedCardIds.value = emptySet()
  }

  fun armCardForNfcTap(card: VirtualCard) {
    if (card.isFrozen || ExpiryCalculator.daysUntilExpiry(card.expiryMonth, card.expiryYear) < 0) {
      NfcSoundFeedback.playDeniedSound()
      return
    }
    NfcTapSessionManager.armCard(card, durationSeconds = 30)
    nfcTimeoutJob?.cancel()
    nfcTimeoutJob =
      viewModelScope.launch {
        delay(30_000L)
        NfcTapSessionManager.disarm()
      }
  }

  fun disarmNfcTap() {
    nfcTimeoutJob?.cancel()
    NfcTapSessionManager.disarm()
  }

  fun saveCard(
    existingId: Long?,
    nickname: String,
    holderName: String,
    cardNumber: String,
    expiryMonth: Int,
    expiryYear: Int,
    cvv: String,
    network: CardNetwork,
    style: CardStyle,
    category: CardCategory,
    spendingLimit: Double,
    reminderEnabled: Boolean,
    notes: String,
    existingSpent: Double = 0.0,
    existingFrozen: Boolean = false,
    existingPinnedAt: Long = 0L,
    existingCreatedAt: Long = System.currentTimeMillis(),
    onSaved: (Long) -> Unit,
  ) {
    viewModelScope.launch {
      val card =
        VirtualCard(
          id = existingId ?: 0L,
          nickname = nickname.ifBlank { "${network.displayName} Virtual" },
          holderName = holderName.ifBlank { "CARD HOLDER" },
          cardNumber = cardNumber.filter { it.isDigit() },
          expiryMonth = expiryMonth,
          expiryYear = expiryYear,
          cvv = cvv.filter { it.isDigit() },
          network = network,
          style = style,
          category = category,
          spendingLimit = spendingLimit.coerceAtLeast(0.0),
          spentAmount = existingSpent,
          isFrozen = existingFrozen,
          reminderEnabled = reminderEnabled,
          notes = notes,
          pinnedAt = existingPinnedAt,
          createdAt = existingCreatedAt,
        )
      val savedId =
        if (existingId != null && existingId > 0L) {
          repository.updateCard(card)
          existingId
        } else {
          val newId = repository.addCard(card)
          _selectedCardIndex.value = cards.value.size
          _pendingScrollCardId.value = newId
          _mintCelebrationStyle.value = style
          newId
        }
      onSaved(savedId)
    }
  }

  fun dismissMintCelebration() {
    _mintCelebrationStyle.value = null
  }

  fun deleteCard(cardId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      hideCard(cardId)
      if (nfcArmedSession.value?.cardId == cardId) {
        disarmNfcTap()
      }
      repository.deleteCard(cardId)
      onDeleted()
    }
  }

  fun toggleCardFrozen(card: VirtualCard) {
    viewModelScope.launch {
      val nextFrozen = !card.isFrozen
      if (nextFrozen && nfcArmedSession.value?.cardId == card.id) {
        disarmNfcTap()
      }
      repository.setCardFrozen(card.id, nextFrozen)
    }
  }

  fun toggleCardPin(card: VirtualCard) {
    viewModelScope.launch {
      val willPin = !card.isPinned
      repository.setCardPinned(card.id, willPin)
      if (willPin) {
        _selectedCardIndex.value = 0
        _pendingScrollCardId.value = card.id
      }
    }
  }

  fun toggleCardReminder(card: VirtualCard) {
    viewModelScope.launch { repository.setCardReminderEnabled(card.id, !card.reminderEnabled) }
  }

  fun authorizePayment(
    card: VirtualCard,
    merchantName: String,
    amount: Double,
    category: String,
    authMethod: String,
    paymentChannel: String = "Virtual Card Pay",
    onResult: (Result<PaymentRecord>) -> Unit,
  ) {
    viewModelScope.launch {
      val result =
        repository.authorizeOfflinePayment(
          card = card,
          merchantName = merchantName,
          amount = amount,
          category = category,
          authMethod = authMethod,
          paymentChannel = paymentChannel,
        )
      result
        .onSuccess { NfcSoundFeedback.playSuccessSound() }
        .onFailure { NfcSoundFeedback.playDeniedSound() }
      onResult(result)
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setBiometricEnabled(enabled) }
  }

  fun setVaultPin(pin: String) {
    viewModelScope.launch { preferences.setVaultPin(pin) }
  }

  fun clearVaultPin() {
    viewModelScope.launch { preferences.clearVaultPin() }
  }

  fun setRequireAuthOnReveal(enabled: Boolean) {
    viewModelScope.launch { preferences.setRequireAuthOnReveal(enabled) }
  }

  fun setAutoLockOnBackground(enabled: Boolean) {
    viewModelScope.launch { preferences.setAutoLockOnBackground(enabled) }
  }

  fun setExpiryRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setExpiryRemindersEnabled(enabled)
      if (enabled) {
        ExpiryReminderWorker.scheduleDaily(appContext)
      } else {
        ExpiryReminderWorker.cancel(appContext)
      }
    }
  }

  fun setExpiryLeadDays(days: Int) {
    viewModelScope.launch { preferences.setExpiryLeadDays(days) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferences.setThemeMode(mode) }
  }

  fun setClipboardClearSeconds(seconds: Int) {
    viewModelScope.launch { preferences.setClipboardClearSeconds(seconds) }
  }

  fun triggerImmediateExpiryNotification(): Boolean {
    return ExpiryNotificationHelper.showExpiryAlert(
      context = appContext,
      cards = cards.value,
      leadDays = settings.value.expiryLeadDays,
      forceSummaryIfNone = true,
    )
  }
}
