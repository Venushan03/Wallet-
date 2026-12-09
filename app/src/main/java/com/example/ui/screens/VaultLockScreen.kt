package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.local.VaultSettingsState
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricHelper
import com.example.ui.components.PinDotsRow
import com.example.ui.components.PinKeypad
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VioletGlow

@Composable
fun VaultLockScreen(
  settings: VaultSettingsState,
  authError: String?,
  onBiometricSuccess: () -> Unit,
  onVerifyPin: (String) -> Boolean,
  onCreatePinAndUnlock: (String) -> Unit,
  onAuthError: (String?) -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val availability = remember(context) { BiometricHelper.checkAvailability(context) }
  val canUseBiometric = settings.biometricEnabled && availability == BiometricAvailability.AVAILABLE

  var showPinEntry by remember(settings.hasPin, canUseBiometric) {
    mutableStateOf(!canUseBiometric && settings.hasPin)
  }
  var showCreatePin by remember { mutableStateOf(false) }
  var pinBuffer by remember { mutableStateOf("") }
  var firstPinCandidate by remember { mutableStateOf<String?>(null) }
  var localError by remember { mutableStateOf<String?>(null) }

  val triggerBiometric = {
    if (activity != null && canUseBiometric) {
      BiometricHelper.authenticate(
        activity = activity,
        title = "Unlock Virtual Card Wallet",
        subtitle = "Authenticate to access your offline encrypted cards",
        onSuccess = onBiometricSuccess,
        onError = { msg ->
          if (msg.isNotEmpty()) onAuthError(msg)
        },
      )
    }
  }

  LaunchedEffect(canUseBiometric) {
    if (canUseBiometric) {
      triggerBiometric()
    }
  }

  val infinite = rememberInfiniteTransition(label = "lock_orb")
  val floatPhase by
    infinite.animateFloat(
      initialValue = -6f,
      targetValue = 6f,
      animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "float_tilt",
    )
  val pulseScale by
    infinite.animateFloat(
      initialValue = 0.96f,
      targetValue = 1.06f,
      animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "pulse_scale",
    )
  val density = LocalDensity.current.density

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.surface,
              MaterialTheme.colorScheme.background,
            )
          )
        )
        .systemBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle ambient aura
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(ElectricCyan.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.2f, size.height * 0.2f),
            radius = size.width * 0.65f,
          ),
        radius = size.width * 0.65f,
        center = Offset(size.width * 0.2f, size.height * 0.2f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(VioletGlow.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.78f),
            radius = size.width * 0.6f,
          ),
        radius = size.width * 0.6f,
        center = Offset(size.width * 0.85f, size.height * 0.78f),
      )
    }

    Column(
      modifier =
        Modifier.widthIn(max = 460.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Offline Guarantee Badge
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = VaultEmerald,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = stringResource(R.string.offline_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // 3D Floating Shield Emblem
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(118.dp).graphicsLayer {
            cameraDistance = 12f * density
            rotationY = floatPhase * 1.8f
            rotationX = floatPhase * 0.8f
            scaleX = pulseScale
            scaleY = pulseScale
          },
      ) {
        Box(
          modifier =
            Modifier.size(114.dp)
              .background(
                brush =
                  Brush.linearGradient(
                    listOf(
                      ElectricCyan.copy(alpha = 0.24f),
                      VioletGlow.copy(alpha = 0.22f),
                    )
                  ),
                shape = CircleShape,
              )
              .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(ElectricCyan, VioletGlow)),
                shape = CircleShape,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = "VCW Vault Shield",
            tint = ElectricCyan,
            modifier = Modifier.size(54.dp),
          )
          Text(
            text = "VCW",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = stringResource(R.string.app_full_name),
        style =
          MaterialTheme.typography.headlineLarge.copy(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
          ),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "VCW • Hardware-Encrypted Offline Vault",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(26.dp))

      if (showPinEntry || showCreatePin) {
        val heading =
          when {
            showCreatePin && firstPinCandidate == null -> "Create a 4-Digit Vault PIN"
            showCreatePin && firstPinCandidate != null -> "Confirm Your 4-Digit PIN"
            else -> "Enter Vault PIN"
          }
        Text(
          text = heading,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(14.dp))
        PinDotsRow(length = pinBuffer.length)

        val displayErr = localError ?: authError
        if (!displayErr.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = displayErr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
          )
        }

        Spacer(modifier = Modifier.height(18.dp))
        PinKeypad(
          onDigit = { digit ->
            if (pinBuffer.length < 4) {
              localError = null
              onAuthError(null)
              val next = pinBuffer + digit
              pinBuffer = next
              if (next.length == 4) {
                if (showCreatePin) {
                  val first = firstPinCandidate
                  if (first == null) {
                    firstPinCandidate = next
                    pinBuffer = ""
                  } else if (first == next) {
                    onCreatePinAndUnlock(next)
                  } else {
                    localError = "PINs did not match. Start again."
                    firstPinCandidate = null
                    pinBuffer = ""
                  }
                } else {
                  if (!onVerifyPin(next)) {
                    pinBuffer = ""
                  }
                }
              }
            }
          },
          onBackspace = {
            if (pinBuffer.isNotEmpty()) {
              pinBuffer = pinBuffer.dropLast(1)
              localError = null
            }
          },
        )

        Spacer(modifier = Modifier.height(16.dp))
        if (canUseBiometric) {
          TextButton(
            onClick = {
              showPinEntry = false
              showCreatePin = false
              triggerBiometric()
            }
          ) {
            Icon(imageVector = Icons.Rounded.Fingerprint, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Use Biometric Unlock Instead")
          }
        } else if (showCreatePin) {
          TextButton(
            onClick = {
              showCreatePin = false
              firstPinCandidate = null
              pinBuffer = ""
            }
          ) {
            Text("Back")
          }
        }
      } else {
        if (authError != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
          ) {
            Text(
              text = authError,
              modifier = Modifier.padding(12.dp),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Center,
            )
          }
        }

        if (canUseBiometric) {
          Button(
            onClick = triggerBiometric,
            modifier =
              Modifier.fillMaxWidth()
                .height(54.dp)
                .testTag("unlock_biometric_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Fingerprint, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = stringResource(R.string.unlock_biometrics),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = ElectricCyan,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  if (availability == BiometricAvailability.NONE_ENROLLED) {
                    "No fingerprint or screen lock is enrolled on this device yet."
                  } else {
                    "Biometric hardware is unavailable on this device."
                  },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Set an offline 4-digit Vault PIN or enter the wallet directly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (settings.hasPin) {
          OutlinedButton(
            onClick = {
              pinBuffer = ""
              showPinEntry = true
            },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_pin_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Pin, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.unlock_with_pin))
          }
        } else {
          Button(
            onClick = {
              pinBuffer = ""
              firstPinCandidate = null
              showCreatePin = true
            },
            colors =
              if (canUseBiometric) ButtonDefaults.outlinedButtonColors()
              else ButtonDefaults.buttonColors(),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("setup_pin_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Pin, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Set 4-Digit Vault PIN")
          }

          if (!canUseBiometric) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onBiometricSuccess,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("enter_vault_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Text("Open Virtual Card Wallet")
            }
          }
        }
      }
    }
  }
}
