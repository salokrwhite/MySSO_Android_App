@file:Suppress("DEPRECATION")

package com.XiaoBaiAccount.mobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.XiaoBaiAccount.mobile.BuildConfig

class SecureSessionStore(context: Context) {
    val appContext: Context = context.applicationContext
    private val prefs = createSecurePrefs(context)
    val deviceKeyStore = DeviceKeyStore(appContext)

    val apiBase: String
        get() = normalizeApiBase(BuildConfig.DEFAULT_API_BASE)

    var sessionCookie: String
        get() = prefs.getString("session_cookie", "").orEmpty()
        set(value) = prefs.edit().putString("session_cookie", value).apply()

    init {
        prefs.edit().remove("api_base").apply()
    }

    fun clearSession() {
        prefs.edit().remove("session_cookie").apply()
    }

    private fun createSecurePrefs(context: Context): SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "mysso_secure_session",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private fun normalizeApiBase(value: String): String {
        val trimmed = value.trim().trimEnd('/')
        return if (trimmed.endsWith("/api")) trimmed else "$trimmed/api"
    }
}
