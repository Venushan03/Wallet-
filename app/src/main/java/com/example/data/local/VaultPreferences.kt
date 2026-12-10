package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.security.PinHasher
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "vcw_vault_preferences")

data class VaultSettingsState(
  val biometricEnabled: Boolean = true,
  val hasPin: Boolean = false,
  val pinHash: String = "",
  val pinSalt: String = "",
  val requireAuthOnReveal: Boolean = true,
  val autoLockOnBackground: Boolean = true,
  val expiryRemindersEnabled: Boolean = true,
  val expiryLeadDays: Int = 30,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val clipboardClearSeconds: Int = 20,
  val failedPinAttempts: Int = 0,
  val pinLockoutUntilMillis: Long = 0L,
)

class VaultPreferences(private val context: Context) {
  private object Keys {
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
    val REQUIRE_AUTH_ON_REVEAL = booleanPreferencesKey("require_auth_on_reveal")
    val AUTO_LOCK_ON_BACKGROUND = booleanPreferencesKey("auto_lock_on_background")
    val EXPIRY_REMINDERS_ENABLED = booleanPreferencesKey("expiry_reminders_enabled")
    val EXPIRY_LEAD_DAYS = intPreferencesKey("expiry_lead_days")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val CLIPBOARD_CLEAR_SECONDS = intPreferencesKey("clipboard_clear_seconds")
    val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
    val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
  }

  val settingsFlow: Flow<VaultSettingsState> =
    context.vaultDataStore.data.map { prefs ->
      val pinHash = prefs[Keys.PIN_HASH].orEmpty()
      val pinSalt = prefs[Keys.PIN_SALT].orEmpty()
      val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
      val theme =
        ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
      VaultSettingsState(
        biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
        hasPin = pinHash.isNotEmpty() && pinSalt.isNotEmpty(),
        pinHash = pinHash,
        pinSalt = pinSalt,
        requireAuthOnReveal = prefs[Keys.REQUIRE_AUTH_ON_REVEAL] ?: true,
        autoLockOnBackground = prefs[Keys.AUTO_LOCK_ON_BACKGROUND] ?: true,
        expiryRemindersEnabled = prefs[Keys.EXPIRY_REMINDERS_ENABLED] ?: true,
        expiryLeadDays = prefs[Keys.EXPIRY_LEAD_DAYS] ?: 30,
        themeMode = theme,
        clipboardClearSeconds = prefs[Keys.CLIPBOARD_CLEAR_SECONDS] ?: 20,
        failedPinAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
        pinLockoutUntilMillis = prefs[Keys.PIN_LOCKOUT_UNTIL] ?: 0L,
      )
    }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setVaultPin(pin: String) {
    val salt = PinHasher.generateSalt()
    val hash = PinHasher.hashPin(pin, salt)
    context.vaultDataStore.edit { prefs ->
      prefs[Keys.PIN_SALT] = salt
      prefs[Keys.PIN_HASH] = hash
      prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      prefs[Keys.PIN_LOCKOUT_UNTIL] = 0L
    }
  }

  suspend fun clearVaultPin() {
    context.vaultDataStore.edit { prefs ->
      prefs.remove(Keys.PIN_SALT)
      prefs.remove(Keys.PIN_HASH)
      prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      prefs[Keys.PIN_LOCKOUT_UNTIL] = 0L
    }
  }

  suspend fun recordFailedPinAttempt(): Long {
    var lockoutUntil = 0L
    context.vaultDataStore.edit { prefs ->
      val attempts = (prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0) + 1
      if (attempts >= 5) {
        lockoutUntil = System.currentTimeMillis() + 30_000L
        prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
        prefs[Keys.PIN_LOCKOUT_UNTIL] = lockoutUntil
      } else {
        prefs[Keys.FAILED_PIN_ATTEMPTS] = attempts
      }
    }
    return lockoutUntil
  }

  suspend fun resetPinFailures() {
    context.vaultDataStore.edit { prefs ->
      prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      prefs[Keys.PIN_LOCKOUT_UNTIL] = 0L
    }
  }

  suspend fun setRequireAuthOnReveal(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.REQUIRE_AUTH_ON_REVEAL] = enabled }
  }

  suspend fun setAutoLockOnBackground(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.AUTO_LOCK_ON_BACKGROUND] = enabled }
  }

  suspend fun setExpiryRemindersEnabled(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.EXPIRY_REMINDERS_ENABLED] = enabled }
  }

  suspend fun setExpiryLeadDays(days: Int) {
    context.vaultDataStore.edit { it[Keys.EXPIRY_LEAD_DAYS] = days }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.vaultDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setClipboardClearSeconds(seconds: Int) {
    context.vaultDataStore.edit { it[Keys.CLIPBOARD_CLEAR_SECONDS] = seconds }
  }
}
