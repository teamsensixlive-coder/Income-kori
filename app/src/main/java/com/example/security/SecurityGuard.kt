package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.example.BuildConfig
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.security.MessageDigest

enum class SecurityThreat {
    NONE,
    DEBUGGER_ATTACHED,
    APP_TAMPERED_DEBUGGABLE,
    HOOK_FRAMEWORK_DETECTED,
    ROOTED_DEVICE,
    INVALID_SIGNATURE,
}

data class SecurityCheckResult(
    val isBlocked: Boolean,
    val threat: SecurityThreat = SecurityThreat.NONE,
)

/**
 * Lightweight runtime anti-tampering and reverse-engineering shield.
 * Strictly enforces blocking ONLY in release builds (!BuildConfig.DEBUG)
 * so development builds and preview emulators continue running smoothly.
 */
object SecurityGuard {

    private val rootBinaryPaths = arrayOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/data/local/su",
        "/su/bin/su",
        "/system/app/Superuser.apk",
        "/sbin/.magisk",
    )

    private val rootPackages = arrayOf(
        "com.topjohnwu.magisk",
        "eu.chainfire.supersu",
        "com.koushikdutta.superuser",
        "com.noshufou.android.su",
        "com.thirdparty.superuser",
        "de.robv.android.xposed.installer",
        "org.meowcat.edxposed.manager",
        "org.lsposed.manager",
    )

    private val hookLibraryMarkers = arrayOf(
        "frida-agent",
        "frida-gadget",
        "libfrida",
        "xposedbridge",
        "libxposed",
        "substrate",
        "lsposed",
    )

    fun evaluate(context: Context): SecurityCheckResult {
        if (BuildConfig.DEBUG) {
            return SecurityCheckResult(isBlocked = false, threat = SecurityThreat.NONE)
        }

        if (isDebuggerAttached()) {
            return SecurityCheckResult(isBlocked = true, threat = SecurityThreat.DEBUGGER_ATTACHED)
        }

        if (isDebuggableFlagSet(context)) {
            return SecurityCheckResult(isBlocked = true, threat = SecurityThreat.APP_TAMPERED_DEBUGGABLE)
        }

        if (!hasValidSignature(context)) {
            return SecurityCheckResult(isBlocked = true, threat = SecurityThreat.INVALID_SIGNATURE)
        }

        if (isHookFrameworkPresent()) {
            return SecurityCheckResult(isBlocked = true, threat = SecurityThreat.HOOK_FRAMEWORK_DETECTED)
        }

        if (isDeviceRooted(context)) {
            return SecurityCheckResult(isBlocked = true, threat = SecurityThreat.ROOTED_DEVICE)
        }

        return SecurityCheckResult(isBlocked = false, threat = SecurityThreat.NONE)
    }

    private fun isDebuggerAttached(): Boolean =
        Debug.isDebuggerConnected() || Debug.waitingForDebugger()

    private fun isDebuggableFlagSet(context: Context): Boolean =
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private fun isDeviceRooted(context: Context): Boolean {
        val buildTags = Build.TAGS
        if (buildTags != null && buildTags.contains("test-keys")) {
            return true
        }
        if (rootBinaryPaths.any { path ->
                try {
                    File(path).exists()
                } catch (_: Exception) {
                    false
                }
            }
        ) {
            return true
        }
        val pm = context.packageManager
        return rootPackages.any { pkg ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun isHookFrameworkPresent(): Boolean {
        try {
            val mapsFile = File("/proc/self/maps")
            if (mapsFile.exists() && mapsFile.canRead()) {
                BufferedReader(FileReader(mapsFile)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val lower = line!!.lowercase()
                        if (hookLibraryMarkers.any { marker -> lower.contains(marker) }) {
                            return true
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore unreadable /proc entries
        }

        return try {
            throw RuntimeException("stack_probe")
        } catch (e: RuntimeException) {
            e.stackTrace.any { frame ->
                val cls = frame.className.lowercase()
                cls.contains("xposed") || cls.contains("substrate") || cls.contains("frida")
            }
        }
    }

    private fun hasValidSignature(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return false
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
            }
            if (signatures.isNullOrEmpty()) return false
            val certBytes = signatures.first().toByteArray()
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }
}
