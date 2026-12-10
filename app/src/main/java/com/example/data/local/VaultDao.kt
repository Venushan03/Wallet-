package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
  @Query(
    "SELECT * FROM virtual_cards ORDER BY (CASE WHEN pinnedAt > 0 THEN 0 ELSE 1 END) ASC, pinnedAt DESC, createdAt ASC"
  )
  fun observeAllCards(): Flow<List<CardEntity>>

  @Query(
    "SELECT * FROM virtual_cards ORDER BY (CASE WHEN pinnedAt > 0 THEN 0 ELSE 1 END) ASC, pinnedAt DESC, createdAt ASC"
  )
  suspend fun getAllCardsOnce(): List<CardEntity>

  @Query("SELECT * FROM virtual_cards WHERE id = :id")
  fun observeCardById(id: Long): Flow<CardEntity?>

  @Query("SELECT * FROM virtual_cards WHERE id = :id")
  suspend fun getCardByIdOnce(id: Long): CardEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCard(card: CardEntity): Long

  @Update
  suspend fun updateCard(card: CardEntity)

  @Query("DELETE FROM virtual_cards WHERE id = :id")
  suspend fun deleteCardById(id: Long)

  @Query("UPDATE virtual_cards SET isFrozen = :frozen WHERE id = :id")
  suspend fun setCardFrozen(id: Long, frozen: Boolean)

  @Query("UPDATE virtual_cards SET reminderEnabled = :enabled WHERE id = :id")
  suspend fun setReminderEnabled(id: Long, enabled: Boolean)

  @Query("UPDATE virtual_cards SET pinnedAt = :pinnedAt WHERE id = :id")
  suspend fun setCardPinnedAt(id: Long, pinnedAt: Long)

  @Query("UPDATE virtual_cards SET spentAmount = spentAmount + :amount WHERE id = :id")
  suspend fun addCardSpend(id: Long, amount: Double)

  @Query("SELECT * FROM payment_records ORDER BY timestamp DESC")
  fun observeAllPayments(): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM payment_records WHERE cardId = :cardId ORDER BY timestamp DESC")
  fun observePaymentsForCard(cardId: Long): Flow<List<PaymentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPayment(payment: PaymentEntity): Long

  @Query("DELETE FROM payment_records WHERE cardId = :cardId")
  suspend fun deletePaymentsForCard(cardId: Long)
}
