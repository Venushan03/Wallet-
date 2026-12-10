package com.example.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import java.nio.charset.StandardCharsets

class VcwHostApduService : HostApduService() {

  override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
    if (commandApdu == null || commandApdu.size < 4) {
      NfcSoundFeedback.playDeniedSound()
      return SW_WRONG_LENGTH
    }

    val session = NfcTapSessionManager.getValidArmedSession()
    if (session == null) {
      NfcSoundFeedback.playDeniedSound()
      return SW_CONDITIONS_NOT_SATISFIED
    }

    // Respond only to SELECT AID commands when the user has explicitly armed a card
    val isSelectApdu =
      commandApdu[0] == 0x00.toByte() &&
        commandApdu[1] == 0xA4.toByte() &&
        commandApdu[2] == 0x04.toByte()

    return if (isSelectApdu) {
      NfcTapSessionManager.recordTerminalTap()
      NfcSoundFeedback.playSuccessSound()
      val payload = session.singleUseToken.toByteArray(StandardCharsets.UTF_8)
      payload + SW_OK
    } else {
      NfcSoundFeedback.playDeniedSound()
      SW_INS_NOT_SUPPORTED
    }
  }

  override fun onDeactivated(reason: Int) {
    // Link deactivated
  }

  companion object {
    private val SW_OK = byteArrayOf(0x90.toByte(), 0x00.toByte())
    private val SW_CONDITIONS_NOT_SATISFIED = byteArrayOf(0x69.toByte(), 0x85.toByte())
    private val SW_WRONG_LENGTH = byteArrayOf(0x67.toByte(), 0x00.toByte())
    private val SW_INS_NOT_SUPPORTED = byteArrayOf(0x6D.toByte(), 0x00.toByte())
  }
}
