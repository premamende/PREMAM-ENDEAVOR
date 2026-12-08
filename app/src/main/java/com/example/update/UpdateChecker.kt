package com.example.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.security.InputValidators
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

@JsonClass(generateAdapter = true)
data class GitHubReleaseAssetDto(
    val name: String = "",
    val browser_download_url: String = "",
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    val tag_name: String = "",
    val name: String? = null,
    val body: String? = null,
    val html_url: String = "",
    val published_at: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

data class UpdateInfo(
    val installedVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val publishedDate: String
)

sealed interface UpdateCheckOutcome {
    data class Available(val info: UpdateInfo) : UpdateCheckOutcome
    data class UpToDate(val installedVersion: String, val latestVersion: String) : UpdateCheckOutcome
    data object Offline : UpdateCheckOutcome
    data object NotConfigured : UpdateCheckOutcome
    data class Error(val message: String) : UpdateCheckOutcome
}

object NetworkConnectivityHelper {
    fun isInternetAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

object GitHubReleaseClient {

    private val ALLOWED_GITHUB_HOSTS = setOf(
        "github.com",
        "www.github.com",
        "objects.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val releaseAdapter = moshi.adapter(GitHubReleaseDto::class.java)

    fun isAllowedGitHubUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            scheme == "https" && host != null && host in ALLOWED_GITHUB_HOSTS
        } catch (_: Exception) {
            false
        }
    }

    fun buildLatestReleaseEndpoint(repoSlug: String): String? {
        val clean = repoSlug.trim()
        if (clean.isEmpty() || !InputValidators.isValidOptionalGithubRepo(clean)) return null
        return "https://api.github.com/repos/$clean/releases/latest"
    }

    fun parseAndEvaluateReleaseJson(
        json: String,
        installedVersion: String
    ): UpdateCheckOutcome {
        val dto = try {
            releaseAdapter.fromJson(json)
        } catch (ex: Exception) {
            return UpdateCheckOutcome.Error("Invalid GitHub release payload: ${ex.message}")
        } ?: return UpdateCheckOutcome.Error("Empty release response from GitHub.")

        if (dto.draft || dto.prerelease) {
            return UpdateCheckOutcome.UpToDate(installedVersion, installedVersion)
        }

        val latestTag = dto.tag_name.trim()
        if (latestTag.isEmpty()) {
            return UpdateCheckOutcome.Error("Release tag missing in GitHub response.")
        }

        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                isAllowedGitHubUrl(asset.browser_download_url)
        }
        val htmlUrl = dto.html_url.trim()
        val chosenDownload = when {
            apkAsset != null -> apkAsset.browser_download_url.trim()
            isAllowedGitHubUrl(htmlUrl) -> htmlUrl
            else -> return UpdateCheckOutcome.Error("Release URL did not pass HTTPS GitHub host verification.")
        }

        val releasePage = if (isAllowedGitHubUrl(htmlUrl)) htmlUrl else chosenDownload

        return if (VersionComparator.isNewerVersion(installedVersion, latestTag)) {
            UpdateCheckOutcome.Available(
                UpdateInfo(
                    installedVersion = installedVersion,
                    latestVersion = latestTag.removePrefix("v").removePrefix("V"),
                    releaseTitle = dto.name?.takeIf { it.isNotBlank() } ?: "Release $latestTag",
                    releaseNotes = dto.body?.takeIf { it.isNotBlank() }
                        ?: "A new official release is available on GitHub Releases.",
                    downloadUrl = chosenDownload,
                    releasePageUrl = releasePage,
                    publishedDate = dto.published_at?.take(10).orEmpty()
                )
            )
        } else {
            UpdateCheckOutcome.UpToDate(
                installedVersion = installedVersion,
                latestVersion = latestTag.removePrefix("v").removePrefix("V")
            )
        }
    }

    suspend fun fetchLatestRelease(
        context: Context,
        repoSlug: String,
        installedVersion: String
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim()
        if (cleanSlug.isEmpty()) {
            return@withContext UpdateCheckOutcome.NotConfigured
        }
        val endpoint = buildLatestReleaseEndpoint(cleanSlug)
            ?: return@withContext UpdateCheckOutcome.Error("Invalid GitHub repository format. Expected owner/repo.")

        if (!NetworkConnectivityHelper.isInternetAvailable(context)) {
            return@withContext UpdateCheckOutcome.Offline
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PremamEndeavorBMS/$installedVersion")
            }

            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckOutcome.Error("No published GitHub release found for $cleanSlug.")
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckOutcome.Error("GitHub Releases returned HTTP $code.")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseAndEvaluateReleaseJson(body, installedVersion)
        } catch (_: IOException) {
            UpdateCheckOutcome.Offline
        } catch (ex: Exception) {
            UpdateCheckOutcome.Error(ex.message ?: "Unable to check GitHub Releases.")
        } finally {
            conn?.disconnect()
        }
    }
}

object UpdateNotificationHelper {
    private const val CHANNEL_ID = "premam_bms_updates"
    private const val NOTIFICATION_ID = 1042

    fun notifyUpdateAvailable(context: Context, info: UpdateInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when a new release of Premam Endeavor BMS is published on GitHub Releases."
            }
            manager.createNotificationChannel(channel)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.premam_launcher_icon_1796715729022)
            .setContentTitle("Update Available: v${info.latestVersion}")
            .setContentText("${info.releaseTitle} • Tap to review and approve download.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${info.releaseTitle}\n${info.releaseNotes}"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notification permission was declined; in-app banner still notifies user.
        }
    }
}
