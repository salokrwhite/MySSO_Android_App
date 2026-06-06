package com.XiaoBaiAccount.mobile.ui.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.AppViewModel
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.data.SecureSessionStore
import com.XiaoBaiAccount.mobile.ui.component.preference.FieldRow
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixArrowPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixCard
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceList
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceRow
import com.XiaoBaiAccount.mobile.ui.i18n.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ProfileTab(state: AppState, vm: AppViewModel, settings: UiSettings) {
    val user = state.user ?: return
    var displayName by remember(user.displayName) { mutableStateOf(user.displayName) }
    var gender by remember(user.gender) { mutableStateOf(user.gender) }
    var locale by remember(user.preferredLocale) { mutableStateOf(user.preferredLocale) }
    var editingField by remember { mutableStateOf<ProfileEditField?>(null) }
    val genderLabel = t(remember(user.gender) { GenderOptions.labelFor(user.gender) })
    val localeLabel = remember(user.preferredLocale) { LocaleOptions.labelFor(user.preferredLocale) }
    Box(Modifier.fillMaxSize()) {
        PreferenceList(settings = settings, isRefreshing = state.loading, onRefresh = vm::refresh) {
            item {
                ProfileHeroCard(
                    title = user.displayName.ifBlank { user.email },
                    userId = user.id.ifBlank { t("common.unknown") },
                    avatarUrl = user.avatarUrl,
                )
            }
            item {
                MiuixCard(settings) {
                    PreferenceRow(Icons.Rounded.Mail, t("field.email"), user.email)
                    PreferenceRow(Icons.Rounded.Devices, t("profile.recentLoginIp"), user.lastDeviceIp.ifBlank { t("common.unknown") })
                }
            }
            item {
                MiuixCard(settings) {
                    MiuixArrowPreference(
                        icon = Icons.Rounded.Edit,
                        title = t("profile.displayName"),
                        summary = user.displayName.ifBlank { t("common.notSet") },
                        onClick = {
                            displayName = user.displayName
                            editingField = ProfileEditField.DisplayName
                        },
                    )
                    MiuixArrowPreference(
                        icon = Icons.Rounded.AccountCircle,
                        title = t("profile.gender"),
                        summary = genderLabel,
                        onClick = {
                            gender = user.gender
                            editingField = ProfileEditField.Gender
                        },
                    )
                    MiuixArrowPreference(
                        icon = Icons.Rounded.Language,
                        title = t("profile.preferredLanguage"),
                        summary = localeLabel,
                        onClick = {
                            locale = user.preferredLocale
                            editingField = ProfileEditField.Locale
                        },
                    )
                }
            }
        }

        when (editingField) {
            ProfileEditField.DisplayName -> ProfileEditDialog(
                title = t("profile.editDisplayName"),
                loading = state.loading,
                onDismiss = { editingField = null },
                onSave = {
                    editingField = null
                    vm.updateProfile(displayName, user.gender, user.preferredLocale)
                },
            ) {
                FieldRow(Icons.Rounded.Edit, t("profile.displayName")) {
                    TextField(displayName, { displayName = it }, modifier = Modifier.fillMaxWidth())
                }
            }

            ProfileEditField.Gender -> ProfileEditDialog(
                title = t("profile.selectGender"),
                loading = state.loading,
                onDismiss = { editingField = null },
                onSave = {
                    editingField = null
                    vm.updateProfile(user.displayName, gender, user.preferredLocale)
                },
            ) {
                ProfileOptionList(
                    options = GenderOptions.map { it.copy(label = t(it.label)) },
                    selectedValue = gender,
                    onSelected = { gender = it },
                )
            }

            ProfileEditField.Locale -> ProfileEditDialog(
                title = t("profile.selectLanguage"),
                loading = state.loading,
                onDismiss = { editingField = null },
                onSave = {
                    editingField = null
                    vm.updateProfile(user.displayName, user.gender, locale)
                },
            ) {
                ProfileOptionList(
                    options = LocaleOptions.withCurrentValue(locale),
                    selectedValue = locale,
                    onSelected = { locale = it },
                )
            }

            null -> Unit
        }
    }
}

@Composable
private fun ProfileHeroCard(
    title: String,
    userId: String,
    avatarUrl: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(avatarUrl = avatarUrl, title = title)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = MiuixTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("ID:", color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                Text(
                    formatProfileId(userId),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

private fun formatProfileId(value: String): String {
    val parts = value.split("-")
    return if (parts.size == 5) {
        "${parts[0]}-${parts[1]}-${parts[2]}\n${parts[3]}-${parts[4]}"
    } else {
        value.chunked(20).joinToString("\n")
    }
}

@Composable
private fun ProfileAvatar(avatarUrl: String, title: String) {
    val context = LocalContext.current
    val apiBase = remember(context) { SecureSessionStore(context).apiBase }
    val resolvedUrl = remember(apiBase, avatarUrl) { resolveAvatarUrl(apiBase, avatarUrl) }
    var bitmap by remember(resolvedUrl) { mutableStateOf(avatarBitmapCache[resolvedUrl]) }
    LaunchedEffect(resolvedUrl) {
        if (resolvedUrl.isNotBlank() && bitmap == null && !failedAvatarUrls.contains(resolvedUrl)) {
            bitmap = loadAvatarBitmap(resolvedUrl)
        }
    }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(Icons.Rounded.Badge, contentDescription = title, tint = MiuixTheme.colorScheme.primary)
        }
    }
}

private fun resolveAvatarUrl(apiBase: String, rawUrl: String): String {
    val value = rawUrl.trim()
    if (value.isBlank()) return ""
    if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("data:")) return value
    val origin = apiBase.trimEnd('/').removeSuffix("/api")
    return "$origin/${value.trimStart('/')}"
}

private val avatarBitmapCache = mutableStateMapOf<String, Bitmap>()
private val failedAvatarUrls = mutableSetOf<String>()
private val avatarHttpClient = OkHttpClient()

private suspend fun loadAvatarBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = if (url.startsWith("data:")) {
            decodeDataUrlBitmap(url)
        } else {
            val response = avatarHttpClient.newCall(Request.Builder().url(url).build()).execute()
            response.use {
                if (!it.isSuccessful) return@runCatching null
                BitmapFactory.decodeStream(it.body.byteStream())
            }
        }
        if (bitmap != null) {
            avatarBitmapCache[url] = bitmap
        } else {
            failedAvatarUrls.add(url)
        }
        bitmap
    }.getOrElse {
        failedAvatarUrls.add(url)
        null
    }
}

private fun decodeDataUrlBitmap(dataUrl: String): Bitmap? {
    val base64 = dataUrl.substringAfter(",", missingDelimiterValue = "").takeIf { it.isNotBlank() } ?: return null
    val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}
