package com.XiaoBaiAccount.mobile.ui.account

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.AppViewModel
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.i18n.currentAppLocale
import com.XiaoBaiAccount.mobile.ui.i18n.isCurrentChineseLocale
import com.XiaoBaiAccount.mobile.ui.i18n.t
import com.XiaoBaiAccount.mobile.ui.login.LoginScreen
import com.XiaoBaiAccount.mobile.ui.profile.ProfileEditDialog
import com.XiaoBaiAccount.mobile.ui.profile.ProfileOption
import com.XiaoBaiAccount.mobile.ui.profile.ProfileOptionList
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MESSAGE_AUTO_DISMISS_MILLIS = 3_000L

@Composable
fun AccountShell(
    state: AppState,
    vm: AppViewModel,
    uiSettings: UiSettings,
    onUpdateSettings: ((UiSettings) -> UiSettings) -> Unit,
    onGuestLocaleChange: (String) -> Unit,
    onScan: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val currentLocale = currentAppLocale()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var pendingGuestLocale by remember(currentLocale) { mutableStateOf(currentLocale) }
    LaunchedEffect(state.error) {
        if (state.error.isNotBlank()) {
            delay(MESSAGE_AUTO_DISMISS_MILLIS)
            vm.clearMessage()
        }
    }
    val siteName = if (isCurrentChineseLocale()) {
        state.settings.siteName
    } else {
        state.settings.siteNameEn.ifBlank { state.settings.siteName }
    }.ifBlank { "MySSO" }
    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = siteName,
                scrollBehavior = scrollBehavior,
                actions = {
                    if (state.user == null) {
                        IconButton(onClick = {
                            pendingGuestLocale = currentLocale
                            showLanguageDialog = true
                        }) {
                            Icon(Icons.Rounded.Language, contentDescription = t("language.switch"), tint = MiuixTheme.colorScheme.onBackground)
                        }
                    } else {
                        IconButton(onClick = onScan) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = t("action.scan"), tint = MiuixTheme.colorScheme.onBackground)
                        }
                        IconButton(onClick = vm::logout) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = t("action.signOut"), tint = MiuixTheme.colorScheme.onBackground)
                        }
                    }
                },
            )
        },
        popupHost = {},
        contentWindowInsets = WindowInsets.navigationBars,
    ) { padding ->
        if (state.user == null) {
            LoginScreen(
                state = state,
                onLogin = vm::login,
                onOpenRegister = { vm.setAuthMode(com.XiaoBaiAccount.mobile.AuthMode.Register) },
                onOpenForgotPassword = { vm.setAuthMode(com.XiaoBaiAccount.mobile.AuthMode.ForgotPassword) },
                onSendRegisterCode = vm::sendRegisterCode,
                onRegister = vm::register,
                onSendResetPasswordCode = vm::sendResetPasswordCode,
                onResetPassword = vm::resetPassword,
                onCompleteMfaLogin = vm::completeMfaLogin,
                onResendMfaLoginCode = vm::resendMfaLoginCode,
                onSendLoginStepUpCode = vm::sendLoginStepUpCode,
                onCompleteLoginStepUp = vm::completeLoginStepUp,
                onSendPhoneBindingCode = vm::sendPhoneBindingCode,
                onCompletePhoneBinding = vm::completePhoneBinding,
                onBackToLogin = vm::backToLogin,
                modifier = Modifier.padding(padding),
                settings = uiSettings,
            )
        } else {
            AccountScreen(
                state = state,
                vm = vm,
                modifier = Modifier.padding(padding),
                settings = uiSettings,
                onUpdateSettings = onUpdateSettings,
            )
        }
    }
    if (showLanguageDialog) {
        ProfileEditDialog(
            title = t("language.switch"),
            loading = false,
            onDismiss = { showLanguageDialog = false },
            onSave = {
                onGuestLocaleChange(pendingGuestLocale)
                showLanguageDialog = false
            },
        ) {
            ProfileOptionList(
                options = guestLocaleOptions,
                selectedValue = pendingGuestLocale,
                onSelected = { locale -> pendingGuestLocale = locale },
            )
        }
    }
}

private val guestLocaleOptions = listOf(
    ProfileOption("zh-CN", "简体中文"),
    ProfileOption("en-US", "English"),
    ProfileOption("ja-JP", "日本語"),
    ProfileOption("ko-KR", "한국어"),
    ProfileOption("fr-FR", "Français"),
    ProfileOption("de-DE", "Deutsch"),
    ProfileOption("es-419", "Español"),
    ProfileOption("ru-RU", "Русский"),
)
