package com.example.data.update

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class UpdateCheckResult {
    data class UpdateAvailable(val updateInfo: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult()
    data class Error(val message: String, val isNotFound404: Boolean = false) : UpdateCheckResult()
}

class UpdateCheckerRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "UpdateChecker"
    }

    suspend fun checkForUpdates(
        owner: String = UpdateConstants.GITHUB_OWNER,
        repo: String = UpdateConstants.GITHUB_REPO,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val url = "${UpdateConstants.GITHUB_API_BASE_URL}/repos/$owner/$repo/releases/latest"
        Log.d(TAG, "Checking for updates from: $url")

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github.v3+json")
            .header("User-Agent", "SKTFlowMusicApp")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    Log.w(TAG, "GitHub release endpoint returned 404 (No releases found for $owner/$repo)")
                    return@withContext UpdateCheckResult.Error(
                        "No releases found for repository ($owner/$repo).",
                        isNotFound404 = true
                    )
                }

                if (!response.isSuccessful) {
                    val msg = "GitHub API error HTTP ${response.code}"
                    Log.e(TAG, msg)
                    return@withContext UpdateCheckResult.Error(msg)
                }

                val bodyString = response.body?.string()
                if (bodyString.isNullOrEmpty()) {
                    return@withContext UpdateCheckResult.Error("Empty response body from GitHub API.")
                }

                val json = JSONObject(bodyString)
                val rawTag = json.optString("tag_name", "").ifEmpty { json.optString("name", "") }
                val releaseNotes = json.optString("body", "No release notes provided.")
                val htmlUrl = json.optString("html_url", "https://github.com/$owner/$repo")

                var apkDownloadUrl = htmlUrl
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val assetName = asset.optString("name", "")
                        val downloadUrl = asset.optString("browser_download_url", "")
                        if (assetName.endsWith(".apk", ignoreCase = true) || downloadUrl.endsWith(".apk", ignoreCase = true)) {
                            apkDownloadUrl = downloadUrl
                            break
                        }
                    }
                }

                val isNewer = isVersionNewer(latestVersion = rawTag, currentVersion = currentVersion)
                Log.d(TAG, "Version comparison: Latest='$rawTag', Current='$currentVersion' -> isNewer=$isNewer")

                val updateInfo = AppUpdateInfo(
                    latestVersion = rawTag,
                    releaseNotes = releaseNotes,
                    downloadUrl = apkDownloadUrl,
                    releaseUrl = htmlUrl,
                    isUpdateAvailable = isNewer,
                    currentVersion = currentVersion
                )

                if (isNewer) {
                    UpdateCheckResult.UpdateAvailable(updateInfo)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion = currentVersion, latestVersion = rawTag)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check for updates: ${e.message}", e)
            UpdateCheckResult.Error(e.message ?: "Network error checking for updates.")
        }
    }

    /**
     * Parse major.minor.patch versions and compare numerically
     * Examples:
     *   isVersionNewer("v1.2.0", "1.0.0") -> true
     *   isVersionNewer("1.10.0", "1.9.0") -> true
     *   isVersionNewer("v1.0.0", "1.0") -> false
     */
    fun isVersionNewer(latestVersion: String, currentVersion: String): Boolean {
        val cleanLatest = latestVersion.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val cleanCurrent = currentVersion.trim().removePrefix("v").removePrefix("V").substringBefore("-")

        val latestParts = cleanLatest.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = cleanCurrent.split(".").mapNotNull { it.toIntOrNull() }

        if (latestParts.isEmpty() || currentParts.isEmpty()) {
            return cleanLatest != cleanCurrent && cleanLatest.isNotBlank()
        }

        val maxLength = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLength) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
