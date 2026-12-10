package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PaymentsScreen(
  cards: List<VirtualCard>,
  payments: List<PaymentRecord>,
  onStartPayment: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }
  var channelFilter by remember { mutableStateOf("All") }

  val filteredPayments =
    remember(payments, channelFilter) {
      when (channelFilter) {
        "NFC" -> payments.filter { it.paymentChannel.contains("NFC", ignoreCase = true) }
        "Virtual Card" -> payments.filter { !it.paymentChannel.contains("NFC", ignoreCase = true) }
        else -> payments
      }
    }

  val totalSpent = remember(filteredPayments) { filteredPayments.sumOf { it.amount } }
  val nfcCount = remember(payments) { payments.count { it.paymentChannel.contains("NFC", ignoreCase = true) } }

  Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = "Secure Payments",
      style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
    )
    Text(
      text = "Offline Rs. spending ledger • Virtual Card & NFC Tap-to-Pay",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(16.dp))

    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Text(
          text =
            when (channelFilter) {
              "NFC" -> "Total NFC Tap-to-Pay Spend"
              "Virtual Card" -> "Total Virtual Card Spend"
              else -> "Total Authorized Offline Spend"
            },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = CurrencyFormatter.formatLkr(totalSpent),
          style =
            MaterialTheme.typography.headlineLarge.copy(
              fontFamily = JetBrainsMonoFamily,
              color = ElectricCyan,
            ),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
          onClick = onStartPayment,
          enabled = cards.isNotEmpty(),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("payments_new_payment_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(imageVector = Icons.Rounded.Contactless, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (cards.isEmpty()) "Add a Card First to Pay" else "New Secure Payment (Rs.)",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = channelFilter == "All",
        onClick = { channelFilter = "All" },
        label = { Text("All (${payments.size})") },
      )
      FilterChip(
        selected = channelFilter == "NFC",
        onClick = { channelFilter = "NFC" },
        label = { Text("NFC Tap-to-Pay ($nfcCount)") },
      )
      FilterChip(
        selected = channelFilter == "Virtual Card",
        onClick = { channelFilter = "Virtual Card" },
        label = { Text("Virtual Card (${payments.size - nfcCount})") },
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text("Payment Receipts (${filteredPayments.size})", style = MaterialTheme.typography.titleSmall)
    Spacer(modifier = Modifier.height(8.dp))

    if (filteredPayments.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.ReceiptLong,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "No payments recorded in this filter",
          style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Pay via Virtual Card or NFC Tap-to-Pay to track receipts and see which payment method was used.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        items(filteredPayments, key = { it.id }) { payment ->
          val isNfc = payment.paymentChannel.contains("NFC", ignoreCase = true)
          val channelColor = if (isNfc) VaultEmerald else ElectricCyan

          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(payment.merchantName, style = MaterialTheme.typography.titleSmall)
                  Surface(
                    color = channelColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = if (isNfc) Icons.Rounded.Nfc else Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = channelColor,
                        modifier = Modifier.size(12.dp),
                      )
                      Text(
                        text = payment.paymentChannel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = channelColor,
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${payment.cardNickname} ••${payment.cardLast4} • ${payment.category}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${dateFmt.format(Date(payment.timestamp))} • ${payment.tokenPreview}",
                  style = MaterialTheme.typography.labelSmall,
                  color = VaultEmerald,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = CurrencyFormatter.formatLkr(payment.amount),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}
