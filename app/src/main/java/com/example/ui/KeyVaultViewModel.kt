package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LicenseRepository
import com.example.data.local.BannedKeyEntity
import com.example.data.local.ConfigPreferencesStore
import com.example.data.local.KeyVaultDatabase
import com.example.data.remote.GitHubRemoteDataSource
import com.example.domain.AdminConfig
import com.example.domain.DEFAULT_TELEGRAM_URL
import com.example.domain.GitHubUrlParser
import com.example.domain.KeyFilter
import com.example.domain.LicenseDuration
import com.example.domain.LicenseEntry
import com.example.domain.UpdatePayload
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KeysUiState(
    val filteredKeys: List<LicenseEntry> = emptyList(),
    val activeCount: Int = 0,
    val namedCount: Int = 0,
    val bannedCount: Int = 0,
    val unnamedCount: Int = 0,
    val timedCount: Int = 0,
    val expiredCount: Int = 0,
    val searchQuery: String = "",
    val selectedFilter: KeyFilter = KeyFilter.ALL_ACTIVE,
    val isSyncing: Boolean = false,
    val isMutating: Boolean = false,
    val rawUserkeyText: String = "",
    val hasSyncedOnce: Boolean = false,
    val repoSlug: String = "rkantitalukder-glitch/-ojantha-nexus-license",
    val lastSyncEpochMs: Long = 0L,
    val nowEpochMs: Long = System.currentTimeMillis(),
    val errorBanner: String? = null
)

data class UpdateTabUiState(
    val updateEnabled: Boolean = false,
    val version: String = "1.0",
    val title: String = "Update Required",
    val message: String = "A mandatory update is available.",
    val telegramChannelUrl: String = DEFAULT_TELEGRAM_URL,
    val forceJoinTelegram: Boolean = true,
    val updatedAt: String = "",
    val isLoading: Boolean = false,
    val isPushing: Boolean = false,
    val statusMessage: String? = null,
    val isStatusError: Boolean = false
)

data class ConfigTabUiState(
    val isTesting: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val isStatusError: Boolean = false
)

class KeyVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LicenseRepository by lazy {
        val db = KeyVaultDatabase.getInstance(application)
        LicenseRepository(
            dao = db.keyVaultDao(),
            configStore = ConfigPreferencesStore(application),
            remote = GitHubRemoteDataSource()
        )
    }

    val config: StateFlow<AdminConfig> = repository.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminConfig()
    )

    val bannedList: StateFlow<List<BannedKeyEntity>> = repository.bannedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(KeyFilter.ALL_ACTIVE)
    private val isSyncing = MutableStateFlow(false)
    private val isMutating = MutableStateFlow(false)
    private val keysErrorBanner = MutableStateFlow<String?>(null)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    private val _updateState = MutableStateFlow(UpdateTabUiState())
    val updateState: StateFlow<UpdateTabUiState> = _updateState.asStateFlow()

    private val _configStatus = MutableStateFlow(ConfigTabUiState())
    val configStatus: StateFlow<ConfigTabUiState> = _configStatus.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val keysFilterInputs = combine(
        searchQuery,
        selectedFilter,
        isSyncing,
        isMutating,
        keysErrorBanner
    ) { query, filter, syncing, mutating, error ->
        KeysControls(query, filter, syncing, mutating, error)
    }

    val keysUiState: StateFlow<KeysUiState> = combine(
        repository.remoteUserkey,
        repository.metadataFlow,
        repository.bannedFlow,
        repository.configFlow,
        combine(keysFilterInputs, tickerFlow) { controls, now -> controls to now }
    ) { remoteSnapshot, metadataList, banned, adminConfig, (controls, nowMs) ->
        val metaMap = metadataList.associateBy { it.hwid }
        val entries = remoteSnapshot.lines.map { line ->
            val meta = metaMap[line.hwid]
            LicenseEntry(
                hwid = line.hwid,
                expiryEpochMs = line.expiryEpochMs,
                userName = meta?.userName.orEmpty(),
                note = meta?.note.orEmpty(),
                createdAtEpochMs = meta?.createdAtEpochMs ?: nowMs,
                updatedAtEpochMs = meta?.updatedAtEpochMs ?: nowMs,
                isSyncedToGitHub = true
            )
        }

        val queryLower = controls.query.trim().lowercase()
        val searched = if (queryLower.isEmpty()) {
            entries
        } else {
            entries.filter { entry ->
                entry.hwid.lowercase().contains(queryLower) ||
                    entry.userName.lowercase().contains(queryLower) ||
                    entry.note.lowercase().contains(queryLower)
            }
        }

        val filtered = when (controls.filter) {
            KeyFilter.ALL_ACTIVE -> searched
            KeyFilter.UNNAMED -> searched.filter { !it.isNamed }
            KeyFilter.TIMED -> searched.filter { !it.isLifetime }
            KeyFilter.EXPIRED -> searched.filter { it.isExpired(nowMs) }
        }

        val parsedRepoSlug = GitHubUrlParser.parse(adminConfig.userkeyUrl)?.repoSlug
            ?: "Invalid Repo URL"

        KeysUiState(
            filteredKeys = filtered,
            activeCount = entries.size,
            namedCount = entries.count { it.isNamed },
            bannedCount = banned.size,
            unnamedCount = entries.count { !it.isNamed },
            timedCount = entries.count { !it.isLifetime },
            expiredCount = entries.count { it.isExpired(nowMs) },
            searchQuery = controls.query,
            selectedFilter = controls.filter,
            isSyncing = controls.syncing,
            isMutating = controls.mutating,
            rawUserkeyText = remoteSnapshot.rawContent,
            hasSyncedOnce = remoteSnapshot.hasSyncedAtLeastOnce,
            repoSlug = parsedRepoSlug,
            lastSyncEpochMs = adminConfig.lastSyncEpochMs,
            nowEpochMs = nowMs,
            errorBanner = controls.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeysUiState()
    )

    init {
        viewModelScope.launch {
            val initialConfig = repository.configFlow.first()
            _updateState.update { it.copy(telegramChannelUrl = initialConfig.telegramChannelUrl) }
            syncUserkey(silentOnMissingPat = true)
            if (initialConfig.pat.isNotBlank()) {
                fetchUpdateJson(silent = true)
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: KeyFilter) {
        selectedFilter.value = filter
    }

    fun dismissKeysError() {
        keysErrorBanner.value = null
    }

    fun syncUserkey(silentOnMissingPat: Boolean = false) {
        viewModelScope.launch {
            isSyncing.value = true
            keysErrorBanner.value = null
            val result = repository.syncUserkey()
            isSyncing.value = false
            result.onSuccess { snapshot ->
                if (!silentOnMissingPat) {
                    _snackbarMessage.tryEmit("Synced ${snapshot.lines.size} key(s) from GitHub")
                }
            }.onFailure { err ->
                val msg = err.message ?: "Failed to sync Userkey.txt"
                if (!silentOnMissingPat) {
                    keysErrorBanner.value = msg
                    _snackbarMessage.tryEmit(msg)
                }
            }
        }
    }

    fun addOrRenewKey(
        hwid: String,
        userName: String,
        note: String,
        duration: LicenseDuration
    ) {
        viewModelScope.launch {
            isMutating.value = true
            keysErrorBanner.value = null
            val result = repository.addOrRenewKey(hwid, userName, note, duration)
            isMutating.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit("Saved key (${duration.label}) to Userkey.txt")
            }.onFailure { err ->
                val msg = err.message ?: "Failed to save key"
                keysErrorBanner.value = msg
                _snackbarMessage.tryEmit(msg)
            }
        }
    }

    fun bulkUploadLines(rawLines: String, duration: LicenseDuration) {
        viewModelScope.launch {
            isMutating.value = true
            keysErrorBanner.value = null
            val result = repository.bulkLineUpload(rawLines, duration)
            isMutating.value = false
            result.onSuccess { count ->
                _snackbarMessage.tryEmit("Uploaded $count HWID(s) with ${duration.label}")
            }.onFailure { err ->
                val msg = err.message ?: "Bulk upload failed"
                keysErrorBanner.value = msg
                _snackbarMessage.tryEmit(msg)
            }
        }
    }

    fun pushRawUserkey(rawText: String) {
        viewModelScope.launch {
            isMutating.value = true
            keysErrorBanner.value = null
            val result = repository.pushRawUserkeyText(rawText)
            isMutating.value = false
            result.onSuccess { count ->
                _snackbarMessage.tryEmit("Pushed Userkey.txt ($count active license(s))")
            }.onFailure { err ->
                val msg = err.message ?: "Failed to update Userkey.txt"
                keysErrorBanner.value = msg
                _snackbarMessage.tryEmit(msg)
            }
        }
    }

    fun updateLocalMetadata(hwid: String, userName: String, note: String) {
        viewModelScope.launch {
            repository.updateLocalMetadata(hwid, userName, note)
            _snackbarMessage.tryEmit("Updated local details for $hwid")
        }
    }

    fun deleteKey(hwid: String) {
        viewModelScope.launch {
            isMutating.value = true
            keysErrorBanner.value = null
            val result = repository.deleteKey(hwid)
            isMutating.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit("Deleted $hwid from Userkey.txt")
            }.onFailure { err ->
                val msg = err.message ?: "Failed to delete key"
                keysErrorBanner.value = msg
                _snackbarMessage.tryEmit(msg)
            }
        }
    }

    fun banKey(hwid: String, reason: String) {
        viewModelScope.launch {
            isMutating.value = true
            keysErrorBanner.value = null
            val result = repository.banKey(hwid, reason)
            isMutating.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit("Banned $hwid and removed from GitHub")
            }.onFailure { err ->
                val msg = err.message ?: "Failed to ban HWID"
                keysErrorBanner.value = msg
                _snackbarMessage.tryEmit(msg)
            }
        }
    }

    fun unbanKey(hwid: String, duration: LicenseDuration) {
        viewModelScope.launch {
            isMutating.value = true
            val result = repository.unbanKey(hwid, duration)
            isMutating.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit("Unbanned $hwid (${duration.label})")
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.message ?: "Failed to unban HWID")
            }
        }
    }

    fun deleteBannedPermanently(hwid: String) {
        viewModelScope.launch {
            repository.deleteBannedPermanently(hwid)
            _snackbarMessage.tryEmit("Removed $hwid from ban list")
        }
    }

    // Update Tab actions
    fun fetchUpdateJson(silent: Boolean = false) {
        viewModelScope.launch {
            _updateState.update { it.copy(isLoading = true, statusMessage = null) }
            val result = repository.fetchUpdateJson()
            result.onSuccess { payload ->
                _updateState.update {
                    it.copy(
                        updateEnabled = payload.updateEnabled,
                        version = payload.version,
                        title = payload.title,
                        message = payload.message,
                        telegramChannelUrl = payload.telegramChannelUrl,
                        forceJoinTelegram = payload.forceJoinTelegram,
                        updatedAt = payload.updatedAt,
                        isLoading = false,
                        statusMessage = if (silent) null else "Loaded Update.json from GitHub",
                        isStatusError = false
                    )
                }
            }.onFailure { err ->
                _updateState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = if (silent) null else (err.message ?: "Failed to load Update.json"),
                        isStatusError = !silent
                    )
                }
            }
        }
    }

    fun updateUpdateForm(transform: (UpdateTabUiState) -> UpdateTabUiState) {
        _updateState.update { transform(it).copy(statusMessage = null) }
    }

    fun pushUpdateJson() {
        viewModelScope.launch {
            val current = _updateState.value
            _updateState.update { it.copy(isPushing = true, statusMessage = null) }
            val payload = UpdatePayload(
                updateEnabled = current.updateEnabled,
                version = current.version,
                title = current.title,
                message = current.message,
                telegramChannelUrl = current.telegramChannelUrl,
                forceJoinTelegram = current.forceJoinTelegram,
                updatedAt = current.updatedAt
            )
            val result = repository.pushUpdateJson(payload)
            result.onSuccess { pushed ->
                _updateState.update {
                    it.copy(
                        version = pushed.version,
                        title = pushed.title,
                        message = pushed.message,
                        telegramChannelUrl = pushed.telegramChannelUrl,
                        updatedAt = pushed.updatedAt,
                        isPushing = false,
                        statusMessage = "Pushed Update.json to GitHub (${pushed.updatedAt})",
                        isStatusError = false
                    )
                }
                _snackbarMessage.tryEmit("Update.json pushed to GitHub")
            }.onFailure { err ->
                val msg = err.message ?: "Failed to push Update.json"
                _updateState.update {
                    it.copy(
                        isPushing = false,
                        statusMessage = msg,
                        isStatusError = true
                    )
                }
                _snackbarMessage.tryEmit(msg)
            }
        }
    }

    // Config Tab actions
    fun saveConfigAndSync(
        userkeyUrl: String,
        updateFilePath: String,
        telegramUrl: String,
        pat: String
    ) {
        viewModelScope.launch {
            _configStatus.value = ConfigTabUiState(isSaving = true)
            repository.saveConfig(userkeyUrl, updateFilePath, telegramUrl, pat)
            val syncResult = repository.syncUserkey()
            syncResult.onSuccess { snapshot ->
                _configStatus.value = ConfigTabUiState(
                    isSaving = false,
                    statusMessage = "Saved config & synced ${snapshot.lines.size} active HWID(s).",
                    isStatusError = false
                )
                fetchUpdateJson(silent = true)
            }.onFailure { err ->
                _configStatus.value = ConfigTabUiState(
                    isSaving = false,
                    statusMessage = "Config saved, sync warning: ${err.message ?: "Unable to sync"}",
                    isStatusError = true
                )
            }
        }
    }

    fun testRepo(userkeyUrl: String, updateFilePath: String, pat: String) {
        viewModelScope.launch {
            _configStatus.value = ConfigTabUiState(isTesting = true)
            val result = repository.testRepository(userkeyUrl, updateFilePath, pat)
            result.onSuccess { res ->
                _configStatus.value = ConfigTabUiState(
                    isTesting = false,
                    statusMessage = res.message,
                    isStatusError = !res.hasWritePermission
                )
            }.onFailure { err ->
                _configStatus.value = ConfigTabUiState(
                    isTesting = false,
                    statusMessage = err.message ?: "Repository test failed",
                    isStatusError = true
                )
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
        }
    }

    fun showToast(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    private data class KeysControls(
        val query: String,
        val filter: KeyFilter,
        val syncing: Boolean,
        val mutating: Boolean,
        val error: String?
    )
}
