package com.example.data.security

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.KeyStore

data class SecurityAuditReport(
  val zeroInternetVerified: Boolean,
  val screenCaptureBlocked: Boolean,
  val keystoreActive: Boolean,
  val backupDisabled: Boolean,
  val rootSuspected: Boolean,
  val debugBuild: Boolean,
)

object SecurityAuditHelper {
  fun runAudit(context: Context, flagSecureApplied: Boolean): SecurityAuditReport {
    val pm = context.packageManager
    val pkgInfo =
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
          )
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
      } catch (_: Throwable) {
        null
      }

    val requested = pkgInfo?.requestedPermissions?.toList().orEmpty()
    val hasInternet =
      requested.any {
        it == Manifest.permission.INTERNET || it == Manifest.permission.ACCESS_NETWORK_STATE
      }

    val appFlags = context.applicationInfo.flags
    val backupDisabled = (appFlags and ApplicationInfo.FLAG_ALLOW_BACKUP) == 0
    val debugBuild = (appFlags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val keystoreActive =
      try {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        true
      } catch (_: Throwable) {
        false
      }

    return SecurityAuditReport(
      zeroInternetVerified = !hasInternet,
      screenCaptureBlocked = flagSecureApplied,
      keystoreActive = keystoreActive,
      backupDisabled = backupDisabled,
      rootSuspected = detectRootIndicators(),
      debugBuild = debugBuild,
    )
  }

  private fun detectRootIndicators(): Boolean {
    val suPaths =
      listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
      )
    if (suPaths.any { File(it).exists() }) return true
    val tags = Build.TAGS
    return tags != null && tags.contains("test-keys")
  }
}
