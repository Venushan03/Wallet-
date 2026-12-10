package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payment_records")
data class PaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val cardId: Long,
  val cardNickname: String,
  val cardLast4: String,
  val merchantName: String,
  val amount: Double,
  val category: String,
  val authMethod: String,
  val paymentChannel: String = "Virtual Card Pay",
  val tokenPreview: String,
  val timestamp: Long,
)
