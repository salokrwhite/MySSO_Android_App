package com.XiaoBaiAccount.mobile.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

private val LocalAppLocale = staticCompositionLocalOf { "zh-CN" }

@Composable
fun AppI18nProvider(locale: String?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppLocale provides normalizeLocale(locale)) {
        content()
    }
}

@Composable
@ReadOnlyComposable
fun t(text: String): String {
    return translate(text, LocalAppLocale.current)
}

@Composable
@ReadOnlyComposable
fun isCurrentChineseLocale(): Boolean {
    return LocalAppLocale.current.startsWith("zh")
}

@Composable
@ReadOnlyComposable
fun currentAppLocale(): String {
    return LocalAppLocale.current
}

fun translate(text: String, locale: String): String {
    return translations[locale]?.get(text)
        ?: translations[locale.substringBefore('-')]?.get(text)
        ?: translations["en-US"]?.get(text)
        ?: text
}

private fun normalizeLocale(locale: String?): String {
    val value = locale?.trim().takeUnless { it.isNullOrBlank() }
        ?: Locale.getDefault().toLanguageTag()
    return when {
        value.equals("zh", ignoreCase = true) -> "zh-CN"
        value.equals("zh-CN", ignoreCase = true) -> "zh-CN"
        value.equals("zh-Hans", ignoreCase = true) -> "zh-CN"
        value.equals("zh-TW", ignoreCase = true) -> "zh-TW"
        value.equals("zh-HK", ignoreCase = true) -> "zh-TW"
        value.equals("zh-Hant", ignoreCase = true) -> "zh-TW"
        value.startsWith("en", ignoreCase = true) -> "en-US"
        value.startsWith("ja", ignoreCase = true) -> "ja-JP"
        value.startsWith("ko", ignoreCase = true) -> "ko-KR"
        value.startsWith("fr", ignoreCase = true) -> "fr-FR"
        value.startsWith("de", ignoreCase = true) -> "de-DE"
        value.startsWith("es", ignoreCase = true) -> "es-419"
        value.startsWith("ru", ignoreCase = true) -> "ru-RU"
        else -> "en-US"
    }
}

internal val translations = mapOf(
    "zh-CN" to zhCnTranslations,
    "en-US" to enUsTranslations,
    "zh-TW" to zhTwTranslations,
    "ja-JP" to jaJpTranslations,
    "ko-KR" to koKrTranslations,
    "fr-FR" to frFrTranslations,
    "de-DE" to deDeTranslations,
    "es-419" to es419Translations,
    "ru-RU" to ruRuTranslations,
)
