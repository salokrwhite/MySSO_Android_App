package com.XiaoBaiAccount.mobile.ui.login

import java.util.Locale

data class CountryOption(val code: String, val label: String)

private val countryCodes = listOf(
    "AE", "AF", "AL", "DZ", "AW", "AZ", "AR", "AM", "AS", "AD", "AO", "AI", "AG", "AU", "AT", "AQ",
    "BS", "BH", "BD", "BB", "BY", "BE", "BZ", "BJ", "BM", "BT", "BO", "BA", "BW", "BV", "BR", "IO",
    "BN", "BG", "BF", "BI", "KH", "CM", "CA", "CV", "KY", "CF", "TD", "CL", "CX", "CC", "CO", "KM",
    "CG", "CD", "CK", "CR", "HR", "CU", "CY", "CZ", "DK", "DJ", "DM", "DO", "EC", "EG", "SV", "GQ",
    "ER", "EE", "ET", "FO", "FJ", "FI", "FR", "GF", "PF", "TF", "GA", "GM", "GE", "DE", "GH", "GI",
    "GR", "GL", "GD", "GP", "GU", "GT", "GG", "GN", "GW", "GY", "HT", "HM", "VA", "HN", "HU", "IS",
    "IN", "ID", "IR", "IQ", "IE", "IM", "IL", "IT", "JM", "JP", "JE", "JO", "KZ", "KE", "KI", "KP",
    "KR", "KW", "KG", "LA", "LV", "LB", "LS", "LR", "LY", "LI", "LT", "LU", "MK", "MG", "MW", "MY",
    "MV", "ML", "MT", "MH", "MQ", "MR", "MU", "YT", "MX", "FM", "MD", "MC", "MN", "ME", "MS", "MA",
    "MZ", "MM", "NA", "NR", "NP", "NL", "AN", "NC", "NZ", "NI", "NE", "NG", "NU", "NF", "MP", "NO",
    "OM", "PK", "PW", "PS", "PA", "PG", "PY", "PE", "PH", "PN", "PL", "PT", "PR", "QA", "RE", "RO",
    "RU", "RW", "SH", "KN", "LC", "PM", "VC", "WS", "SM", "ST", "SA", "SN", "RS", "SC", "SL", "SG",
    "SK", "SI", "SB", "SO", "ZA", "GS", "SS", "ES", "LK", "SD", "SR", "SJ", "SZ", "SE", "CH", "SY",
    "TJ", "TZ", "TH", "TL", "TG", "TK", "TO", "TT", "TN", "TR", "TM", "TC", "TV", "US", "UM", "VI",
    "UG", "UA", "UY", "UZ", "GB", "VU", "VE", "VN", "VG", "WF", "EH", "YE", "ZM", "ZW", "CN", "MO",
    "TW", "HK",
)

private val zhHansCountryLabelOverrides = mapOf(
    "AN" to "荷属安的列斯",
    "EH" to "西撒哈拉",
    "UM" to "美国本土外小岛屿",
)

fun getCountryOptions(): List<CountryOption> {
    val displayLocale = if (Locale.getDefault().language.equals("zh", ignoreCase = true)) {
        Locale.SIMPLIFIED_CHINESE
    } else {
        Locale.ENGLISH
    }
    return countryCodes.map { code ->
        CountryOption(code = code, label = buildCountryLabel(displayLocale, code))
    }
}

private fun buildCountryLabel(locale: Locale, code: String): String {
    if (locale.language == "zh") {
        zhHansCountryLabelOverrides[code]?.let { return it }
    }
    val label = Locale.Builder().setRegion(code).build().getDisplayCountry(locale).takeIf { it.isNotBlank() }
    return label ?: code
}
