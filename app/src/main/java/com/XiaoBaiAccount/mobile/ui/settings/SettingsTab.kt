package com.XiaoBaiAccount.mobile.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixArrowPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixCard
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceList
import com.XiaoBaiAccount.mobile.ui.i18n.t

private enum class SettingsPage {
    Home,
    Theme,
    About,
}

@Composable
fun SettingsTab(
    settings: UiSettings,
    onUpdateSettings: ((UiSettings) -> UiSettings) -> Unit,
    onCheckUpdate: () -> Unit,
) {
    var currentPage by remember { mutableStateOf(SettingsPage.Home) }
    BackHandler(enabled = currentPage != SettingsPage.Home) { currentPage = SettingsPage.Home }
    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            if (targetState.ordinal > initialState.ordinal) {
                val enter = slideInHorizontally(initialOffsetX = { it })
                val exit = slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut()
                enter togetherWith exit
            } else {
                val enter = slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn()
                val exit = scaleOut(targetScale = 0.9f) + fadeOut()
                enter togetherWith exit
            }
        },
        label = "SettingsPageTransition",
    ) { page ->
        when (page) {
            SettingsPage.Home -> SettingsHome(
                settings = settings,
                onOpenTheme = { currentPage = SettingsPage.Theme },
                onOpenAbout = { currentPage = SettingsPage.About },
            )

            SettingsPage.Theme -> ThemeSettingsContent(
                settings = settings,
                onUpdate = onUpdateSettings,
            )

            SettingsPage.About -> AboutSettingsContent(settings = settings, onCheckUpdate = onCheckUpdate)
        }
    }
}

@Composable
private fun SettingsHome(
    settings: UiSettings,
    onOpenTheme: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    PreferenceList(settings = settings) {
        item {
            MiuixCard(settings) {
                MiuixArrowPreference(
                    icon = Icons.Rounded.Palette,
                    title = t("settings.themeTitle"),
                    summary = t("settings.themeSummary"),
                    onClick = onOpenTheme,
                )
                MiuixArrowPreference(
                    icon = Icons.Rounded.Info,
                    title = t("settings.aboutTitle"),
                    onClick = onOpenAbout,
                )
            }
        }
    }
}
