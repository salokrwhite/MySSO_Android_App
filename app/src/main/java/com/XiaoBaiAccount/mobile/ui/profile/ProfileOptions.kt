package com.XiaoBaiAccount.mobile.ui.profile

internal enum class ProfileEditField {
    DisplayName,
    Gender,
    Locale,
}

internal data class ProfileOption(val value: String, val label: String)

internal val GenderOptions = listOf(
    ProfileOption("", "common.notSet"),
    ProfileOption("male", "profile.genderMale"),
    ProfileOption("female", "profile.genderFemale"),
    ProfileOption("other", "profile.genderOther"),
)

internal val LocaleOptions = listOf(
    ProfileOption("zh-CN", "简体中文"),
    ProfileOption("zh-TW", "繁體中文"),
    ProfileOption("en-US", "English"),
    ProfileOption("ja-JP", "日本語"),
    ProfileOption("ko-KR", "한국어"),
    ProfileOption("fr-FR", "Français"),
    ProfileOption("de-DE", "Deutsch"),
    ProfileOption("es-419", "Español (América)"),
    ProfileOption("ru-RU", "Русский"),
)

internal fun List<ProfileOption>.labelFor(value: String): String {
    return firstOrNull { it.value == value }?.label ?: value.ifBlank { "common.notSet" }
}

internal fun List<ProfileOption>.withCurrentValue(value: String): List<ProfileOption> {
    if (value.isBlank() || any { it.value == value }) return this
    return listOf(ProfileOption(value, value)) + this
}
