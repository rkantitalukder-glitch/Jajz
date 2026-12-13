package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KeyVaultDao {

    @Query("SELECT * FROM key_metadata ORDER BY updatedAtEpochMs DESC")
    fun observeAllMetadata(): Flow<List<KeyMetadataEntity>>

    @Query("SELECT * FROM key_metadata WHERE hwid = :hwid LIMIT 1")
    suspend fun getMetadata(hwid: String): KeyMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadata(entity: KeyMetadataEntity)

    @Query("DELETE FROM key_metadata WHERE hwid = :hwid")
    suspend fun deleteMetadata(hwid: String)

    @Query("SELECT * FROM banned_keys ORDER BY bannedAtEpochMs DESC")
    fun observeAllBanned(): Flow<List<BannedKeyEntity>>

    @Query("SELECT * FROM banned_keys WHERE hwid = :hwid LIMIT 1")
    suspend fun getBanned(hwid: String): BannedKeyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBanned(entity: BannedKeyEntity)

    @Query("DELETE FROM banned_keys WHERE hwid = :hwid")
    suspend fun deleteBanned(hwid: String)
}
