package com.XiaoBaiAccount.mobile.ui.security

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Password
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.AppViewModel
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.component.preference.FieldRow
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixArrowPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixCard
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixDropdownPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixSwitchPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceList
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceRow
import com.XiaoBaiAccount.mobile.ui.component.preference.PrimaryActionButton
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class SecurityPage {
    Home,
    Email,
    Password,
    Mfa,
}

@Composable
fun SecurityTab(state: AppState, vm: AppViewModel, settings: UiSettings) {
    val user = state.user ?: return
    var currentPage by remember { mutableStateOf(SecurityPage.Home) }
    fun openPage(page: SecurityPage) {
        vm.clearMessage()
        currentPage = page
    }
    fun backHome() {
        vm.clearMessage()
        currentPage = SecurityPage.Home
    }

    BackHandler(enabled = currentPage != SecurityPage.Home) { backHome() }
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
        label = "SecurityPageTransition",
    ) { page ->
        when (page) {
            SecurityPage.Home -> SecurityHome(
                state = state,
                onRefresh = vm::refresh,
                settings = settings,
                onOpenEmail = { openPage(SecurityPage.Email) },
                onOpenPassword = { openPage(SecurityPage.Password) },
                onOpenMfa = { openPage(SecurityPage.Mfa) },
            )

            SecurityPage.Email -> SecurityEmailPage(
                state = state,
                settings = settings,
                onLoadCaptcha = { email -> vm.loadCaptcha("email_code", "change_email", email) },
                onSave = vm::updateEmail,
            )

            SecurityPage.Password -> SecurityPasswordPage(
                state = state,
                settings = settings,
                onSave = vm::updatePassword,
            )

            SecurityPage.Mfa -> SecurityMfaPage(
                state = state,
                settings = settings,
                onLoadCaptcha = { currentPassword -> vm.loadCaptcha("current_mfa", "mfa_login", user.id, currentPassword = currentPassword) },
                onSave = vm::updateMfa,
            )
        }
    }
}

@Composable
private fun SecurityHome(
    state: AppState,
    onRefresh: () -> Unit,
    settings: UiSettings,
    onOpenEmail: () -> Unit,
    onOpenPassword: () -> Unit,
    onOpenMfa: () -> Unit,
) {
    val user = state.user ?: return
    PreferenceList(settings = settings, isRefreshing = state.loading, onRefresh = onRefresh) {
        item {
            MiuixCard(settings) {
                MiuixArrowPreference(
                    icon = Icons.Rounded.Mail,
                    title = t("security.email"),
                    summary = user.email.ifBlank { t("common.notSet") },
                    onClick = onOpenEmail,
                )
                MiuixArrowPreference(
                    icon = Icons.Rounded.Password,
                    title = t("security.changePassword"),
                    summary = t("security.changePasswordSummary"),
                    onClick = onOpenPassword,
                )
                MiuixArrowPreference(
                    icon = Icons.Rounded.Fingerprint,
                    title = t("security.twoFactor"),
                    summary = if (user.mfaEnabled) t("common.enabled") else t("common.disabled"),
                    onClick = onOpenMfa,
                )
            }
        }
    }
}

@Composable
private fun SecurityEmailPage(
    state: AppState,
    settings: UiSettings,
    onLoadCaptcha: (String) -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    val user = state.user ?: return
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    val changeEmailCooldown = state.changeEmailCodeCooldownSeconds

    PreferenceList(settings = settings) {
        item {
            MiuixCard(settings) {
                PreferenceRow(Icons.Rounded.Mail, t("security.currentEmail"), user.email.ifBlank { t("common.notSet") })
            }
        }
        item {
            MiuixCard(settings) {
                FieldRow(Icons.Rounded.Password, t("field.currentPassword")) {
                    TextField(currentPassword, { currentPassword = it }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
                FieldRow(Icons.Rounded.Mail, t("security.newEmail")) {
                    TextField(email, { email = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
                }
                FieldRow(Icons.Rounded.Key, t("field.emailCode")) {
                    TextField(code, { code = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
                }
                SecurityBlockButton(
                    onClick = { onLoadCaptcha(email) },
                    enabled = !state.loading && email.isNotBlank() && changeEmailCooldown <= 0,
                    text = when {
                        changeEmailCooldown > 0 -> "${t("auth.resendCode")} (${changeEmailCooldown}s)"
                        state.loading -> t("action.sending")
                        else -> t("action.sendCode")
                    },
                )
                PrimaryActionButton(
                    onClick = { onSave(email, code, currentPassword) },
                    enabled = !state.loading,
                    text = t("common.save"),
                    icon = Icons.Rounded.Mail,
                )
            }
        }
        if (state.error.isNotBlank()) {
            item {
                MiuixCard(settings) {
                    PreferenceRow(Icons.Rounded.Key, t("common.notice"), t(state.error))
                }
            }
        }
    }
}

@Composable
private fun SecurityPasswordPage(
    state: AppState,
    settings: UiSettings,
    onSave: (String, String) -> Unit,
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    val passwordMatches = newPassword == confirmPassword
    val canSave = !state.loading && currentPassword.isNotBlank() && newPassword.isNotBlank() && passwordMatches

    PreferenceList(settings = settings) {
        item {
            MiuixCard(settings) {
                FieldRow(Icons.Rounded.Key, t("field.currentPassword")) {
                    TextField(currentPassword, { currentPassword = it }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
                FieldRow(Icons.Rounded.Password, t("field.newPassword")) {
                    TextField(newPassword, { newPassword = it }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
                FieldRow(Icons.Rounded.Password, t("field.confirmNewPassword")) {
                    TextField(confirmPassword, { confirmPassword = it }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
                SecurityBlockButton(
                    onClick = { onSave(currentPassword, newPassword) },
                    enabled = canSave,
                    text = t("security.updatePassword"),
                    icon = Icons.Rounded.Password,
                )
            }
        }
        if (!passwordMatches) {
            item {
                MiuixCard(settings) {
                    PreferenceRow(Icons.Rounded.Key, t("common.notice"), t("security.newPasswordMismatch"))
                }
            }
        }
        if (state.error.isNotBlank()) {
            item {
                MiuixCard(settings) {
                    PreferenceRow(Icons.Rounded.Key, t("common.notice"), t(state.error))
                }
            }
        }
    }
}

@Composable
private fun SecurityBlockButton(
    onClick: () -> Unit,
    enabled: Boolean,
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val backgroundColor = if (enabled) MiuixTheme.colorScheme.primary else Color(0xFFEFEFEF)
    val contentColor = if (enabled) MiuixTheme.colorScheme.onPrimary else Color(0xFF666666)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(horizontal = 4.dp))
            }
            Text(text = text, color = contentColor)
        }
    }
}

@Composable
private fun SecurityMfaPage(
    state: AppState,
    settings: UiSettings,
    onLoadCaptcha: (String) -> Unit,
    onSave: (Boolean, String, String, String) -> Unit,
) {
    val user = state.user ?: return
    var enabled by remember(user.mfaEnabled) { mutableStateOf(user.mfaEnabled) }
    val methodOptions = remember(user.email, user.phone) {
        buildList {
            if (user.email.isNotBlank()) add("email" to "field.emailCode")
            if (user.phone.isNotBlank()) add("sms" to "field.smsCode")
        }
    }
    var selectedMethod by remember(user.mfaMethod, methodOptions) {
        mutableStateOf(
            user.mfaMethod
                .takeIf { method -> methodOptions.any { it.first == method } }
                ?: methodOptions.firstOrNull()?.first
                ?: "email"
        )
    }
    var currentPassword by remember { mutableStateOf("") }
    var currentMfaCode by remember { mutableStateOf("") }
    val hasChanges = enabled != user.mfaEnabled || (enabled && selectedMethod != user.mfaMethod)
    val requiresCurrentCode = user.mfaEnabled && hasChanges
    val currentCodeSendable = user.mfaMethod == "email" || user.mfaMethod == "sms"
    val currentMfaCooldown = state.currentMfaCodeCooldownSeconds
    val selectedMethodIndex = methodOptions.indexOfFirst { it.first == selectedMethod }.coerceAtLeast(0)

    PreferenceList(settings = settings) {
        item {
            MiuixCard(settings) {
                MiuixSwitchPreference(
                    icon = Icons.Rounded.Fingerprint,
                    title = t("security.twoFactor"),
                    summary = t("security.twoFactorSummary"),
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                )
            }
        }
        if (hasChanges) {
            item {
                MiuixCard(settings) {
                    if (enabled) {
                        if (methodOptions.isNotEmpty()) {
                            MiuixDropdownPreference(
                                icon = Icons.Rounded.Fingerprint,
                                title = t("security.twoFactorMethod"),
                                options = methodOptions.map { t(it.second) },
                                selectedIndex = selectedMethodIndex,
                                onSelected = { index ->
                                    selectedMethod = methodOptions.getOrNull(index)?.first ?: selectedMethod
                                },
                            )
                        } else {
                            PreferenceRow(
                                icon = Icons.Rounded.Fingerprint,
                                title = t("common.notice"),
                                summary = t("security.noMfaTarget"),
                            )
                        }
                    }
                    FieldRow(Icons.Rounded.Key, t("field.currentPassword")) {
                        TextField(currentPassword, { currentPassword = it }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    }
                    if (requiresCurrentCode) {
                        FieldRow(Icons.Rounded.Fingerprint, t("field.currentTwoFactorCode")) {
                            TextField(currentMfaCode, { currentMfaCode = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
                        }
                        SecurityBlockButton(
                            onClick = { onLoadCaptcha(currentPassword) },
                            enabled = !state.loading && currentPassword.isNotBlank() && currentCodeSendable && currentMfaCooldown <= 0,
                            text = when {
                                currentMfaCooldown > 0 -> "${t("auth.resendCode")} (${currentMfaCooldown}s)"
                                state.loading -> t("action.sending")
                                else -> t("action.sendCode")
                            },
                        )
                    }
                    PrimaryActionButton(
                        onClick = { onSave(enabled, if (enabled) selectedMethod else "", currentPassword, currentMfaCode) },
                        enabled = !state.loading && (!enabled || methodOptions.isNotEmpty()),
                        text = t("security.saveMfa"),
                        icon = Icons.Rounded.Fingerprint,
                    )
                }
            }
        }
        if (state.error.isNotBlank()) {
            item {
                MiuixCard(settings) {
                    PreferenceRow(Icons.Rounded.Key, t("common.notice"), t(state.error))
                }
            }
        }
    }
}
