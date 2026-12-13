package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "key_metadata")
data class KeyMetadataEntity(
    @PrimaryKey val hwid: String,
    val userName: String = "",
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "banned_keys")
data class BannedKeyEntity(
    @PrimaryKey val hwid: String,
    val userName: String = "",
    val note: String = "",
    val banReason: String = "",
    val bannedAtEpochMs: Long = System.currentTimeMillis(),
    val originalCreatedAtEpochMs: Long = System.currentTimeMillis()
)
