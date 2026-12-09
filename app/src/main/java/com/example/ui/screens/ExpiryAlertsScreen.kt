package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultSettingsState
import com.example.data.model.ExpiryStatus
import com.example.data.model.VirtualCard
import com.example.reminders.ExpiryCalculator
import com.example.reminders.ExpiryNotificationHelper
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.ExpirySummary

@Composable
fun ExpiryAlertsScreen(
  expirySummary: ExpirySummary,
  settings: VaultSettingsState,
  onToggleGlobalReminders: (Boolean) -> Unit,
  onSelectLeadDays: (Int) -> Unit,
  onToggleCardReminder: (VirtualCard) -> Unit,
  onOpenCardDetail: (Long) -> Unit,
  onSendTestNotification: () -> Boolean,
  onShowFeedback: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hasNotifPermission by remember {
    mutableStateOf(ExpiryNotificationHelper.canPostNotifications(context))
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted
      if (granted) {
        onToggleGlobalReminders(true)
        onShowFeedback("Daily offline expiry reminders enabled.")
      } else {
        onShowFeedback("Notification permission denied. In-app expiry badges remain active.")
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
    contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column {
        Text(
          text = "Expiry Date Reminders",
          style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SpaceGroteskFamily),
        )
        Text(
          text = "Offline alert scheduler for expiring or expired virtual cards",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Status Counters Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SummaryStatBox(
          count = expirySummary.expiredCards.size,
          label = "Expired",
          color = CrimsonAlert,
          modifier = Modifier.weight(1f),
        )
        SummaryStatBox(
          count = expirySummary.expiringSoonCards.size,
          label = "Expiring Soon",
          color = WarmAmber,
          modifier = Modifier.weight(1f),
        )
        SummaryStatBox(
          count = expirySummary.healthyCards.size,
          label = "Healthy",
          color = VaultEmerald,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Reminder Schedule Configuration Card
    item {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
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
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text("Daily Offline Reminders", style = MaterialTheme.typography.titleSmall)
                Text(
                  text =
                    if (hasNotifPermission) "Checks card expiry dates locally every 24h"
                    else "Tap switch to allow offline alert notifications",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = settings.expiryRemindersEnabled,
              onCheckedChange = { enable ->
                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ExpiryNotificationHelper.canPostNotifications(context)) {
                  notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleGlobalReminders(enable)
                }
              },
              modifier = Modifier.testTag("switch_global_expiry_reminders"),
            )
          }

          Column {
            Text(
              text = "Remind Me Before Expiry",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(7, 14, 30, 60).forEach { days ->
                FilterChip(
                  selected = settings.expiryLeadDays == days,
                  onClick = { onSelectLeadDays(days) },
                  label = { Text("$days days") },
                  modifier = Modifier.testTag("lead_days_chip_$days"),
                )
              }
            }
          }

          OutlinedButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ExpiryNotificationHelper.canPostNotifications(context)) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                val posted = onSendTestNotification()
                onShowFeedback(
                  if (posted) "Expiry reminder notification sent."
                  else "Enable notifications in system settings to receive alerts."
                )
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_expiry_notification_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send Test Expiry Alert Now")
          }
        }
      }
    }

    if (expirySummary.expiredCards.isNotEmpty()) {
      item {
        Text(
          text = "Expired Cards (${expirySummary.expiredCards.size})",
          style = MaterialTheme.typography.titleSmall,
          color = CrimsonAlert,
        )
      }
      items(expirySummary.expiredCards, key = { "exp_${it.id}" }) { card ->
        ExpiryCardRow(
          card = card,
          status = ExpiryStatus.EXPIRED,
          onToggleReminder = { onToggleCardReminder(card) },
          onClick = { onOpenCardDetail(card.id) },
        )
      }
    }

    if (expirySummary.expiringSoonCards.isNotEmpty()) {
      item {
        Text(
          text = "Expiring Within ${settings.expiryLeadDays} Days (${expirySummary.expiringSoonCards.size})",
          style = MaterialTheme.typography.titleSmall,
          color = WarmAmber,
        )
      }
      items(expirySummary.expiringSoonCards, key = { "soon_${it.id}" }) { card ->
        ExpiryCardRow(
          card = card,
          status = ExpiryStatus.EXPIRING_SOON,
          onToggleReminder = { onToggleCardReminder(card) },
          onClick = { onOpenCardDetail(card.id) },
        )
      }
    }

    if (expirySummary.healthyCards.isNotEmpty()) {
      item {
        Text(
          text = "Healthy Cards (${expirySummary.healthyCards.size})",
          style = MaterialTheme.typography.titleSmall,
          color = VaultEmerald,
        )
      }
      items(expirySummary.healthyCards, key = { "ok_${it.id}" }) { card ->
        ExpiryCardRow(
          card = card,
          status = ExpiryStatus.HEALTHY,
          onToggleReminder = { onToggleCardReminder(card) },
          onClick = { onOpenCardDetail(card.id) },
        )
      }
    }

    if (
      expirySummary.expiredCards.isEmpty() &&
        expirySummary.expiringSoonCards.isEmpty() &&
        expirySummary.healthyCards.isEmpty()
    ) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = VaultEmerald,
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("No cards to monitor yet", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Every virtual card you add is automatically tracked by the offline expiry reminder engine.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryStatBox(
  count: Int,
  label: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
        color = color,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ExpiryCardRow(
  card: VirtualCard,
  status: ExpiryStatus,
  onToggleReminder: () -> Unit,
  onClick: () -> Unit,
) {
  val statusColor =
    when (status) {
      ExpiryStatus.EXPIRED -> CrimsonAlert
      ExpiryStatus.EXPIRING_SOON -> WarmAmber
      ExpiryStatus.HEALTHY -> VaultEmerald
    }
  val remainingText = ExpiryCalculator.formatRemainingLabel(card.expiryMonth, card.expiryYear)

  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(card.style.gradientColors)),
        contentAlignment = Alignment.Center,
      ) {
        if (status != ExpiryStatus.HEALTHY) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        } else {
          Text(
            text = card.last4.takeLast(2),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(card.nickname, style = MaterialTheme.typography.titleSmall)
        Text(
          text = "••${card.last4} • Exp ${card.formattedExpiry}",
          fontFamily = JetBrainsMonoFamily,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = remainingText,
          style = MaterialTheme.typography.labelMedium,
          color = statusColor,
        )
      }

      Switch(
        checked = card.reminderEnabled,
        onCheckedChange = { onToggleReminder() },
      )
    }
  }
}
