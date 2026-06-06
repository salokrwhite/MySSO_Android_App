package com.XiaoBaiAccount.mobile.ui.consents

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.data.SecureSessionStore
import com.XiaoBaiAccount.mobile.data.Consent
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixCard
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceRow
import com.XiaoBaiAccount.mobile.ui.component.preference.PrimaryActionButton
import com.XiaoBaiAccount.mobile.ui.i18n.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ConsentCard(consent: Consent, onRevoke: () -> Unit, settings: UiSettings) {
    var showDetails by remember { mutableStateOf(false) }
    var showRevokeConfirm by remember { mutableStateOf(false) }
    MiuixCard(settings) {
        ConsentAppRow(
            consent = consent,
            title = consent.appName.ifBlank { consent.clientId },
            summary = t("consents.tapForScopes"),
            onClick = { showDetails = true },
        )
        PreferenceRow(Icons.Rounded.Devices, t("consents.authorizedAt"), consent.createdAt.ifBlank { t("common.unknown") })
        PrimaryActionButton(
            onClick = { showRevokeConfirm = true },
            text = t("consents.revoke"),
            icon = Icons.Rounded.RemoveCircle,
        )
    }
    if (showDetails) {
        ConsentDetailsDialog(
            consent = consent,
            onDismiss = { showDetails = false },
        )
    }
    if (showRevokeConfirm) {
        RevokeConsentDialog(
            appName = consent.appName.ifBlank { consent.clientId },
            onDismiss = { showRevokeConfirm = false },
            onConfirm = {
                showRevokeConfirm = false
                onRevoke()
            },
        )
    }
}

@Composable
private fun ConsentAppRow(
    consent: Consent,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConsentAppIcon(consent.iconUrl, title)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = MiuixTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(summary, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ConsentDetailsDialog(
    consent: Consent,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        MiuixCard(UiSettings()) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                PreferenceRow(Icons.Rounded.Badge, consent.appName.ifBlank { consent.clientId }, consent.clientId)
                PreferenceRow(Icons.Rounded.Devices, t("consents.authorizedAt"), consent.createdAt.ifBlank { t("common.unknown") })
                if (consent.scopes.isEmpty()) {
                    PreferenceRow(Icons.Rounded.Key, t("consents.scopeDetails"), t("consents.noScopes"))
                } else {
                    consent.scopes.forEach { scope ->
                        val detail = remember(scope) { scopeDetail(scope) }
                        ScopeRow(title = t(detail.titleKey), summary = t(detail.descriptionKey))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(text = t("common.confirm"), onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
private fun RevokeConsentDialog(
    appName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        MiuixCard(UiSettings()) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                DialogTextBlock(
                    icon = Icons.Rounded.RemoveCircle,
                    title = t("consents.revokeConfirmTitle"),
                    summary = t("consents.revokeConfirmSummary") + " $appName",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    TextButton(text = t("common.cancel"), onClick = onDismiss)
                    TextButton(text = t("consents.revoke"), onClick = onConfirm)
                }
            }
        }
    }
}

@Composable
private fun ScopeRow(title: String, summary: String) {
    DialogTextBlock(
        icon = Icons.Rounded.Key,
        title = title,
        summary = summary,
    )
}

@Composable
private fun DialogTextBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    summary: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = MiuixTheme.colorScheme.onBackground)
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    lineHeight = 22.sp,
                )
            }
        }
    }
}

private data class ScopeDetail(
    val titleKey: String,
    val descriptionKey: String,
)

private fun scopeDetail(scope: String): ScopeDetail = when (scope) {
    "openid" -> ScopeDetail("consents.scopeOpenIdTitle", "consents.scopeOpenIdDesc")
    "profile" -> ScopeDetail("consents.scopeProfileTitle", "consents.scopeProfileDesc")
    "email" -> ScopeDetail("consents.scopeEmailTitle", "consents.scopeEmailDesc")
    "phone" -> ScopeDetail("consents.scopePhoneTitle", "consents.scopePhoneDesc")
    "gateway.read" -> ScopeDetail("consents.scopeGatewayReadTitle", "consents.scopeGatewayReadDesc")
    else -> ScopeDetail("consents.scopeCustomTitle", "consents.scopeCustomDesc")
}

@Composable
private fun ConsentAppIcon(iconUrl: String, title: String) {
    val context = LocalContext.current
    val resolvedUrl = remember(iconUrl) {
        resolveIconUrl(SecureSessionStore(context).apiBase, iconUrl)
    }
    var bitmap by remember(resolvedUrl) { mutableStateOf(iconBitmapCache[resolvedUrl]) }
    LaunchedEffect(resolvedUrl) {
        if (resolvedUrl.isNotBlank() && bitmap == null && !failedIconUrls.contains(resolvedUrl)) {
            bitmap = loadIconBitmap(resolvedUrl)
        }
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(Icons.Rounded.Widgets, contentDescription = title, tint = MiuixTheme.colorScheme.primary)
        }
    }
}

private fun resolveIconUrl(apiBase: String, rawUrl: String): String {
    val value = rawUrl.trim()
    if (value.isBlank()) return ""
    if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("data:")) return value
    val origin = apiBase.trimEnd('/').removeSuffix("/api")
    return "$origin/${value.trimStart('/')}"
}

private val iconBitmapCache = mutableStateMapOf<String, Bitmap>()
private val failedIconUrls = mutableSetOf<String>()
private val iconHttpClient = OkHttpClient()

private suspend fun loadIconBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = if (url.startsWith("data:")) {
            decodeDataUrlBitmap(url)
        } else {
            val response = iconHttpClient.newCall(Request.Builder().url(url).build()).execute()
            response.use {
                if (!it.isSuccessful) return@runCatching null
                BitmapFactory.decodeStream(it.body.byteStream())
            }
        }
        if (bitmap != null) {
            iconBitmapCache[url] = bitmap
        } else {
            failedIconUrls.add(url)
        }
        bitmap
    }.getOrElse {
        failedIconUrls.add(url)
        null
    }
}

private fun decodeDataUrlBitmap(dataUrl: String): Bitmap? {
    val base64 = dataUrl.substringAfter(",", missingDelimiterValue = "").takeIf { it.isNotBlank() } ?: return null
    val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
