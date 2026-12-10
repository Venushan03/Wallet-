package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.reminders.ExpiryCalculator
import com.example.ui.components.VirtualCard3D
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
  card: VirtualCard?,
  payments: List<PaymentRecord>,
  isRevealed: Boolean,
  expiryLeadDays: Int,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDeleteConfirmed: () -> Unit,
  onToggleReveal: () -> Unit,
  onCopyNumber: (VirtualCard) -> Unit,
  onCopyCvv: (VirtualCard) -> Unit,
  onToggleFreeze: (VirtualCard) -> Unit,
  onTogglePin: (VirtualCard) -> Unit,
  onToggleReminder: (VirtualCard) -> Unit,
  onPayWithCard: (VirtualCard) -> Unit,
) {
  var isFlipped by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = card?.nickname ?: "Card Details",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (card != null) {
            IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
              Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit Card")
            }
            IconButton(
              onClick = { showDeleteDialog = true },
              modifier = Modifier.testTag("detail_delete_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Remove Card",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    if (card == null) {
      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text("Card no longer exists in vault.")
      }
      return@Scaffold
    }

    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp),
    ) {
      VirtualCard3D(
        card = card,
        isRevealed = isRevealed,
        isFlipped = isFlipped,
        expiryLeadDays = expiryLeadDays,
        onFlipToggle = { isFlipped = !isFlipped },
      )

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onToggleReveal,
          modifier = Modifier.weight(1f).height(48.dp).testTag("detail_reveal_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isRevealed) "Hide Details" else "Reveal Details")
        }

        Button(
          onClick = { onPayWithCard(card) },
          modifier = Modifier.weight(1f).height(48.dp).testTag("detail_pay_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Payment,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Secure Pay")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Encrypted Card Credentials Panel
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("Card Number", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = if (isRevealed) card.formattedFullNumber else card.maskedNumber,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
              )
            }
            IconButton(onClick = { onCopyNumber(card) }) {
              Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "Copy card number")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("Expiry & Status", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "${card.formattedExpiry} • ${ExpiryCalculator.formatRemainingLabel(card.expiryMonth, card.expiryYear)}",
                fontFamily = JetBrainsMonoFamily,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Column(horizontalAlignment = Alignment.End) {
                Text("CVV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  text = if (isRevealed) card.cvv else "•••",
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                )
              }
              IconButton(onClick = { onCopyCvv(card) }) {
                Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "Copy CVV")
              }
            }
          }
        }
      }

      if (card.spendingLimit > 0.0) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Virtual Spending Limit", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "${CurrencyFormatter.formatLkr(card.spentAmount)} / ${CurrencyFormatter.formatLkr(card.spendingLimit)}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { card.spendProgress },
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
              color = card.style.accentColor,
              trackColor = MaterialTheme.colorScheme.surface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Remaining balance: ${CurrencyFormatter.formatLkr(card.remainingLimit)}",
              style = MaterialTheme.typography.bodySmall,
              color = VaultEmerald,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Card Security Toggles
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(imageVector = Icons.Rounded.PushPin, contentDescription = null, tint = ElectricCyan)
              Column {
                Text("Pin Card to First Slot", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Last pinned card appears first at the top of your wallet",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = card.isPinned,
              onCheckedChange = { onTogglePin(card) },
              modifier = Modifier.testTag("detail_pin_switch"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(imageVector = Icons.Rounded.AcUnit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column {
                Text("Freeze Virtual Card", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Block all offline payment authorizations",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = card.isFrozen,
              onCheckedChange = { onToggleFreeze(card) },
              modifier = Modifier.testTag("detail_freeze_switch"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(imageVector = Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
              Column {
                Text("Expiry Date Reminder", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Notify before ${card.formattedExpiry} expires",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = card.reminderEnabled,
              onCheckedChange = { onToggleReminder(card) },
              modifier = Modifier.testTag("detail_reminder_switch"),
            )
          }
        }
      }

      if (card.notes.isNotBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Encrypted Private Note", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(card.notes, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
      Text("Recent Payments on This Card", style = MaterialTheme.typography.titleSmall)
      Spacer(modifier = Modifier.height(8.dp))
      if (payments.isEmpty()) {
        Text(
          text = "No payments recorded on this card yet.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          payments.forEach { payment ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(payment.merchantName, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = "${payment.paymentChannel} • ${dateFmt.format(Date(payment.timestamp))} • ${payment.tokenPreview}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = CurrencyFormatter.formatLkr(payment.amount),
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
      OutlinedButton(
        onClick = { showDeleteDialog = true },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("detail_remove_card_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Remove Card from Vault")
      }
      Spacer(modifier = Modifier.height(32.dp))
    }
  }

  if (showDeleteDialog && card != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Remove Virtual Card?") },
      text = {
        Text("This permanently removes \"${card.nickname}\" (••${card.last4}) and its local payment receipts from your offline vault.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            onDeleteConfirmed()
          },
          modifier = Modifier.testTag("confirm_delete_card_button"),
        ) {
          Text("Remove", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}
