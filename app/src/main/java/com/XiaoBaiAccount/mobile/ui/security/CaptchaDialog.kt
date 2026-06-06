package com.XiaoBaiAccount.mobile.ui.security

import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.CaptchaUiChallenge
import com.XiaoBaiAccount.mobile.data.CaptchaPayload
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.overlay.OverlayDialog

@Composable
fun CaptchaDialog(
    challenge: CaptchaUiChallenge?,
    onConfirm: (CaptchaPayload) -> Unit,
    onCancel: () -> Unit,
) {
    if (challenge == null) return
    var captcha by remember(challenge.ticket) { mutableStateOf("") }
    val bitmap = remember(challenge.image) { decodeCaptchaImage(challenge.image) }
    OverlayDialog(
        show = true,
        title = t("captcha.securityVerification"),
        summary = t("captcha.summary"),
        onDismissRequest = onCancel,
        content = {
            Column {
                if (bitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(androidx.compose.ui.graphics.Color.White)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = t("captcha.imageCaptcha"),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    Text(t("captcha.loadFailed"), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(12.dp))
                TextField(captcha, { captcha = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                CaptchaConfirmButton(
                    text = t("common.confirm"),
                    enabled = captcha.isNotBlank(),
                    onClick = {
                        onConfirm(
                            CaptchaPayload(
                                captcha = captcha,
                                ticket = challenge.ticket,
                                challenge = challenge.challenge,
                                sign = challenge.sign,
                            )
                        )
                    },
                )
            }
        },
    )
}

@Composable
private fun CaptchaConfirmButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val backgroundColor = if (enabled) MiuixTheme.colorScheme.primary else Color(0xFFEFEFEF)
    val contentColor = if (enabled) MiuixTheme.colorScheme.onPrimary else Color(0xFF666666)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = contentColor)
    }
}

private fun decodeCaptchaImage(dataUrl: String): android.graphics.Bitmap? {
    return runCatching {
        val base64 = dataUrl.substringAfter("base64,", dataUrl)
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
