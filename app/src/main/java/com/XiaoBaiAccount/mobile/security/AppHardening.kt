package com.XiaoBaiAccount.mobile.security

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.XiaoBaiAccount.mobile.BuildConfig
import java.security.MessageDigest

object AppHardening {
    private const val TAG = "MySSOHardening"

    fun enforce(application: Application) {
        if (BuildConfig.DEBUG) return
        val packageName = application.packageName
        val signatures = certificateSha256Digests(application, packageName)
        val installer = installerPackageName(application, packageName)
        val sourceDir = application.applicationInfo.sourceDir.orEmpty()
        val flags = NativeHardening.check(packageName, signatures, installer, sourceDir)
        if (flags != 0) {
            Log.w(TAG, "Runtime risk signal detected: ${NativeHardening.describe(flags).joinToString(",")}")
        }
    }

    internal fun certificateSha256Digests(context: android.content.Context, packageName: String): Array<String> {
        return runCatching {
            val packageManager = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                if (signingInfo == null) {
                    emptyArray()
                } else if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
            }
            signatures.orEmpty().map { signature ->
                MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).toHex()
            }.toTypedArray()
        }.getOrElse { error ->
            Log.w(TAG, "Unable to inspect app signature", error)
            emptyArray()
        }
    }

    internal fun installerPackageName(context: android.content.Context, packageName: String): String {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(packageName).installingPackageName.orEmpty()
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(packageName).orEmpty()
            }
        }.getOrElse { "" }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it) }
}

object NativeHardening {
    private const val TAG = "MySSONativeHardening"
    private var loaded = false

    init {
        loaded = runCatching {
            System.loadLibrary("mysso_hardening")
        }.onFailure { error ->
            Log.w(TAG, "Native hardening library is unavailable", error)
        }.isSuccess
    }

    fun check(
        packageName: String,
        signatureSha256Digests: Array<String>,
        installerPackageName: String,
        sourceDir: String,
    ): Int {
        if (!loaded) return NATIVE_LIB_MISSING
        return runCatching {
            checkNative(packageName, signatureSha256Digests, installerPackageName, sourceDir)
        }.getOrElse { error ->
            Log.w(TAG, "Native hardening check failed", error)
            NATIVE_LIB_MISSING
        }
    }

    fun describe(flags: Int): Array<String> {
        if (!loaded) return arrayOf("native_lib_missing")
        return runCatching { describeNative(flags) }.getOrElse { arrayOf("native_check_failed") }
    }

    private external fun checkNative(
        packageName: String,
        signatureSha256Digests: Array<String>,
        installerPackageName: String,
        sourceDir: String,
    ): Int

    private external fun describeNative(flags: Int): Array<String>

    private const val NATIVE_LIB_MISSING = 1 shl 6
}
