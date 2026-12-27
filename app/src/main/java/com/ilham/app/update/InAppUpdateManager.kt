package com.ilham.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilham.app.security.IlhamSecurityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isNewer: Boolean
)

/**
 * Checks GitHub Releases for a newer Ilham APK build and prompts the user
 * before opening the download link. Never downloads or installs silently.
 */
object InAppUpdateManager {

    private const val PREFS_NAME = "ilham_update_prefs"
    private const val KEY_DISMISSED_VERSION = "dismissed_version"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val MIN_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/abderrahimzuro-debug/Gemini-Workspace/releases/latest"

    private const val FALLBACK_ACTIONS_URL =
        "https://github.com/abderrahimzuro-debug/Gemini-Workspace/actions"

    fun currentVersionName(context: Context): String {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pkgInfo.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkForUpdate(
        context: Context,
        force: Boolean = false
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_CHECK_MS, 0L) < MIN_CHECK_INTERVAL_MS) {
            return@withContext null
        }

        if (!IlhamSecurityGuard.isAllowedHttpsUrl(LATEST_RELEASE_API)) {
            return@withContext null
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Ilham-Android-App")
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                // Record the attempt even on failure (e.g. 404 while the repo
                // has no published release yet), otherwise the 6h throttle
                // below never engages and every cold start re-hits the API.
                prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()
                return@withContext null
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()

            val tag = json.optString("tag_name", "").trim().removePrefix("v")
            if (tag.isEmpty()) return@withContext null

            val dismissed = prefs.getString(KEY_DISMISSED_VERSION, null)
            if (!force && dismissed == tag) return@withContext null

            val current = currentVersionName(context).removePrefix("v")
            val isNewer = compareVersions(tag, current) > 0

            val htmlUrl = json.optString("html_url", FALLBACK_ACTIONS_URL)
            var apkUrl = htmlUrl
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) &&
                        IlhamSecurityGuard.isAllowedHttpsUrl(url)
                    ) {
                        apkUrl = url
                        break
                    }
                }
            }

            AppUpdateInfo(
                latestVersion = tag,
                releaseName = json.optString("name", "Ilham $tag"),
                releaseNotes = json.optString("body", "").take(500),
                downloadUrl = if (IlhamSecurityGuard.isAllowedHttpsUrl(apkUrl)) apkUrl else FALLBACK_ACTIONS_URL,
                isNewer = isNewer
            )
        } catch (_: Exception) {
            // Throttle failed attempts too (offline launches, timeouts):
            // without this stamp every cold start retries immediately.
            prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun dismissVersion(context: Context, version: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_VERSION, version)
            .apply()
    }

    fun openDownloadUrl(context: Context, url: String) {
        val safeUrl = if (IlhamSecurityGuard.isAllowedHttpsUrl(url)) url else FALLBACK_ACTIONS_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // No browser available
        }
    }

    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}

@Composable
fun IlhamUpdatePromptDialog(
    updateInfo: AppUpdateInfo,
    isArabic: Boolean,
    onApproveDownload: () -> Unit,
    onDismissLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissLater,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isArabic) "تحديث جديد متاح" else "New Update Available",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isArabic) {
                        "الإصدار ${updateInfo.latestVersion} جاهز للتحميل. هل ترغب في فتح رابط التحميل الآن؟"
                    } else {
                        "Version ${updateInfo.latestVersion} is ready. Would you like to open the download link now?"
                    }
                )
                if (updateInfo.releaseNotes.isNotBlank()) {
                    Text(
                        text = updateInfo.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApproveDownload,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isArabic) "تحميل التحديث" else "Download Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissLater) {
                Text(if (isArabic) "لاحقاً" else "Later")
            }
        }
    )
}
