package com.example.data.security

import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

object PinHasher {
  fun generateSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashPin(pin: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val input = "$salt:$pin".toByteArray(StandardCharsets.UTF_8)
    val hashed = digest.digest(input)
    return Base64.encodeToString(hashed, Base64.NO_WRAP)
  }

  fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
    if (salt.isEmpty() || expectedHash.isEmpty()) return false
    val candidate = hashPin(pin, salt)
    return MessageDigest.isEqual(
      candidate.toByteArray(StandardCharsets.UTF_8),
      expectedHash.toByteArray(StandardCharsets.UTF_8),
    )
  }
}
