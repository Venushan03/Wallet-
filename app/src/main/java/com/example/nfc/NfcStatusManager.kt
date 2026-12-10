package com.example.nfc

import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.provider.Settings

enum class NfcHardwareState {
  ON,
  OFF,
  UNSUPPORTED,
}

object NfcStatusManager {
  fun getState(context: Context): NfcHardwareState {
    val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcHardwareState.UNSUPPORTED
    return if (adapter.isEnabled) NfcHardwareState.ON else NfcHardwareState.OFF
  }

  fun openNfcSettings(context: Context) {
    val nfcIntent =
      Intent(Settings.ACTION_NFC_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val fallbackIntent =
      Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    try {
      context.startActivity(nfcIntent)
    } catch (_: Throwable) {
      try {
        context.startActivity(fallbackIntent)
      } catch (_: Throwable) {
        // Ignore if settings activity cannot be resolved
      }
    }
  }
}
