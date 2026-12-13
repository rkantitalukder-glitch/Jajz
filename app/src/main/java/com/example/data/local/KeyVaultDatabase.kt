package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [KeyMetadataEntity::class, BannedKeyEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KeyVaultDatabase : RoomDatabase() {
    abstract fun keyVaultDao(): KeyVaultDao

    companion object {
        @Volatile
        private var instance: KeyVaultDatabase? = null

        fun getInstance(context: Context): KeyVaultDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KeyVaultDatabase::class.java,
                    "keyvault_command.db"
                ).build().also { instance = it }
            }
        }
    }
}
