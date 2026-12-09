package com.example.reminders

import com.example.data.model.ExpiryStatus
import com.example.data.model.VirtualCard
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ExpiryCalculator {
  fun daysUntilExpiry(
    expiryMonth: Int,
    expiryYear: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): Int {
    val safeMonth = expiryMonth.coerceIn(1, 12)
    val fullYear = if (expiryYear < 100) 2000 + expiryYear else expiryYear

    val today =
      Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    val expiryCal =
      Calendar.getInstance().apply {
        set(Calendar.YEAR, fullYear)
        set(Calendar.MONTH, safeMonth - 1)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    val diffMillis = expiryCal.timeInMillis - today.timeInMillis
    return TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
  }

  fun statusForCard(
    card: VirtualCard,
    leadDays: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): ExpiryStatus {
    val days = daysUntilExpiry(card.expiryMonth, card.expiryYear, nowMillis)
    return when {
      days < 0 -> ExpiryStatus.EXPIRED
      days <= leadDays -> ExpiryStatus.EXPIRING_SOON
      else -> ExpiryStatus.HEALTHY
    }
  }

  fun formatRemainingLabel(
    expiryMonth: Int,
    expiryYear: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val days = daysUntilExpiry(expiryMonth, expiryYear, nowMillis)
    return when {
      days < -1 -> "Expired ${-days}d ago"
      days == -1 -> "Expired yesterday"
      days == 0 -> "Expires today"
      days == 1 -> "Expires tomorrow"
      days <= 60 -> "Expires in ${days}d"
      else -> {
        val months = days / 30
        "Valid • ${months}mo left"
      }
    }
  }
}
