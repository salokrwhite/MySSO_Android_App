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
    OverlayDialog(
        show = true,
        title = t("qr.confirmWebSignIn"),
        summary = t(state.qrMessage).ifBlank { "${t("qr.confirmSummary")}\n${payload.expiresAt}" },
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
                    text = t("qr.confirmSignIn"),
                    onClick = { onConfirm(true) },
                    modifier = Modifier.weight(1f),
                )
            }
        },
    )
}
