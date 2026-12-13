package com.example.data

import com.example.data.local.BannedKeyEntity
import com.example.data.local.ConfigPreferencesStore
import com.example.data.local.KeyMetadataEntity
import com.example.data.local.KeyVaultDao
import com.example.data.remote.GitHubRemoteDataSource
import com.example.data.remote.RepoTestResult
import com.example.domain.AdminConfig
import com.example.domain.GitHubTarget
import com.example.domain.GitHubUrlParser
import com.example.domain.LicenseDuration
import com.example.domain.ParsedLicenseLine
import com.example.domain.UpdatePayload
import com.example.domain.UserkeyCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

data class RemoteUserkeySnapshot(
    val lines: List<ParsedLicenseLine> = emptyList(),
    val rawContent: String = "",
    val sha: String? = null,
    val hasSyncedAtLeastOnce: Boolean = false
)

class LicenseRepository(
    private val dao: KeyVaultDao,
    private val configStore: ConfigPreferencesStore,
    private val remote: GitHubRemoteDataSource
) {

    val configFlow: Flow<AdminConfig> = configStore.configFlow
    val metadataFlow: Flow<List<KeyMetadataEntity>> = dao.observeAllMetadata()
    val bannedFlow: Flow<List<BannedKeyEntity>> = dao.observeAllBanned()

    private val _remoteUserkey = MutableStateFlow(RemoteUserkeySnapshot())
    val remoteUserkey: StateFlow<RemoteUserkeySnapshot> = _remoteUserkey.asStateFlow()

    private val _remoteUpdateSha = MutableStateFlow<String?>(null)

    suspend fun saveConfig(
        userkeyUrl: String,
        updateFilePath: String,
        telegramChannelUrl: String,
        pat: String
    ) {
        configStore.saveConfig(
            userkeyUrl = userkeyUrl,
            updateFilePath = updateFilePath,
            telegramChannelUrl = telegramChannelUrl,
            pat = pat
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        configStore.setDarkTheme(enabled)
    }

    private suspend fun currentConfig(): AdminConfig = configStore.configFlow.first()

    private fun resolveUserkeyTarget(config: AdminConfig): GitHubTarget {
        return GitHubUrlParser.parse(config.userkeyUrl)
            ?: error("Invalid GitHub Userkey.txt URL. Expected format: https://github.com/owner/repo/blob/main/Userkey.txt")
    }

    private fun resolveUpdateTarget(config: AdminConfig): GitHubTarget {
        return GitHubUrlParser.resolveUpdateTarget(config.userkeyUrl, config.updateFilePath)
            ?: error("Could not resolve Update.json target from Config URLs.")
    }

    suspend fun syncUserkey(): Result<RemoteUserkeySnapshot> = runCatching {
        val config = currentConfig()
        val target = resolveUserkeyTarget(config)
        val file = remote.fetchFile(target, config.pat).getOrThrow()
        val parsed = UserkeyCodec.parse(file.content)
        val snapshot = RemoteUserkeySnapshot(
            lines = parsed,
            rawContent = file.content,
            sha = file.sha,
            hasSyncedAtLeastOnce = true
        )
        _remoteUserkey.value = snapshot
        configStore.setLastSyncEpochMs(System.currentTimeMillis())
        snapshot
    }

    suspend fun addOrRenewKey(
        rawHwid: String,
        userName: String,
        note: String,
        duration: LicenseDuration
    ): Result<Unit> = runCatching {
        val hwid = UserkeyCodec.normalizeHwid(rawHwid)
        require(UserkeyCodec.isValidHwid(hwid)) {
            "Enter a valid HWID (letters, digits, dashes, dots, colons, or underscores)."
        }

        val expiryMs = UserkeyCodec.computeExpiryEpochMs(duration)
        mutateUserkeyOnGitHub(commitMessage = "Update license for $hwid") { currentLines ->
            val mutable = currentLines.toMutableList()
            val index = mutable.indexOfFirst { it.hwid == hwid }
            val updatedLine = ParsedLicenseLine(hwid = hwid, expiryEpochMs = expiryMs)
            if (index >= 0) {
                mutable[index] = updatedLine
            } else {
                mutable.add(0, updatedLine)
            }
            mutable
        }.getOrThrow()

        val existing = dao.getMetadata(hwid)
        val now = System.currentTimeMillis()
        dao.upsertMetadata(
            KeyMetadataEntity(
                hwid = hwid,
                userName = userName.trim().ifEmpty { existing?.userName.orEmpty() },
                note = note.trim().ifEmpty { existing?.note.orEmpty() },
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                updatedAtEpochMs = now
            )
        )
        dao.deleteBanned(hwid)
    }

    suspend fun bulkLineUpload(
        rawLinesInput: String,
        duration: LicenseDuration
    ): Result<Int> = runCatching {
        val parsedInput = UserkeyCodec.parse(rawLinesInput)
        require(parsedInput.isNotEmpty()) {
            "Paste at least one valid HWID line to upload."
        }
        val now = System.currentTimeMillis()
        val expiryMs = UserkeyCodec.computeExpiryEpochMs(duration, now)

        mutateUserkeyOnGitHub(
            commitMessage = "Bulk upload ${parsedInput.size} HWID license(s)"
        ) { currentLines ->
            val byHwid = LinkedHashMap<String, ParsedLicenseLine>()
            currentLines.forEach { byHwid[it.hwid] = it }
            parsedInput.forEach { inputLine ->
                byHwid[inputLine.hwid] = ParsedLicenseLine(
                    hwid = inputLine.hwid,
                    expiryEpochMs = expiryMs
                )
            }
            byHwid.values.toList()
        }.getOrThrow()

        parsedInput.forEach { line ->
            val existing = dao.getMetadata(line.hwid)
            dao.upsertMetadata(
                KeyMetadataEntity(
                    hwid = line.hwid,
                    userName = existing?.userName.orEmpty(),
                    note = existing?.note.orEmpty(),
                    createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                    updatedAtEpochMs = now
                )
            )
            dao.deleteBanned(line.hwid)
        }

        parsedInput.size
    }

    suspend fun pushRawUserkeyText(rawEditedText: String): Result<Int> = runCatching {
        val config = currentConfig()
        val target = resolveUserkeyTarget(config)
        val latest = remote.fetchFile(target, config.pat).getOrThrow()
        val cleanedLines = UserkeyCodec.parse(rawEditedText)
        val serialized = UserkeyCodec.serialize(cleanedLines)

        val newSha = remote.putFile(
            target = target,
            pat = config.pat,
            plainTextContent = serialized,
            sha = latest.sha,
            commitMessage = "Update Userkey.txt from KeyVault Command"
        ).getOrThrow()

        _remoteUserkey.value = RemoteUserkeySnapshot(
            lines = cleanedLines,
            rawContent = serialized,
            sha = newSha ?: latest.sha,
            hasSyncedAtLeastOnce = true
        )
        configStore.setLastSyncEpochMs(System.currentTimeMillis())
        cleanedLines.size
    }

    suspend fun updateLocalMetadata(hwid: String, userName: String, note: String) {
        val normalized = UserkeyCodec.normalizeHwid(hwid)
        val existing = dao.getMetadata(normalized)
        val now = System.currentTimeMillis()
        dao.upsertMetadata(
            KeyMetadataEntity(
                hwid = normalized,
                userName = userName.trim(),
                note = note.trim(),
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                updatedAtEpochMs = now
            )
        )
    }

    suspend fun deleteKey(hwid: String): Result<Unit> = runCatching {
        val normalized = UserkeyCodec.normalizeHwid(hwid)
        mutateUserkeyOnGitHub(commitMessage = "Remove license $normalized") { currentLines ->
            currentLines.filterNot { it.hwid == normalized }
        }.getOrThrow()
        dao.deleteMetadata(normalized)
    }

    suspend fun banKey(hwid: String, banReason: String): Result<Unit> = runCatching {
        val normalized = UserkeyCodec.normalizeHwid(hwid)
        mutateUserkeyOnGitHub(commitMessage = "Ban license $normalized") { currentLines ->
            currentLines.filterNot { it.hwid == normalized }
        }.getOrThrow()

        val meta = dao.getMetadata(normalized)
        val now = System.currentTimeMillis()
        dao.upsertBanned(
            BannedKeyEntity(
                hwid = normalized,
                userName = meta?.userName.orEmpty(),
                note = meta?.note.orEmpty(),
                banReason = banReason.trim().ifBlank { "Banned by admin" },
                bannedAtEpochMs = now,
                originalCreatedAtEpochMs = meta?.createdAtEpochMs ?: now
            )
        )
    }

    suspend fun unbanKey(hwid: String, duration: LicenseDuration): Result<Unit> = runCatching {
        val normalized = UserkeyCodec.normalizeHwid(hwid)
        val banned = dao.getBanned(normalized)
        val expiryMs = UserkeyCodec.computeExpiryEpochMs(duration)

        mutateUserkeyOnGitHub(commitMessage = "Unban license $normalized") { currentLines ->
            val mutable = currentLines.toMutableList()
            val idx = mutable.indexOfFirst { it.hwid == normalized }
            val restored = ParsedLicenseLine(hwid = normalized, expiryEpochMs = expiryMs)
            if (idx >= 0) mutable[idx] = restored else mutable.add(0, restored)
            mutable
        }.getOrThrow()

        val now = System.currentTimeMillis()
        if (banned != null) {
            dao.upsertMetadata(
                KeyMetadataEntity(
                    hwid = normalized,
                    userName = banned.userName,
                    note = banned.note,
                    createdAtEpochMs = banned.originalCreatedAtEpochMs,
                    updatedAtEpochMs = now
                )
            )
        }
        dao.deleteBanned(normalized)
    }

    suspend fun deleteBannedPermanently(hwid: String) {
        dao.deleteBanned(UserkeyCodec.normalizeHwid(hwid))
    }

    suspend fun fetchUpdateJson(): Result<UpdatePayload> = runCatching {
        val config = currentConfig()
        val target = resolveUpdateTarget(config)
        val file = remote.fetchFile(target, config.pat).getOrThrow()
        _remoteUpdateSha.value = file.sha
        remote.parseUpdateJson(file.content, config.telegramChannelUrl)
    }

    suspend fun pushUpdateJson(payload: UpdatePayload): Result<UpdatePayload> = runCatching {
        val config = currentConfig()
        val target = resolveUpdateTarget(config)
        val latest = remote.fetchFile(target, config.pat).getOrThrow()
        val stamped = payload.copy(
            version = payload.version.trim().ifBlank { "1.0" },
            title = payload.title.trim().ifBlank { "Update Required" },
            message = payload.message.trim(),
            telegramChannelUrl = payload.telegramChannelUrl.trim().ifBlank { config.telegramChannelUrl },
            updatedAt = UserkeyCodec.formatIsoUtc()
        )
        val jsonText = remote.serializeUpdateJson(stamped)
        val newSha = remote.putFile(
            target = target,
            pat = config.pat,
            plainTextContent = jsonText,
            sha = latest.sha,
            commitMessage = "Update ${target.filePath} (v${stamped.version})"
        ).getOrThrow()
        _remoteUpdateSha.value = newSha ?: latest.sha
        stamped
    }

    suspend fun testRepository(
        userkeyUrl: String,
        updateFilePath: String,
        pat: String
    ): Result<RepoTestResult> = runCatching {
        val userkeyTarget = GitHubUrlParser.parse(userkeyUrl)
            ?: error("Invalid GitHub Userkey.txt URL.")
        val updateTarget = GitHubUrlParser.resolveUpdateTarget(userkeyUrl, updateFilePath)
            ?: error("Invalid Update.json file path.")
        remote.testRepository(userkeyTarget, updateTarget, pat).getOrThrow()
    }

    private suspend fun mutateUserkeyOnGitHub(
        commitMessage: String,
        transform: (List<ParsedLicenseLine>) -> List<ParsedLicenseLine>
    ): Result<RemoteUserkeySnapshot> = runCatching {
        val config = currentConfig()
        val target = resolveUserkeyTarget(config)
        val latest = remote.fetchFile(target, config.pat).getOrThrow()
        val currentLines = UserkeyCodec.parse(latest.content)
        val nextLines = transform(currentLines)
        val serialized = UserkeyCodec.serialize(nextLines)

        val newSha = remote.putFile(
            target = target,
            pat = config.pat,
            plainTextContent = serialized,
            sha = latest.sha,
            commitMessage = commitMessage
        ).getOrThrow()

        val snapshot = RemoteUserkeySnapshot(
            lines = nextLines,
            rawContent = serialized,
            sha = newSha ?: latest.sha,
            hasSyncedAtLeastOnce = true
        )
        _remoteUserkey.value = snapshot
        configStore.setLastSyncEpochMs(System.currentTimeMillis())
        snapshot
    }
}
