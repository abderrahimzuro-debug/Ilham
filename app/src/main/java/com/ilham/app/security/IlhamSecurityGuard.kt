package com.ilham.app.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Debug
import java.io.File
import java.net.URI

data class SecurityReport(
    val isClean: Boolean,
    val warnings: List<String>,
    val checkedAtMillis: Long
)

/**
 * Lightweight, non-blocking runtime security & integrity checks for Ilham.
 * Does not interfere with normal users on Android 10–15.
 */
object IlhamSecurityGuard {

    private val allowedHosts = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "api.alquran.cloud",
        "cdn.islamic.network"
    )

    private val rootBinaryPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/su"
    )

    private val requestTimestamps = ArrayDeque<Long>()

    fun isAllowedHttpsUrl(urlString: String): Boolean {
        return try {
            val uri = URI(urlString)
            uri.scheme.equals("https", ignoreCase = true) &&
                allowedHosts.any { host ->
                    uri.host.equals(host, ignoreCase = true) ||
                        (uri.host?.endsWith(".$host", ignoreCase = true) == true)
                }
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun allowRateLimitedRequest(maxPerMinute: Int = 30): Boolean {
        val now = System.currentTimeMillis()
        while (requestTimestamps.isNotEmpty() && now - requestTimestamps.first() > 60_000L) {
            requestTimestamps.removeFirst()
        }
        if (requestTimestamps.size >= maxPerMinute) return false
        requestTimestamps.addLast(now)
        return true
    }

    fun runIntegrityCheck(context: Context): SecurityReport {
        val warnings = mutableListOf<String>()
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        if (Debug.isDebuggerConnected()) {
            warnings.add("Debugger attached")
        }
        if (rootBinaryPaths.any { File(it).exists() }) {
            warnings.add("Root binary detected")
        }
        if (isDebuggable) {
            // Expected on debug builds from Actions; noted for transparency only
        }

        return SecurityReport(
            isClean = warnings.isEmpty(),
            warnings = warnings,
            checkedAtMillis = System.currentTimeMillis()
        )
    }
}
