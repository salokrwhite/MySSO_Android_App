package com.XiaoBaiAccount.mobile

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

enum class MySSOThemeMode(val value: Int, val label: String) {
    System(0, "settings.followSystem"),
    Light(1, "settings.light"),
    Dark(2, "settings.dark");

    companion object {
        fun fromValue(value: Int) = entries.firstOrNull { it.value == value } ?: System
    }
}

data class UiSettings(
    val themeMode: MySSOThemeMode = MySSOThemeMode.System,
    val monet: Boolean = false,
    val keyColor: Int = MySSOAccentColors.first().value,
    val blur: Boolean = true,
    val floatingBottomBar: Boolean = true,
    val liquidGlass: Boolean = true,
    val compactMode: Boolean = false,
    val listAnimation: Boolean = true,
)

data class AccentColorOption(
    val label: String,
    val value: Int,
)

val MySSOAccentColors = listOf(
    AccentColorOption("color.skyBlue", 0xFF03A9F4.toInt()),
    AccentColorOption("color.coralRed", 0xFFF44336.toInt()),
    AccentColorOption("color.pink", 0xFFE91E63.toInt()),
    AccentColorOption("color.purple", 0xFF9C27B0.toInt()),
    AccentColorOption("color.indigo", 0xFF3F51B5.toInt()),
    AccentColorOption("color.blue", 0xFF2196F3.toInt()),
    AccentColorOption("color.cyan", 0xFF00BCD4.toInt()),
    AccentColorOption("color.teal", 0xFF009688.toInt()),
    AccentColorOption("color.green", 0xFF4FAF50.toInt()),
    AccentColorOption("color.amber", 0xFFFFC107.toInt()),
    AccentColorOption("color.orange", 0xFFFF9800.toInt()),
    AccentColorOption("color.blueGray", 0xFF607D8F.toInt()),
)

class UiPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("mysso_ui", Context.MODE_PRIVATE)

    fun read(): UiSettings = UiSettings(
        themeMode = MySSOThemeMode.fromValue(prefs.getInt("theme_mode", MySSOThemeMode.System.value)),
        monet = prefs.getBoolean("monet", false),
        keyColor = prefs.getInt("key_color", MySSOAccentColors.first().value),
        blur = prefs.getBoolean("blur", true),
        floatingBottomBar = prefs.getBoolean("floating_bottom_bar", true),
        liquidGlass = prefs.getBoolean("liquid_glass", true),
        compactMode = prefs.getBoolean("compact_mode", false),
        listAnimation = prefs.getBoolean("list_animation", true),
    )

    fun update(transform: (UiSettings) -> UiSettings): UiSettings {
        return save(transform(read()))
    }

    fun save(settings: UiSettings): UiSettings {
        val next = settings
        prefs.edit()
            .putInt("theme_mode", next.themeMode.value)
            .putBoolean("monet", next.monet)
            .putInt("key_color", next.keyColor)
            .putBoolean("blur", next.blur)
            .putBoolean("floating_bottom_bar", next.floatingBottomBar)
            .putBoolean("liquid_glass", next.liquidGlass)
            .putBoolean("compact_mode", next.compactMode)
            .putBoolean("list_animation", next.listAnimation)
            .apply()
        return next
    }
}

@Composable
fun MySSOTheme(
    settings: UiSettings,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        MySSOThemeMode.System -> systemDark
        MySSOThemeMode.Light -> false
        MySSOThemeMode.Dark -> true
    }
    val schemeMode = when {
        settings.monet && settings.themeMode == MySSOThemeMode.System -> ColorSchemeMode.MonetSystem
        settings.monet && dark -> ColorSchemeMode.MonetDark
        settings.monet -> ColorSchemeMode.MonetLight
        settings.themeMode == MySSOThemeMode.System -> ColorSchemeMode.System
        dark -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
    }

    MiuixTheme(
        controller = ThemeController(
            schemeMode,
            keyColor = Color(settings.keyColor),
            isDark = dark,
        ),
    ) {
        CompositionLocalProvider(LocalMySSODarkTheme provides dark) {
            LaunchedEffect(dark) {
                val window = (context as? android.app.Activity)?.window ?: return@LaunchedEffect
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            content()
        }
    }
}

@Composable
@ReadOnlyComposable
fun isMySSODarkTheme(settings: UiSettings): Boolean {
    return when (settings.themeMode) {
        MySSOThemeMode.System -> isSystemInDarkTheme()
        MySSOThemeMode.Light -> false
        MySSOThemeMode.Dark -> true
    }
}

@Composable
@ReadOnlyComposable
fun isCurrentMySSODarkTheme(): Boolean = LocalMySSODarkTheme.current

private val LocalMySSODarkTheme = staticCompositionLocalOf { false }
