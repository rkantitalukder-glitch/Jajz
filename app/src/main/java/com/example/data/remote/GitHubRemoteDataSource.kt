package com.example.data.remote

import com.example.domain.GitHubTarget
import com.example.domain.UpdatePayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.encodeUtf8
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class RemoteFileResult(
    val content: String,
    val sha: String?,
    val exists: Boolean
)

data class RepoTestResult(
    val repoFullName: String,
    val hasWritePermission: Boolean,
    val userkeyExists: Boolean,
    val updateFileExists: Boolean,
    val message: String
)

class GitHubRemoteDataSource {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val updateAdapter = moshi.adapter(UpdatePayload::class.java).indent("  ")

    private val api: GitHubApiService by lazy {
        val headerInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "KeyVaultCommand-Android")
                .build()
            chain.proceed(request)
        }
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(headerInterceptor)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubApiService::class.java)
    }

    private fun authHeader(pat: String): String? {
        val trimmed = pat.trim()
        return if (trimmed.isEmpty()) null else "Bearer $trimmed"
    }

    suspend fun fetchFile(target: GitHubTarget, pat: String): Result<RemoteFileResult> = runCatching {
        val response = api.getFileContent(
            authHeader = authHeader(pat),
            owner = target.owner,
            repo = target.repo,
            path = target.filePath,
            branch = target.branch
        )
        when {
            response.isSuccessful -> {
                val body = response.body() ?: error("Empty response from GitHub")
                val rawBase64 = (body.content ?: "").replace("\n", "").replace("\r", "")
                val decoded = if (rawBase64.isEmpty()) {
                    ""
                } else {
                    rawBase64.decodeBase64()?.utf8()
                        ?: error("Failed to decode Base64 content for ${target.filePath}")
                }
                RemoteFileResult(content = decoded, sha = body.sha, exists = true)
            }
            response.code() == 404 -> {
                RemoteFileResult(content = "", sha = null, exists = false)
            }
            else -> {
                error(extractGitHubError(response))
            }
        }
    }

    suspend fun putFile(
        target: GitHubTarget,
        pat: String,
        plainTextContent: String,
        sha: String?,
        commitMessage: String
    ): Result<String?> = runCatching {
        val token = pat.trim()
        require(token.isNotEmpty()) { "GitHub PAT is required in Config before pushing changes." }
        val encodedContent = plainTextContent.encodeUtf8().base64()
        val response = api.putFileContent(
            authHeader = "Bearer $token",
            owner = target.owner,
            repo = target.repo,
            path = target.filePath,
            body = GitHubPutContentRequest(
                message = commitMessage,
                content = encodedContent,
                sha = sha,
                branch = target.branch
            )
        )
        if (!response.isSuccessful) {
            error(extractGitHubError(response))
        }
        response.body()?.content?.sha
    }

    suspend fun testRepository(
        userkeyTarget: GitHubTarget,
        updateTarget: GitHubTarget,
        pat: String
    ): Result<RepoTestResult> = runCatching {
        val token = pat.trim()
        require(token.isNotEmpty()) { "Enter your GitHub Personal Access Token (PAT) first." }

        val repoResponse = api.getRepo(
            authHeader = "Bearer $token",
            owner = userkeyTarget.owner,
            repo = userkeyTarget.repo
        )
        if (!repoResponse.isSuccessful) {
            error(extractGitHubError(repoResponse))
        }
        val repoBody = repoResponse.body() ?: error("Empty repository metadata response.")
        val perms = repoBody.permissions
        val canWrite = perms == null || perms.push || perms.admin || perms.maintain

        val userkeyCheck = fetchFile(userkeyTarget, token).getOrThrow()
        val updateCheck = fetchFile(updateTarget, token).getOrThrow()

        val statusMessage = buildString {
            append("Connected to ${repoBody.fullName} (${userkeyTarget.branch}). ")
            append(if (canWrite) "Write access verified. " else "Read-only token (push permission missing). ")
            append(if (userkeyCheck.exists) "${userkeyTarget.filePath} found" else "${userkeyTarget.filePath} not created yet")
            append(", ")
            append(if (updateCheck.exists) "${updateTarget.filePath} found." else "${updateTarget.filePath} not created yet.")
        }

        RepoTestResult(
            repoFullName = repoBody.fullName,
            hasWritePermission = canWrite,
            userkeyExists = userkeyCheck.exists,
            updateFileExists = updateCheck.exists,
            message = statusMessage
        )
    }

    fun parseUpdateJson(rawJson: String, fallbackTelegramUrl: String): UpdatePayload {
        if (rawJson.isBlank()) {
            return UpdatePayload(telegramChannelUrl = fallbackTelegramUrl)
        }
        return runCatching {
            updateAdapter.fromJson(rawJson) ?: UpdatePayload(telegramChannelUrl = fallbackTelegramUrl)
        }.getOrElse {
            UpdatePayload(telegramChannelUrl = fallbackTelegramUrl)
        }
    }

    fun serializeUpdateJson(payload: UpdatePayload): String {
        return updateAdapter.toJson(payload) + "\n"
    }

    private fun extractGitHubError(response: Response<*>): String {
        val code = response.code()
        val rawBody = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
        val apiMsg = runCatching {
            if (rawBody.isNotBlank()) JSONObject(rawBody).optString("message") else ""
        }.getOrNull().orEmpty()

        return when (code) {
            401 -> "GitHub auth failed (401): Invalid or expired PAT."
            403 -> "GitHub forbidden (403): ${apiMsg.ifBlank { "Check PAT Contents read/write permissions." }}"
            404 -> "Not found (404): ${apiMsg.ifBlank { "Check repo URL, branch, or file path." }}"
            409 -> "SHA conflict (409): File was modified remotely. Sync and try again."
            422 -> "GitHub rejected update (422): ${apiMsg.ifBlank { "Invalid branch or SHA." }}"
            else -> "GitHub API error ($code): ${apiMsg.ifBlank { response.message() }}"
        }
    }
}
