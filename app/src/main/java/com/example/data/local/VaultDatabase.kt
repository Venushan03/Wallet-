package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [CardEntity::class, PaymentEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class VaultDatabase : RoomDatabase() {
  abstract fun vaultDao(): VaultDao

  companion object {
    @Volatile private var instance: VaultDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE virtual_cards ADD COLUMN pinnedAt INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "ALTER TABLE payment_records ADD COLUMN paymentChannel TEXT NOT NULL DEFAULT 'Virtual Card Pay'"
          )
        }
      }

    fun getInstance(context: Context): VaultDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                VaultDatabase::class.java,
                "vcw_offline_vault.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
    }
  }
}
