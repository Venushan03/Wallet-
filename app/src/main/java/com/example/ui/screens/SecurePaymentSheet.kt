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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.nfc.NfcSoundFeedback
import com.example.reminders.ExpiryCalculator
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurePaymentSheet(
  cards: List<VirtualCard>,
  initialCardId: Long?,
  onDismiss: () -> Unit,
  onRequestAuthorize: (
    card: VirtualCard,
    merchant: String,
    amount: Double,
    category: String,
    onAuthorizedResult: (Result<PaymentRecord>) -> Unit,
  ) -> Unit,
) {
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

  var merchant by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("Shopping") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var completedRecord by remember { mutableStateOf<PaymentRecord?>(null) }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (completedRecord != null) {
        PaymentSuccessView(
          record = completedRecord!!,
          onDone = onDismiss,
        )
      } else {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Contactless,
            contentDescription = null,
            tint = VaultEmerald,
            modifier = Modifier.size(26.dp),
          )
          Text(
            text = "Secure Offline Payment",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Generate an offline single-use payment token and record spend against your card limit.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (eligibleCards.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "No active cards available. Ensure you have an unfrozen, non-expired card in your vault.",
              modifier = Modifier.padding(16.dp),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Center,
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
          OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Close")
          }
        } else {
          // Select Active Card
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            eligibleCards.forEach { card ->
              val isSelected = card.id == selectedCardId
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(card.style.gradientColors))
                    .border(
                      width = if (isSelected) 2.5.dp else 0.dp,
                      color = if (isSelected) Color.White else Color.Transparent,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { selectedCardId = card.id }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
              ) {
                Column {
                  Text(
                    text = card.nickname,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                  )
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

          Spacer(modifier = Modifier.height(14.dp))

          if (errorMessage != null) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            ) {
              Text(
                text = errorMessage!!,
                modifier = Modifier.padding(10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }

          OutlinedTextField(
            value = merchant,
            onValueChange = {
              merchant = it.take(36)
              errorMessage = null
            },
            label = { Text("Merchant / Payee") },
            placeholder = { Text("e.g., Metro Coffee, Cloud Storage") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("payment_merchant_input"),
            shape = RoundedCornerShape(14.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
              val filtered = input.filter { it.isDigit() || it == '.' }
              if (filtered.count { it == '.' } <= 1) {
                amountText = filtered
                errorMessage = null
              }
            },
            label = { Text("Amount (Rs.)") },
            placeholder = { Text("1500.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
            modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
            shape = RoundedCornerShape(14.dp),
          )

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf("Shopping", "Dining", "Subscriptions", "Travel", "Bills").forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat) },
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              val card = selectedCard ?: return@Button
              val amount = amountText.toDoubleOrNull()
              when {
                merchant.isBlank() -> {
                  NfcSoundFeedback.playDeniedSound()
                  errorMessage = "Enter a merchant or description."
                }
                amount == null || amount <= 0.0 -> {
                  NfcSoundFeedback.playDeniedSound()
                  errorMessage = "Enter a valid positive amount in Rs."
                }
                else -> {
                  onRequestAuthorize(card, merchant, amount, selectedCategory) { result ->
                    result
                      .onSuccess { completedRecord = it }
                      .onFailure { errorMessage = it.message ?: "Payment failed." }
                  }
                }
              }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("authorize_payment_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Shield, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Authorize Offline Payment", style = MaterialTheme.typography.labelLarge)
          }

          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Cancel")
          }
        }
      }
      Spacer(modifier = Modifier.height(18.dp))
    }
  }
}

@Composable
private fun PaymentSuccessView(
  record: PaymentRecord,
  onDone: () -> Unit,
) {
  val infinite = rememberInfiniteTransition(label = "nfc_pulse")
  val pulse by
    infinite.animateFloat(
      initialValue = 0.2f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
      label = "nfc_ring",
    )

  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.size(110.dp)) {
        drawCircle(
          color = VaultEmerald.copy(alpha = (1f - pulse) * 0.6f),
          radius = (size.minDimension / 2f) * (0.5f + pulse * 0.5f),
          style = Stroke(width = 4f),
        )
      }
      Surface(
        color = VaultEmerald.copy(alpha = 0.16f),
        shape = CircleShape,
        modifier = Modifier.size(72.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Payment Authorized",
            tint = VaultEmerald,
            modifier = Modifier.size(44.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = "Offline Payment Authorized",
      style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = CurrencyFormatter.formatLkr(record.amount),
      style =
        MaterialTheme.typography.headlineLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          color = ElectricCyan,
        ),
    )
    Spacer(modifier = Modifier.height(12.dp))

    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ReceiptLine("Merchant", record.merchantName)
        ReceiptLine("Method", record.paymentChannel)
        ReceiptLine("Card", "${record.cardNickname} (••${record.cardLast4})")
        ReceiptLine("Single-Use Token", record.tokenPreview)
        ReceiptLine("Verified Via", record.authMethod)
      }
    }

    Spacer(modifier = Modifier.height(18.dp))
    Button(
      onClick = onDone,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("payment_done_button"),
      shape = RoundedCornerShape(14.dp),
    ) {
      Text("Done")
    }
  }
}

@Composable
private fun ReceiptLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily))
  }
}
