package com.XiaoBaiAccount.mobile

import android.content.Context

class GuestLocaleStore(context: Context) {
    private val prefs = context.getSharedPreferences("guest_locale", Context.MODE_PRIVATE)

    fun read(): String {
        return prefs.getString(KEY_LOCALE, "") ?: ""
    }

    fun save(locale: String): String {
        prefs.edit().putString(KEY_LOCALE, locale).apply()
        return locale
    }

    private companion object {
        const val KEY_LOCALE = "locale"
    }
}
