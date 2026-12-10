package com.example.nfc

import com.example.data.model.VirtualCard
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ArmedNfcSession(
  val cardId: Long,
  val cardNickname: String,
  val cardLast4: String,
  val singleUseToken: String,
  val expiresAtMillis: Long,
  val tapDetectedCount: Int = 0,
)

object NfcTapSessionManager {
  private val _armedSession = MutableStateFlow<ArmedNfcSession?>(null)
  val armedSession: StateFlow<ArmedNfcSession?> = _armedSession.asStateFlow()

  fun armCard(card: VirtualCard, durationSeconds: Int = 30): ArmedNfcSession {
    val random = SecureRandom()
    val hex = (1..8).joinToString("") { "%X".format(random.nextInt(16)) }
    val session =
      ArmedNfcSession(
        cardId = card.id,
        cardNickname = card.nickname,
        cardLast4 = card.last4,
        singleUseToken = "VCW-NFC-${card.last4}-$hex",
        expiresAtMillis = System.currentTimeMillis() + (durationSeconds * 1000L),
      )
    _armedSession.value = session
    return session
  }

  fun getValidArmedSession(): ArmedNfcSession? {
    val current = _armedSession.value ?: return null
    if (System.currentTimeMillis() > current.expiresAtMillis) {
      _armedSession.value = null
      return null
    }
    return current
  }

  fun recordTerminalTap() {
    val current = getValidArmedSession() ?: return
    _armedSession.value = current.copy(tapDetectedCount = current.tapDetectedCount + 1)
  }

  fun disarm() {
    _armedSession.value = null
  }
}
