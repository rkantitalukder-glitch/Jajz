package com.example.domain

import com.squareup.moshi.JsonClass

enum class LicenseDuration(val label: String, val durationMillis: Long?) {
    MIN_20("20 Min", 20L * 60L * 1000L),
    DAYS_2("2 Days", 2L * 24L * 60L * 60L * 1000L),
    DAYS_5("5 Days", 5L * 24L * 60L * 60L * 1000L),
    DAYS_30("30 Days", 30L * 24L * 60L * 60L * 1000L),
    LIFETIME("Lifetime", null)
}

enum class KeyFilter(val label: String) {
    ALL_ACTIVE("All Active"),
    UNNAMED("Unnamed"),
    TIMED("Timed"),
    EXPIRED("Expired")
}

data class ParsedLicenseLine(
    val hwid: String,
    val expiryEpochMs: Long?
) {
    val isLifetime: Boolean get() = expiryEpochMs == null
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiryEpochMs != null && nowMs >= expiryEpochMs
}

data class LicenseEntry(
    val hwid: String,
    val expiryEpochMs: Long?,
    val userName: String = "",
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val isSyncedToGitHub: Boolean = true
) {
    val isNamed: Boolean get() = userName.isNotBlank()
    val isLifetime: Boolean get() = expiryEpochMs == null
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiryEpochMs != null && nowMs >= expiryEpochMs
}

data class GitHubTarget(
    val owner: String,
    val repo: String,
    val branch: String,
    val filePath: String
) {
    val repoSlug: String get() = "$owner/$repo"
}

@JsonClass(generateAdapter = true)
data class UpdatePayload(
    val updateEnabled: Boolean = false,
    val version: String = "1.0",
    val title: String = "Update Required",
    val message: String = "A mandatory update is available.",
    val telegramChannelUrl: String = DEFAULT_TELEGRAM_URL,
    val forceJoinTelegram: Boolean = true,
    val updatedAt: String = ""
)

data class AdminConfig(
    val userkeyUrl: String = DEFAULT_USERKEY_URL,
    val updateFilePath: String = DEFAULT_UPDATE_FILE_PATH,
    val telegramChannelUrl: String = DEFAULT_TELEGRAM_URL,
    val pat: String = "",
    val isDarkTheme: Boolean = true,
    val lastSyncEpochMs: Long = 0L
)

const val DEFAULT_USERKEY_URL =
    "https://github.com/rkantitalukder-glitch/-ojantha-nexus-license/blob/main/Userkey.txt"
const val DEFAULT_UPDATE_FILE_PATH = "Update.json"
const val DEFAULT_TELEGRAM_URL = "https://t.me/rsmarketin"
