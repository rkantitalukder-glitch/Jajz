package com.example.domain

import java.net.URI

object GitHubUrlParser {

    fun parse(url: String): GitHubTarget? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val segments = (uri.path ?: "")
            .split('/')
            .filter { it.isNotBlank() }

        return when (host) {
            "github.com", "www.github.com" -> {
                // Expected: /{owner}/{repo}/blob/{branch}/{path...}
                // or /{owner}/{repo}/tree/{branch}/{path...}
                // or /{owner}/{repo}/raw/{branch}/{path...}
                if (segments.size < 5) return null
                val owner = segments[0]
                val repo = segments[1].removeSuffix(".git")
                val mode = segments[2].lowercase()
                if (mode !in setOf("blob", "tree", "raw")) return null
                val branch = segments[3]
                val path = segments.drop(4).joinToString("/")
                if (owner.isBlank() || repo.isBlank() || branch.isBlank() || path.isBlank()) {
                    null
                } else {
                    GitHubTarget(owner = owner, repo = repo, branch = branch, filePath = path)
                }
            }

            "raw.githubusercontent.com" -> {
                // Expected: /{owner}/{repo}/{branch}/{path...}
                // or /{owner}/{repo}/refs/heads/{branch}/{path...}
                if (segments.size < 4) return null
                val owner = segments[0]
                val repo = segments[1].removeSuffix(".git")
                val (branch, pathSegments) = if (
                    segments.size >= 6 &&
                    segments[2] == "refs" &&
                    segments[3] == "heads"
                ) {
                    segments[4] to segments.drop(5)
                } else {
                    segments[2] to segments.drop(3)
                }
                val path = pathSegments.joinToString("/")
                if (owner.isBlank() || repo.isBlank() || branch.isBlank() || path.isBlank()) {
                    null
                } else {
                    GitHubTarget(owner = owner, repo = repo, branch = branch, filePath = path)
                }
            }

            else -> null
        }
    }

    fun resolveUpdateTarget(userkeyUrl: String, updateFilePathOrUrl: String): GitHubTarget? {
        val cleanedUpdate = updateFilePathOrUrl.trim()
        if (cleanedUpdate.startsWith("http://", ignoreCase = true) ||
            cleanedUpdate.startsWith("https://", ignoreCase = true)
        ) {
            return parse(cleanedUpdate)
        }
        val base = parse(userkeyUrl) ?: return null
        val path = cleanedUpdate.trimStart('/').ifBlank { DEFAULT_UPDATE_FILE_PATH }
        return base.copy(filePath = path)
    }
}
