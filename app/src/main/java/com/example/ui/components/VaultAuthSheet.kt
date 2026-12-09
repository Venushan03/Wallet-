package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.data.local.VaultSettingsState
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricHelper
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultAuthSheet(
  title: String,
  subtitle: String,
  settings: VaultSettingsState,
  onVerifyPin: (String) -> Boolean,
  onDismiss: () -> Unit,
  onAuthenticated: (authMethod: String) -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val availability = remember(context) { BiometricHelper.checkAvailability(context) }
  val canUseBiometric = settings.biometricEnabled && availability == BiometricAvailability.AVAILABLE

  var pinInput by remember { mutableStateOf("") }
  var pinError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(canUseBiometric) {
    if (canUseBiometric && activity != null) {
      BiometricHelper.authenticate(
        activity = activity,
        title = title,
        subtitle = subtitle,
        onSuccess = { onAuthenticated("Biometric") },
        onError = { msg ->
          if (msg.isNotEmpty()) pinError = msg
        },
      )
    }
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (canUseBiometric) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      if (canUseBiometric && activity != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = {
            BiometricHelper.authenticate(
              activity = activity,
              title = title,
              subtitle = subtitle,
              onSuccess = { onAuthenticated("Biometric") },
              onError = { msg -> if (msg.isNotEmpty()) pinError = msg },
            )
          },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sheet_biometric_button"),
        ) {
          Icon(imageVector = Icons.Rounded.Fingerprint, contentDescription = null)
          Spacer(modifier = Modifier.size(8.dp))
          Text("Verify with Biometrics")
        }
      }

      if (settings.hasPin) {
        Spacer(modifier = Modifier.height(18.dp))
        Text(
          text = "Or enter your 4-digit Vault PIN",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        PinDotsRow(length = pinInput.length)
        if (pinError != null) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = pinError!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
        PinKeypad(
          onDigit = { digit ->
            if (pinInput.length < 4) {
              pinError = null
              val next = pinInput + digit
              pinInput = next
              if (next.length == 4) {
                if (onVerifyPin(next)) {
                  onAuthenticated("Vault PIN")
                } else {
                  pinError = "Incorrect PIN. Try again."
                  pinInput = ""
                }
              }
            }
          },
          onBackspace = {
            if (pinInput.isNotEmpty()) {
              pinInput = pinInput.dropLast(1)
              pinError = null
            }
          },
        )
      } else if (!canUseBiometric) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "No device biometric or Vault PIN is configured yet. Set a Vault PIN in Security settings for strict verification.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = { onAuthenticated("Local Confirmation") },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sheet_confirm_button"),
        ) {
          Text("Confirm Offline Action")
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text("Cancel")
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
fun PinDotsRow(length: Int, total: Int = 4) {
  Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    repeat(total) { idx ->
      val filled = idx < length
      Box(
        modifier =
          Modifier.size(16.dp)
            .clip(CircleShape)
            .background(
              if (filled) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
              width = 1.5.dp,
              color =
                if (filled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
              shape = CircleShape,
            )
      )
    }
  }
}

@Composable
fun PinKeypad(
  onDigit: (String) -> Unit,
  onBackspace: () -> Unit,
) {
  val rows =
    listOf(
      listOf("1", "2", "3"),
      listOf("4", "5", "6"),
      listOf("7", "8", "9"),
      listOf("", "0", "DEL"),
    )
  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    rows.forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        row.forEach { key ->
          when (key) {
            "" -> Spacer(modifier = Modifier.size(64.dp))
            "DEL" ->
              Box(
                modifier =
                  Modifier.size(64.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackspace)
                    .testTag("pin_key_backspace"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Backspace,
                  contentDescription = "Backspace",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            else ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
                modifier =
                  Modifier.size(64.dp)
                    .clip(CircleShape)
                    .clickable { onDigit(key) }
                    .testTag("pin_key_$key"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = key,
                    style =
                      MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                  )
                }
              }
          }
        }
      }
    }
  }
}
