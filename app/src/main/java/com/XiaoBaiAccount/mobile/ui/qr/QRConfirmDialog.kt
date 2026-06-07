package com.XiaoBaiAccount.mobile.ui.qr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog

@Composable
fun QRConfirmDialog(state: AppState, onConfirm: (Boolean) -> Unit) {
    val payload = state.qrPayload ?: return
    val versionExpired = state.settings.appCurrentVersionCode > 0 &&
        com.XiaoBaiAccount.mobile.BuildConfig.VERSION_CODE < state.settings.appCurrentVersionCode &&
        state.settings.appForceUpdate
    OverlayDialog(
        show = true,
        title = if (versionExpired) t("app.versionExpiredTitle") else t("qr.confirmWebSignIn"),
        summary = if (versionExpired) {
            t("app.versionExpiredSummary")
        } else {
            t(state.qrMessage).ifBlank { "${t("qr.confirmSummary")}\n${payload.expiresAt}" }
        },
        onDismissRequest = { onConfirm(false) },
        content = {
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(
                    text = t("common.cancel"),
                    onClick = { onConfirm(false) },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = if (versionExpired) t("app.downloadLatest") else t("qr.confirmSignIn"),
                    onClick = { onConfirm(true) },
                    modifier = Modifier.weight(1f),
                )
            }
        },
    )
}
