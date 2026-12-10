package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "virtual_cards")
data class CardEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val nickname: String,
  val holderName: String,
  val encryptedNumber: String,
  val expiryMonth: Int,
  val expiryYear: Int,
  val encryptedCvv: String,
  val networkName: String,
  val styleName: String,
  val categoryName: String,
  val spendingLimit: Double,
  val spentAmount: Double,
  val isFrozen: Boolean,
  val reminderEnabled: Boolean,
  val encryptedNotes: String,
  val pinnedAt: Long = 0L,
  val createdAt: Long,
)
