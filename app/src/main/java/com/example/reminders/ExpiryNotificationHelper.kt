package com.example.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ExpiryStatus
import com.example.data.model.VirtualCard

object ExpiryNotificationHelper {
  const val CHANNEL_ID = "vcw_expiry_alerts"
  private const val NOTIFICATION_ID = 4102

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.expiry_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.expiry_channel_description)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun canPostNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun showExpiryAlert(
    context: Context,
    cards: List<VirtualCard>,
    leadDays: Int,
    forceSummaryIfNone: Boolean = false,
  ): Boolean {
    ensureChannel(context)
    if (!canPostNotifications(context)) return false

    val trackedCards = cards.filter { it.reminderEnabled }
    val expired = trackedCards.filter { ExpiryCalculator.statusForCard(it, leadDays) == ExpiryStatus.EXPIRED }
    val expiringSoon =
      trackedCards.filter { ExpiryCalculator.statusForCard(it, leadDays) == ExpiryStatus.EXPIRING_SOON }

    if (expired.isEmpty() && expiringSoon.isEmpty() && !forceSummaryIfNone) {
      return false
    }

    val title: String
    val body: String
    if (expired.isEmpty() && expiringSoon.isEmpty()) {
      title = "VCW • Card Expiry Check"
      body =
        if (trackedCards.isEmpty()) {
          "Offline expiry reminders are active. Add a card to monitor its expiry date."
        } else {
          "All ${trackedCards.size} monitored cards are healthy with >$leadDays days remaining."
        }
    } else {
      val totalAlerts = expired.size + expiringSoon.size
      title =
        if (expired.isNotEmpty()) {
          "VCW Alert: ${expired.size} Expired, ${expiringSoon.size} Expiring Soon"
        } else {
          "VCW Reminder: $totalAlerts Card(s) Expiring Within $leadDays Days"
        }
      val previewNames =
        (expired + expiringSoon).take(3).joinToString(", ") { card ->
          "${card.nickname} (••${card.last4}: ${ExpiryCalculator.formatRemainingLabel(card.expiryMonth, card.expiryYear)})"
        }
      body = previewNames
    }

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_tab", "expiry")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        101,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_vcw_notification)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    return true
  }
}
