package com.XiaoBaiAccount.mobile.risk

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.XiaoBaiAccount.mobile.BuildConfig
import com.XiaoBaiAccount.mobile.security.AppHardening
import com.XiaoBaiAccount.mobile.security.NativeHardening
import okhttp3.Interceptor
import okhttp3.Response
import java.security.MessageDigest

data class RiskSnapshot(
    val score: Int,
    val level: String,
    val fingerprint: String,
    val signals: List<String>,
)

class RiskHeaderInterceptor(context: Context) : Interceptor {
    private val appContext = context.applicationContext
    private val snapshot by lazy { DeviceRiskCollector.collect(appContext) }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val next = request.newBuilder()
            .header("X-Client-Type", "app")
            .header("X-Device-Risk-Score", snapshot.score.toString())
            .header("X-Device-Risk-Level", snapshot.level)
            .header("X-Device-Fingerprint", snapshot.fingerprint)
            .header("X-Device-Risk-Signals", snapshot.signals.joinToString(","))
            .build()
        return chain.proceed(next)
    }
}

object DeviceRiskCollector {
    fun collect(context: Context): RiskSnapshot {
        val signals = linkedSetOf<String>()
        var score = 0
        val flags = nativeFlags(context)
        fun add(condition: Boolean, signal: String, weight: Int) {
            if (condition) {
                signals += signal
                score += weight
            }
        }
        add(flags and (1 shl 0) != 0 || flags and (1 shl 1) != 0, "debugger_attached", 25)
        add(flags and (1 shl 2) != 0, "root_detected", 25)
        add(flags and (1 shl 3) != 0, "package_mismatch", 30)
        add(flags and (1 shl 4) != 0, "signature_mismatch", 30)
        add(flags and (1 shl 5) != 0 && !BuildConfig.DEBUG, "unknown_installer", 15)
        add(flags and (1 shl 6) != 0, "native_lib_missing", 15)
        add(flags and (1 shl 7) != 0, "native_lib_unexpected_path", 15)
        add(isProbablyEmulator(), "emulator_detected", 20)
        add(isVpnActive(context), "vpn_active", 10)
        add(isProxySet(), "proxy_set", 10)
        add(isDeveloperModeEnabled(context), "dev_mode_on", 5)
        add(isUsbDebugEnabled(context), "usb_debug_on", 5)
        val cappedScore = score.coerceIn(0, 100)
        return RiskSnapshot(
            score = cappedScore,
            level = when {
                cappedScore >= 80 -> "critical"
                cappedScore >= 60 -> "high"
                cappedScore >= 30 -> "medium"
                else -> "low"
            },
            fingerprint = fingerprint(context),
            signals = signals.toList(),
        )
    }

    private fun nativeFlags(context: Context): Int {
        val packageName = context.packageName
        val signatures = AppHardening.certificateSha256Digests(context, packageName)
        val installer = AppHardening.installerPackageName(context, packageName)
        val sourceDir = context.applicationInfo.sourceDir.orEmpty()
        return NativeHardening.check(packageName, signatures, installer, sourceDir)
    }

    private fun fingerprint(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val raw = listOf(
            androidId,
            Build.BRAND,
            Build.MODEL,
            Build.DEVICE,
            Build.MANUFACTURER,
            Build.PRODUCT,
            Build.HARDWARE,
            Build.VERSION.SDK_INT.toString(),
            Build.FINGERPRINT,
        ).joinToString("|")
        return sha256(raw)
    }

    private fun isProbablyEmulator(): Boolean {
        val joined = listOf(Build.FINGERPRINT, Build.MODEL, Build.BRAND, Build.DEVICE, Build.PRODUCT, Build.HARDWARE)
            .joinToString("|")
            .lowercase()
        return listOf("generic", "emulator", "sdk_gphone", "goldfish", "ranchu").any { joined.contains(it) }
    }

    private fun isVpnActive(context: Context): Boolean {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = connectivity.activeNetwork ?: return false
        return connectivity.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    }

    private fun isProxySet(): Boolean {
        val host = System.getProperty("http.proxyHost").orEmpty()
        val port = System.getProperty("http.proxyPort").orEmpty()
        return host.isNotBlank() && port.isNotBlank()
    }

    private fun isDeveloperModeEnabled(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0

    private fun isUsbDebugEnabled(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) != 0

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
