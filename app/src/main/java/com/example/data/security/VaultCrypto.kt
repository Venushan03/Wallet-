package com.example.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object VaultCrypto {
  private const val ANDROID_KEYSTORE = "AndroidKeyStore"
  private const val KEY_ALIAS = "vcw_offline_vault_aes_key_v1"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_TAG_LENGTH_BITS = 128
  private const val IV_SIZE_BYTES = 12
  private const val PREFIX_ENC = "v1:"

  private fun getOrCreateKey(): SecretKey? {
    return try {
      val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
      if (existingKey != null) {
        existingKey
      } else {
        val keyGenerator =
          KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec =
          KeyGenParameterSpec.Builder(
              KEY_ALIAS,
              KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        keyGenerator.generateKey()
      }
    } catch (_: Throwable) {
      null
    }
  }

  fun encrypt(plaintext: String): String {
    if (plaintext.isEmpty()) return ""
    val key = getOrCreateKey() ?: return PREFIX_ENC + encodePlainFallback(plaintext)
    return try {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      val cipherBytes = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
      val combined = ByteArray(iv.size + cipherBytes.size)
      System.arraycopy(iv, 0, combined, 0, iv.size)
      System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
      PREFIX_ENC + Base64.encodeToString(combined, Base64.NO_WRAP)
    } catch (_: Throwable) {
      PREFIX_ENC + encodePlainFallback(plaintext)
    }
  }

  fun decrypt(payload: String): String {
    if (payload.isEmpty()) return ""
    if (!payload.startsWith(PREFIX_ENC)) return payload
    val raw = payload.removePrefix(PREFIX_ENC)
    if (raw.startsWith("jvm:")) {
      return decodePlainFallback(raw)
    }
    val key = getOrCreateKey() ?: return ""
    return try {
      val combined = Base64.decode(raw, Base64.NO_WRAP)
      if (combined.size <= IV_SIZE_BYTES) return ""
      val iv = combined.copyOfRange(0, IV_SIZE_BYTES)
      val cipherBytes = combined.copyOfRange(IV_SIZE_BYTES, combined.size)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
      cipher.init(Cipher.DECRYPT_MODE, key, spec)
      String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
    } catch (_: Throwable) {
      ""
    }
  }

  private fun encodePlainFallback(text: String): String =
    "jvm:" + Base64.encodeToString(text.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

  private fun decodePlainFallback(encoded: String): String {
    return try {
      val bytes = Base64.decode(encoded.removePrefix("jvm:"), Base64.NO_WRAP)
      String(bytes, StandardCharsets.UTF_8)
    } catch (_: Throwable) {
      ""
    }
  }
}
