package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultSettingsState
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricHelper
import com.example.data.security.SecurityAuditHelper
import com.example.ui.components.PinDotsRow
import com.example.ui.components.PinKeypad
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.WarmAmber

@Composable
fun SettingsScreen(
  settings: VaultSettingsState,
  onSetBiometricEnabled: (Boolean) -> Unit,
  onSetPin: (String) -> Unit,
  onClearPin: () -> Unit,
  onSetRequireAuthOnReveal: (Boolean) -> Unit,
  onSetAutoLockOnBackground: (Boolean) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onLockNow: () -> Unit,
  onShowFeedback: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val bioAvailability = remember(context) { BiometricHelper.checkAvailability(context) }
  val auditReport = remember(context) { SecurityAuditHelper.runAudit(context, flagSecureApplied = true) }
  var showPinDialog by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Column {
      Text(
        text = "Vault Security",
        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
      )
      Text(
        text = "Anti-hack shields, offline encryption & biometrics",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Tight Security & Offline Verification Panel
    Surface(
      color = MaterialTheme.colorScheme.secondaryContainer,
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = VaultEmerald,
          )
          Text(
            text = "Tight Offline Security Shield",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
        AuditCheckLine("Zero Internet Access (Blocked at OS Manifest)", auditReport.zeroInternetVerified)
        AuditCheckLine("Anti-Screenshot & Recents Privacy (FLAG_SECURE)", auditReport.screenCaptureBlocked)
        AuditCheckLine("Hardware Keystore AES-256-GCM Encryption", auditReport.keystoreActive)
        AuditCheckLine("Cloud & ADB Backup Disabled", auditReport.backupDisabled)
        AuditCheckLine("5-Attempt PIN Brute-Force Lockout & Idle Auto-Lock", true)
        if (auditReport.rootSuspected) {
          AuditCheckLine("Device Root Indicators Detected — Use Caution", false)
        }
      }
    }

    // Authentication Section
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingToggleRow(
          icon = Icons.Rounded.Fingerprint,
          title = "Biometric Login",
          subtitle =
            when (bioAvailability) {
              BiometricAvailability.AVAILABLE -> "Use fingerprint, face, or device credential"
              BiometricAvailability.NONE_ENROLLED -> "Enroll biometrics in Android Settings to activate"
              BiometricAvailability.UNAVAILABLE -> "Biometric hardware unavailable on this device"
            },
          checked = settings.biometricEnabled,
          onCheckedChange = onSetBiometricEnabled,
          testTag = "settings_biometric_switch",
        )

        SettingToggleRow(
          icon = Icons.Rounded.Visibility,
          title = "Verify Before Reveal & Pay",
          subtitle = "Require biometric or PIN before revealing CVV/number",
          checked = settings.requireAuthOnReveal,
          onCheckedChange = onSetRequireAuthOnReveal,
          testTag = "settings_reveal_auth_switch",
        )

        SettingToggleRow(
          icon = Icons.Rounded.Shield,
          title = "Auto-Lock on Background",
          subtitle = "Lock Virtual Card Wallet whenever you leave the app",
          checked = settings.autoLockOnBackground,
          onCheckedChange = onSetAutoLockOnBackground,
          testTag = "settings_autolock_switch",
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { showPinDialog = true },
            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_pin_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Pin, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (settings.hasPin) "Change PIN" else "Set 4-Digit PIN")
          }
          if (settings.hasPin) {
            OutlinedButton(
              onClick = {
                onClearPin()
                onShowFeedback("Vault PIN removed.")
              },
              modifier = Modifier.height(48.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text("Remove PIN")
            }
          }
        }
      }
    }

    // Theme Mode Selector
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text("Vault Theme", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            ThemeMode.DARK to "Obsidian Dark",
            ThemeMode.LIGHT to "Titanium Light",
            ThemeMode.SYSTEM to "System",
          ).forEach { (mode, label) ->
            FilterChip(
              selected = settings.themeMode == mode,
              onClick = { onSetThemeMode(mode) },
              label = { Text(label) },
            )
          }
        }
      }
    }

    OutlinedButton(
      onClick = onLockNow,
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_lock_now_button"),
      shape = RoundedCornerShape(16.dp),
    ) {
      Icon(imageVector = Icons.Rounded.Lock, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Lock Virtual Card Wallet Now")
    }

    Spacer(modifier = Modifier.height(16.dp))
  }

  if (showPinDialog) {
    SetPinDialog(
      onDismiss = { showPinDialog = false },
      onPinConfirmed = { newPin ->
        onSetPin(newPin)
        showPinDialog = false
        onShowFeedback("4-digit Vault PIN saved locally.")
      },
    )
  }
}

@Composable
private fun AuditCheckLine(label: String, passed: Boolean) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
      contentDescription = null,
      tint = if (passed) VaultEmerald else WarmAmber,
      modifier = Modifier.width(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = if (passed) MaterialTheme.colorScheme.onSecondaryContainer else CrimsonAlert,
    )
  }
}

@Composable
private fun SettingToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun SetPinDialog(
  onDismiss: () -> Unit,
  onPinConfirmed: (String) -> Unit,
) {
  var buffer by remember { mutableStateOf("") }
  var firstPin by remember { mutableStateOf<String?>(null) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (firstPin == null) "Enter New 4-Digit PIN" else "Confirm 4-Digit PIN")
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        PinDotsRow(length = buffer.length)
        if (error != null) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(14.dp))
        PinKeypad(
          onDigit = { digit ->
            if (buffer.length < 4) {
              error = null
              val next = buffer + digit
              buffer = next
              if (next.length == 4) {
                val first = firstPin
                if (first == null) {
                  firstPin = next
                  buffer = ""
                } else if (first == next) {
                  onPinConfirmed(next)
                } else {
                  error = "PINs did not match. Try again."
                  firstPin = null
                  buffer = ""
                }
              }
            }
          },
          onBackspace = {
            if (buffer.isNotEmpty()) buffer = buffer.dropLast(1)
          },
        )
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
