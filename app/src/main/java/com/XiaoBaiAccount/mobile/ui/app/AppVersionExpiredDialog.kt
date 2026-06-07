package com.XiaoBaiAccount.mobile.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.BuildConfig
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog

@Composable
fun AppVersionExpiredDialog(
    state: AppState,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val requiredVersionCode = state.settings.appCurrentVersionCode
    if (requiredVersionCode <= 0 || BuildConfig.VERSION_CODE >= requiredVersionCode) {
        return
    }

    OverlayDialog(
        show = true,
        title = t("app.versionExpiredTitle"),
        summary = if (state.settings.appForceUpdate) t("app.forceUpdateSummary") else t("app.versionExpiredSummary"),
        onDismissRequest = onDismiss,
        content = {
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    text = if (state.settings.appForceUpdate) t("app.exit") else t("common.cancel"),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = t("app.downloadLatest"),
                    onClick = onDownload,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    )
}
