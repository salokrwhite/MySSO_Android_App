package com.XiaoBaiAccount.mobile.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.MySSOAccentColors
import com.XiaoBaiAccount.mobile.MySSOThemeMode
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixCard
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixSwitchPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceList
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ThemeSettingsScreen(
    settings: UiSettings,
    onBack: () -> Unit,
    onUpdate: ((UiSettings) -> UiSettings) -> Unit,
) {
    BackHandler(onBack = onBack)
    val scrollBehavior = MiuixScrollBehavior()
    Scaffold(
        topBar = {
            TopAppBar(
                title = t("settings.themeTitle"),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("common.back"), tint = MiuixTheme.colorScheme.onBackground)
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        popupHost = {},
        contentWindowInsets = WindowInsets.navigationBars,
    ) { padding ->
        ThemeSettingsContent(
            settings = settings,
            onUpdate = onUpdate,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
fun ThemeSettingsContent(
    settings: UiSettings,
    onUpdate: ((UiSettings) -> UiSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    PreferenceList(modifier, settings) {
        item {
            TabRow(
                tabs = MySSOThemeMode.entries.map { t(it.label) },
                selectedTabIndex = settings.themeMode.value,
                onTabSelected = { index ->
                    onUpdate { it.copy(themeMode = MySSOThemeMode.fromValue(index)) }
                },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        item {
            MiuixCard(settings) {
                MiuixSwitchPreference(
                    icon = Icons.Rounded.Wallpaper,
                    title = t("settings.enableMonet"),
                    summary = t("settings.enableMonetSummary"),
                    checked = settings.monet,
                    onCheckedChange = { enabled -> onUpdate { it.copy(monet = enabled) } },
                )
                OverlayDropdownPreference(
                    title = t("settings.accentColor"),
                    items = MySSOAccentColors.map { t(it.label) },
                    startAction = {
                        Icon(
                            Icons.Rounded.ColorLens,
                            modifier = Modifier.padding(end = 6.dp),
                            contentDescription = t("settings.accentColor"),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    },
                    selectedIndex = MySSOAccentColors.indexOfFirst { it.value == settings.keyColor }.coerceAtLeast(0),
                    onSelectedIndexChange = { index ->
                        val color = MySSOAccentColors.getOrNull(index) ?: return@OverlayDropdownPreference
                        onUpdate { it.copy(monet = false, keyColor = color.value) }
                    },
                )
            }
        }
        item {
            MiuixCard(settings) {
                MiuixSwitchPreference(
                    icon = Icons.Rounded.Style,
                    title = t("settings.blur"),
                    summary = t("settings.blurSummary"),
                    checked = settings.blur,
                    onCheckedChange = { enabled -> onUpdate { it.copy(blur = enabled) } },
                )
                MiuixSwitchPreference(
                    icon = Icons.Rounded.Widgets,
                    title = t("settings.floatingBottomBar"),
                    summary = t("settings.floatingBottomBarSummary"),
                    checked = settings.floatingBottomBar,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(floatingBottomBar = enabled, liquidGlass = if (enabled) it.liquidGlass else false) }
                    },
                )
                AnimatedVisibility(visible = settings.floatingBottomBar) {
                    Column {
                        MiuixSwitchPreference(
                            icon = Icons.Rounded.SettingsSuggest,
                            title = t("settings.liquidGlass"),
                            summary = t("settings.liquidGlassSummary"),
                            checked = settings.liquidGlass,
                            onCheckedChange = { enabled -> onUpdate { it.copy(liquidGlass = enabled) } },
                        )
                    }
                }
            }
        }
        item {
            MiuixCard(settings) {
                MiuixSwitchPreference(
                    icon = Icons.Rounded.ViewCompact,
                    title = t("settings.compactLayout"),
                    summary = t("settings.compactLayoutSummary"),
                    checked = settings.compactMode,
                    onCheckedChange = { enabled -> onUpdate { it.copy(compactMode = enabled) } },
                )
                MiuixSwitchPreference(
                    icon = Icons.Rounded.Speed,
                    title = t("settings.listAnimation"),
                    summary = t("settings.listAnimationSummary"),
                    checked = settings.listAnimation,
                    onCheckedChange = { enabled -> onUpdate { it.copy(listAnimation = enabled) } },
                )
            }
        }
    }
}
