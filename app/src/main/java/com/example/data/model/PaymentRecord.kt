package com.example.data.model

data class PaymentRecord(
  val id: Long = 0L,
  val cardId: Long,
  val cardNickname: String,
  val cardLast4: String,
  val merchantName: String,
  val amount: Double,
  val category: String,
  val authMethod: String,
  val paymentChannel: String = "Virtual Card Pay",
  val tokenPreview: String,
  val timestamp: Long = System.currentTimeMillis(),
)
