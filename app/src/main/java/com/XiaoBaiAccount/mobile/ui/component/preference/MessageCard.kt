package com.XiaoBaiAccount.mobile.ui.component.preference

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.i18n.t

@Composable
fun MessageCard(message: String, settings: UiSettings) {
    MiuixCard(settings) {
        PreferenceRow(Icons.Rounded.Info, t("common.notice"), t(message))
    }
}
