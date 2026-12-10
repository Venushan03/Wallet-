package com.example.ui.screens

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.nfc.ArmedNfcSession
import com.example.nfc.NfcHardwareState
import com.example.nfc.NfcSoundFeedback
import com.example.nfc.NfcStatusManager
import com.example.reminders.ExpiryCalculator
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.util.CurrencyFormatter
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.delay

private data class ScannedNfcTagInfo(
  val uidHex: String,
  val techList: List<String>,
  val ndefText: String?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcCenterSheet(
  nfcState: NfcHardwareState,
  cards: List<VirtualCard>,
  initialCardId: Long?,
  armedSession: ArmedNfcSession?,
  onRequestArmCard: (VirtualCard) -> Unit,
  onCompleteNfcPayment: (
    card: VirtualCard,
    merchant: String,
    amount: Double,
    onResult: (Result<PaymentRecord>) -> Unit,
  ) -> Unit,
  onDisarm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? Activity
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tap to Pay (HCE), 1 = Read NFC Tag
  var scannedTag by remember { mutableStateOf<ScannedNfcTagInfo?>(null) }
  var completedNfcReceipt by remember { mutableStateOf<PaymentRecord?>(null) }
  var nfcError by remember { mutableStateOf<String?>(null) }

  val eligibleCards =
    remember(cards) {
      cards.filter {
        !it.isFrozen && ExpiryCalculator.daysUntilExpiry(it.expiryMonth, it.expiryYear) >= 0
      }
    }
  var selectedCardId by remember(initialCardId, eligibleCards) {
    mutableStateOf(
      eligibleCards.firstOrNull { it.id == initialCardId }?.id
        ?: eligibleCards.firstOrNull()?.id
    )
  }
  val selectedCard = eligibleCards.firstOrNull { it.id == selectedCardId }

  var remainingSec by remember(armedSession) {
    mutableIntStateOf(
      if (armedSession == null) 0
      else ((armedSession.expiresAtMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
    )
  }

  LaunchedEffect(armedSession) {
    if (armedSession != null) {
      while (true) {
        val left = ((armedSession.expiresAtMillis - System.currentTimeMillis()) / 1000L).toInt()
        if (left <= 0) {
          remainingSec = 0
          break
        }
        remainingSec = left
        delay(500L)
      }
    }
  }

  // Enable NFC Reader Mode when "Scan NFC Tag" tab is active and NFC is ON
  DisposableEffect(selectedTab, nfcState, activity) {
    val adapter = if (nfcState == NfcHardwareState.ON && activity != null) {
      NfcAdapter.getDefaultAdapter(activity)
    } else null

    if (selectedTab == 1 && adapter != null && activity != null) {
      val flags =
        NfcAdapter.FLAG_READER_NFC_A or
          NfcAdapter.FLAG_READER_NFC_B or
          NfcAdapter.FLAG_READER_NFC_F or
          NfcAdapter.FLAG_READER_NFC_V
      adapter.enableReaderMode(
        activity,
        { tag: Tag ->
          val uidHex = tag.id.joinToString(":") { "%02X".format(it) }
          val techs = tag.techList.map { it.substringAfterLast('.') }
          val ndefText =
            try {
              val ndef = Ndef.get(tag)
              ndef?.connect()
              val msg = ndef?.ndefMessage
              ndef?.close()
              msg?.records?.firstOrNull()?.payload?.let { payload ->
                if (payload.size > 3) {
                  val langLen = payload[0].toInt() and 0x3F
                  String(payload, 1 + langLen, payload.size - 1 - langLen, StandardCharsets.UTF_8)
                } else {
                  String(payload, StandardCharsets.UTF_8)
                }
              }
            } catch (_: Throwable) {
              null
            }
          scannedTag = ScannedNfcTagInfo(uidHex = uidHex, techList = techs, ndefText = ndefText)
        },
        flags,
        null,
      )
    }

    onDispose {
      if (adapter != null && activity != null) {
        try {
          adapter.disableReaderMode(activity)
        } catch (_: Throwable) {
        }
      }
    }
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 22.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      val isNfcOn = nfcState == NfcHardwareState.ON
      val statusColor = if (isNfcOn) VaultEmerald else CrimsonAlert

      // Live NFC Status Header Banner
      Surface(
        color = statusColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.Nfc,
              contentDescription = "NFC Status",
              tint = statusColor,
              modifier = Modifier.size(26.dp),
            )
            Column {
              Text(
                text =
                  when (nfcState) {
                    NfcHardwareState.ON -> "NFC is ON"
                    NfcHardwareState.OFF -> "NFC is OFF"
                    NfcHardwareState.UNSUPPORTED -> "NFC Not Available"
                  },
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                color = statusColor,
              )
              Text(
                text =
                  when (nfcState) {
                    NfcHardwareState.ON -> "Ready for offline Tap-to-Pay (HCE) & tag scan"
                    NfcHardwareState.OFF -> "Enable NFC to use contactless Tap-to-Pay"
                    NfcHardwareState.UNSUPPORTED -> "This device/emulator lacks NFC hardware"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (nfcState != NfcHardwareState.UNSUPPORTED) {
            OutlinedButton(
              onClick = { NfcStatusManager.openNfcSettings(context) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("open_nfc_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (isNfcOn) "Settings" else "Turn On")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        FilterChip(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          label = { Text("Tap to Pay (HCE)") },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          label = { Text("Scan NFC Tag") },
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (selectedTab == 0) {
        if (completedNfcReceipt != null) {
          val rec = completedNfcReceipt!!
          Surface(
            color = VaultEmerald.copy(alpha = 0.14f),
            shape = RoundedCornerShape(18.dp),
            modifier =
              Modifier.fillMaxWidth()
                .border(1.dp, VaultEmerald.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "NFC Payment Approved",
                tint = VaultEmerald,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text = "NFC Payment Approved",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                color = VaultEmerald,
              )
              Text(
                text = CurrencyFormatter.formatLkr(rec.amount),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
              )
              Text(
                text = "${rec.merchantName} • ${rec.cardNickname} (••${rec.cardLast4})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = rec.tokenPreview,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
              )
            }
          }
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = { completedNfcReceipt = null },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Start Another NFC Tap")
          }
        } else if (armedSession != null && remainingSec > 0) {
          val armedCard = cards.firstOrNull { it.id == armedSession.cardId }
          ArmedNfcWavesPanel(
            session = armedSession,
            armedCard = armedCard,
            remainingSec = remainingSec,
            nfcError = nfcError,
            onClearError = { nfcError = null },
            onCompleteNfcPayment = { card, merchant, amount ->
              onCompleteNfcPayment(card, merchant, amount) { res ->
                res
                  .onSuccess { record ->
                    nfcError = null
                    completedNfcReceipt = record
                  }
                  .onFailure { err ->
                    nfcError = err.message ?: "NFC payment denied."
                  }
              }
            },
            onDisarm = onDisarm,
          )
        } else {
          if (eligibleCards.isEmpty()) {
            Text(
              text = "Add an active (unfrozen, non-expired) card to arm NFC Tap-to-Pay.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          } else {
            Text(
              text = "Select Virtual Card for NFC Terminal",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              eligibleCards.forEach { card ->
                val selected = card.id == selectedCardId
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(14.dp))
                      .background(Brush.linearGradient(card.style.gradientColors))
                      .border(
                        width = if (selected) 2.5.dp else 0.dp,
                        color = if (selected) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(14.dp),
                      )
                      .clickable { selectedCardId = card.id }
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Column {
                    Text(card.nickname, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Text(
                      text = "••${card.last4}",
                      fontFamily = JetBrainsMonoFamily,
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.85f),
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
              onClick = { selectedCard?.let { onRequestArmCard(it) } },
              enabled = isNfcOn && selectedCard != null,
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("arm_nfc_tap_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Shield, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  if (isNfcOn) "Verify & Arm NFC Tap-to-Pay (30s)"
                  else "Turn On NFC First to Tap-to-Pay",
              )
            }
          }
        }
      } else {
        // NFC Tag Reader Tab
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.Contactless,
              contentDescription = null,
              tint = if (isNfcOn) ElectricCyan else CrimsonAlert,
              modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!isNfcOn) {
              Text(
                text = "NFC is currently OFF. Turn on NFC to scan contactless cards or NFC tags offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            } else if (scannedTag == null) {
              Text(
                text = "Hold an NFC Card or Tag Against Back of Phone",
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Reads Tag UID, contactless technologies, and NDEF records completely offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            } else {
              val tag = scannedTag!!
              Text("NFC Tag Detected", style = MaterialTheme.typography.titleMedium, color = VaultEmerald)
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "UID: ${tag.uidHex}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = "Tech: ${tag.techList.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!tag.ndefText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "NDEF: ${tag.ndefText}",
                  style = MaterialTheme.typography.bodySmall,
                  color = ElectricCyan,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { NfcSoundFeedback.playSuccessSound() },
          modifier = Modifier.weight(1f).height(42.dp).testTag("test_nfc_success_sound"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = null,
            tint = VaultEmerald,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Success Sound", style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
          onClick = { NfcSoundFeedback.playDeniedSound() },
          modifier = Modifier.weight(1f).height(42.dp).testTag("test_nfc_denied_sound"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = null,
            tint = CrimsonAlert,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Denied Sound", style = MaterialTheme.typography.labelSmall)
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text("Close")
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ArmedNfcWavesPanel(
  session: ArmedNfcSession,
  armedCard: VirtualCard?,
  remainingSec: Int,
  nfcError: String?,
  onClearError: () -> Unit,
  onCompleteNfcPayment: (card: VirtualCard, merchant: String, amount: Double) -> Unit,
  onDisarm: () -> Unit,
) {
  val infinite = rememberInfiniteTransition(label = "nfc_armed_wave")
  val wave by
    infinite.animateFloat(
      initialValue = 0.25f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
      label = "wave_alpha",
    )

  var merchantInput by remember { mutableStateOf("Contactless POS Terminal") }
  var amountInput by remember { mutableStateOf("") }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.size(110.dp)) {
        drawCircle(
          color = VaultEmerald.copy(alpha = (1f - wave) * 0.65f),
          radius = (size.minDimension / 2f) * wave,
          style = Stroke(width = 4f),
        )
        drawCircle(
          color = ElectricCyan.copy(alpha = (1f - wave) * 0.45f),
          radius = (size.minDimension / 2f) * ((wave + 0.5f) % 1f),
          style = Stroke(width = 3f),
        )
      }
      Surface(
        color = VaultEmerald.copy(alpha = 0.18f),
        shape = CircleShape,
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Contactless,
            contentDescription = "NFC Armed",
            tint = VaultEmerald,
            modifier = Modifier.size(34.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "NFC Armed • ${remainingSec}s remaining",
      style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
      color = VaultEmerald,
    )
    Text(
      text = "${session.cardNickname} (••${session.cardLast4})",
      style = MaterialTheme.typography.bodyMedium,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Token: ${session.singleUseToken}",
      fontFamily = JetBrainsMonoFamily,
      style = MaterialTheme.typography.labelSmall,
      color = ElectricCyan,
    )
    if (session.tapDetectedCount > 0) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Terminal APDU exchange completed (${session.tapDetectedCount}x)",
        style = MaterialTheme.typography.labelMedium,
        color = VaultEmerald,
      )
    }

    if (!nfcError.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(8.dp))
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = nfcError,
          modifier = Modifier.padding(10.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
          textAlign = TextAlign.Center,
        )
      }
    }

    if (armedCard != null) {
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = merchantInput,
        onValueChange = {
          merchantInput = it.take(36)
          onClearError()
        },
        label = { Text("NFC Terminal / Merchant") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("nfc_merchant_input"),
        shape = RoundedCornerShape(12.dp),
      )
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = amountInput,
        onValueChange = { raw ->
          val filtered = raw.filter { it.isDigit() || it == '.' }
          if (filtered.count { it == '.' } <= 1) {
            amountInput = filtered
            onClearError()
          }
        },
        label = { Text("NFC Payment Amount (Rs.)") },
        placeholder = { Text("1250.00") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
        modifier = Modifier.fillMaxWidth().testTag("nfc_amount_input"),
        shape = RoundedCornerShape(12.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Button(
        onClick = {
          val parsed = amountInput.toDoubleOrNull()
          if (parsed == null || parsed <= 0.0 || merchantInput.isBlank()) {
            NfcSoundFeedback.playDeniedSound()
          } else {
            onCompleteNfcPayment(armedCard, merchantInput, parsed)
          }
        },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("complete_nfc_payment_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Rounded.Nfc, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Confirm & Log NFC Payment (Rs.)")
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Button(
      onClick = onDisarm,
      colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
      modifier = Modifier.fillMaxWidth().height(46.dp).testTag("disarm_nfc_button"),
      shape = RoundedCornerShape(14.dp),
    ) {
      Text("Disarm NFC Session", fontWeight = FontWeight.Bold)
    }
  }
}
