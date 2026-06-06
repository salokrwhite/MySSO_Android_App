package com.XiaoBaiAccount.mobile.ui.login

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.AuthMode
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.component.preference.FieldRow
import com.XiaoBaiAccount.mobile.ui.component.preference.HeroCard
import com.XiaoBaiAccount.mobile.ui.component.preference.MessageCard
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixCard
import com.XiaoBaiAccount.mobile.ui.component.preference.MiuixDropdownPreference
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceList
import com.XiaoBaiAccount.mobile.ui.component.preference.PrimaryActionButton
import com.XiaoBaiAccount.mobile.ui.i18n.isCurrentChineseLocale
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LoginScreen(
    state: AppState,
    onLogin: (String, String) -> Unit,
    onOpenRegister: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onSendRegisterCode: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onSendResetPasswordCode: (String) -> Unit,
    onResetPassword: (String, String, String) -> Unit,
    onCompleteMfaLogin: (String) -> Unit,
    onResendMfaLoginCode: () -> Unit,
    onSendLoginStepUpCode: (String) -> Unit,
    onCompleteLoginStepUp: (String, String) -> Unit,
    onSendPhoneBindingCode: (String) -> Unit,
    onCompletePhoneBinding: (String, String) -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    settings: UiSettings,
) {
    BackHandler(enabled = state.authMode != AuthMode.Login) {
        onBackToLogin()
    }
    val loginTitle = state.authSiteName()
    PreferenceList(modifier, settings) {
        item {
            AnimatedContent(
                targetState = state.authMode,
                transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(340)) },
                label = "AuthHeroTransition",
            ) { mode ->
                HeroCard(
                    title = when (mode) {
                        AuthMode.Register -> t("auth.createAccount")
                        AuthMode.ForgotPassword -> t("auth.forgotPassword")
                        AuthMode.MfaLogin -> t("auth.twoFactorVerification")
                        AuthMode.RiskStepUp -> t("auth.riskStepUpVerification")
                        AuthMode.PhoneBinding -> t("auth.phoneBinding")
                        AuthMode.Login -> loginTitle
                    },
                    summary = when (mode) {
                        AuthMode.Register -> t("auth.registerSummary")
                        AuthMode.ForgotPassword -> t("auth.resetPasswordSummary")
                        AuthMode.MfaLogin -> t("auth.mfaSummary")
                        AuthMode.RiskStepUp -> t("auth.riskStepUpSummary")
                        AuthMode.PhoneBinding -> t("auth.phoneBindingSummary")
                        AuthMode.Login -> t("auth.signInSummary")
                    },
                    icon = if (mode == AuthMode.MfaLogin || mode == AuthMode.RiskStepUp) Icons.Rounded.VerifiedUser else Icons.Rounded.AccountCircle,
                )
            }
        }
        item {
            AnimatedContent(
                targetState = state.authMode,
                transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(340)) },
                label = "AuthFormTransition",
            ) { mode ->
                when (mode) {
                    AuthMode.Login -> LoginForm(state, onLogin, onOpenRegister, onOpenForgotPassword, settings)
                    AuthMode.Register -> RegisterForm(state, onSendRegisterCode, onRegister, onBackToLogin, settings)
                    AuthMode.ForgotPassword -> ForgotPasswordForm(state, onSendResetPasswordCode, onResetPassword, onBackToLogin, settings)
                    AuthMode.MfaLogin -> MfaLoginForm(state, onCompleteMfaLogin, onResendMfaLoginCode, onBackToLogin, settings)
                    AuthMode.RiskStepUp -> RiskStepUpForm(state, onSendLoginStepUpCode, onCompleteLoginStepUp, onBackToLogin, settings)
                    AuthMode.PhoneBinding -> PhoneBindingForm(state, onSendPhoneBindingCode, onCompletePhoneBinding, onBackToLogin, settings)
                }
            }
        }
        if (state.error.isNotBlank()) {
            item {
                AnimatedContent(
                    targetState = state.error,
                    transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(340)) },
                    label = "AuthMessageTransition",
                ) { message ->
                    MessageCard(t(message), settings)
                }
            }
        }
    }
}

@Composable
private fun AppState.authSiteName(): String {
    return if (isCurrentChineseLocale()) {
        settings.siteName
    } else {
        settings.siteNameEn.ifBlank { settings.siteName }
    }.ifBlank { "MySSO" }
}

@Composable
private fun LoginForm(
    state: AppState,
    onLogin: (String, String) -> Unit,
    onOpenRegister: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    settings: UiSettings,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    MiuixCard(settings) {
        EmailField(email) { email = it }
        PasswordField(t("field.password"), password) { password = it }
        PrimaryActionButton(
            onClick = { onLogin(email, password) },
            enabled = !state.loading,
            text = if (state.loading) t("auth.signingIn") else t("auth.signIn"),
            icon = Icons.AutoMirrored.Rounded.Login,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(text = t("auth.createAccount"), enabled = !state.loading, onClick = onOpenRegister)
            TextButton(text = t("auth.forgotPassword"), enabled = !state.loading, onClick = onOpenForgotPassword)
        }
    }
}

@Composable
private fun RegisterForm(
    state: AppState,
    onSendCode: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onBack: () -> Unit,
    settings: UiSettings,
) {
    val countries = remember { getCountryOptions() }
    var countryIndex by remember { mutableStateOf(countries.indexOfFirst { it.code == "CN" }.coerceAtLeast(0)) }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }
    val country = countries[countryIndex]
    MiuixCard(settings) {
        MiuixDropdownPreference(
            icon = Icons.Rounded.Public,
            title = t("field.country"),
            options = countries.map { "${it.label} (${it.code})" },
            selectedIndex = countryIndex,
            onSelected = { countryIndex = it },
        )
        EmailField(email) { email = it }
        SendCodeButton(
            onClick = { onSendCode(country.code, email) },
            enabled = !state.loading && email.isValidEmail() && state.registerCodeCooldownSeconds <= 0,
            text = when {
                state.registerCodeCooldownSeconds > 0 -> "${t("auth.resendCode")} (${state.registerCodeCooldownSeconds}s)"
                state.loading -> t("action.sending")
                else -> t("action.sendCode")
            },
        )
        CodeField(code) { code = it }
        PasswordField(t("field.password"), password) { password = it }
        PasswordField(t("field.confirmPassword"), confirmPassword) { confirmPassword = it }
        if (localError.isNotBlank()) {
            Text(
                text = t(localError),
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        PrimaryActionButton(
            onClick = {
                if (password != confirmPassword) {
                    localError = "auth.passwordMismatch"
                    return@PrimaryActionButton
                }
                localError = ""
                onRegister(country.code, email, code, password)
            },
            enabled = !state.loading,
            text = t("auth.register"),
            icon = Icons.Rounded.AccountCircle,
        )
        BackButton(onBack)
    }
}

@Composable
private fun ForgotPasswordForm(
    state: AppState,
    onSendCode: (String) -> Unit,
    onResetPassword: (String, String, String) -> Unit,
    onBack: () -> Unit,
    settings: UiSettings,
) {
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }
    MiuixCard(settings) {
        EmailField(email) { email = it }
        SendCodeButton(
            onClick = { onSendCode(email) },
            enabled = !state.loading && email.isValidEmail() && state.resetPasswordCodeCooldownSeconds <= 0,
            text = when {
                state.resetPasswordCodeCooldownSeconds > 0 -> "${t("auth.resendCode")} (${state.resetPasswordCodeCooldownSeconds}s)"
                state.loading -> t("action.sending")
                else -> t("action.sendCode")
            },
        )
        CodeField(code) { code = it }
        PasswordField(t("field.newPassword"), password) { password = it }
        PasswordField(t("field.confirmNewPassword"), confirmPassword) { confirmPassword = it }
        if (localError.isNotBlank()) {
            Text(
                text = t(localError),
                color = MiuixTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        PrimaryActionButton(
            onClick = {
                if (password != confirmPassword) {
                    localError = "security.newPasswordMismatch"
                    return@PrimaryActionButton
                }
                localError = ""
                onResetPassword(email, code, password)
            },
            enabled = !state.loading,
            text = t("auth.resetPassword"),
            icon = Icons.Rounded.Password,
        )
        BackButton(onBack)
    }
}

@Composable
private fun MfaLoginForm(
    state: AppState,
    onComplete: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
    settings: UiSettings,
) {
    var code by remember { mutableStateOf("") }
    val target = state.mfaMaskedTarget.ifBlank { state.pendingLoginEmail }
    MiuixCard(settings) {
        FieldRow(Icons.Rounded.VerifiedUser, t("field.twoFactorCode")) {
            TextField(code, { code = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
        }
        if (target.isNotBlank()) {
            Text(
                text = t("auth.codeSentTo") + " $target",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        SendCodeButton(
            onClick = onResend,
            enabled = !state.loading && state.mfaChallengeToken.isNotBlank() && state.mfaLoginCodeCooldownSeconds <= 0,
            text = when {
                state.mfaLoginCodeCooldownSeconds > 0 -> "${t("auth.resendCode")} (${state.mfaLoginCodeCooldownSeconds}s)"
                state.loading -> t("action.sending")
                else -> t("auth.resendCode")
            },
        )
        SendCodeButton(
            onClick = { onComplete(code) },
            enabled = !state.loading && code.isNotBlank(),
            text = t("auth.finishSignIn"),
            icon = Icons.Rounded.VerifiedUser,
        )
        BackButton(onBack)
    }
}

@Composable
private fun EmailField(value: String, onChange: (String) -> Unit) {
    FieldRow(Icons.Rounded.Mail, t("field.email")) {
        TextField(value, onChange, maxLines = 1, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun CodeField(value: String, onChange: (String) -> Unit) {
    FieldRow(Icons.Rounded.VerifiedUser, t("field.emailCode")) {
        TextField(value, onChange, maxLines = 1, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    FieldRow(Icons.Rounded.Password, label) {
        TextField(
            value,
            onChange,
            maxLines = 1,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    TextButton(
        text = t("auth.backToSignIn"),
        onClick = onBack,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    )
}

@Composable
private fun SendCodeButton(
    onClick: () -> Unit,
    text: String,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val backgroundColor = if (enabled) {
        MiuixTheme.colorScheme.primary
    } else {
        Color(0xFFEFEFEF)
    }
    val contentColor = if (enabled) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        Color(0xFF666666)
    }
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
                top.yukonga.miuix.kmp.basic.Icon(icon, contentDescription = null, tint = contentColor)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(horizontal = 4.dp))
            }
            Text(text = text, color = contentColor)
        }
    }
}

@Composable
private fun RiskStepUpForm(
    state: AppState,
    onSendCode: (String) -> Unit,
    onComplete: (String, String) -> Unit,
    onBack: () -> Unit,
    settings: UiSettings,
) {
    var emailCode by remember { mutableStateOf("") }
    var smsCode by remember { mutableStateOf("") }
    val mode = state.stepUpMode
    val needsEmail = mode == "email" || mode == "email_and_sms"
    val needsSms = mode == "sms" || mode == "email_and_sms"
    MiuixCard(settings) {
        if (!needsEmail && !needsSms) {
            Text(
                text = t("auth.extraVerificationRequired"),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        if (needsEmail) {
            FieldRow(Icons.Rounded.Mail, t("field.emailCode")) {
                TextField(emailCode, { emailCode = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
            }
            if (state.stepUpMaskedEmailTarget.isNotBlank()) {
                Text(
                    text = t("auth.codeSentTo") + " ${state.stepUpMaskedEmailTarget}",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            SendCodeButton(
                onClick = { onSendCode("email") },
                enabled = !state.loading && state.stepUpChallengeToken.isNotBlank() && state.loginStepUpCodeCooldownSeconds <= 0,
                text = when {
                    state.loginStepUpCodeCooldownSeconds > 0 -> "${t("auth.resendCode")} (${state.loginStepUpCodeCooldownSeconds}s)"
                    state.loading -> t("action.sending")
                    else -> t("auth.sendEmailCode")
                },
            )
        }
        if (needsSms) {
            FieldRow(Icons.Rounded.VerifiedUser, t("field.smsCode")) {
                TextField(smsCode, { smsCode = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
            }
            if (state.stepUpMaskedPhoneTarget.isNotBlank()) {
                Text(
                    text = t("auth.codeSentTo") + " ${state.stepUpMaskedPhoneTarget}",
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            SendCodeButton(
                onClick = { onSendCode("sms") },
                enabled = !state.loading && state.stepUpChallengeToken.isNotBlank() && state.loginStepUpCodeCooldownSeconds <= 0,
                text = when {
                    state.loginStepUpCodeCooldownSeconds > 0 -> "${t("auth.resendCode")} (${state.loginStepUpCodeCooldownSeconds}s)"
                    state.loading -> t("action.sending")
                    else -> t("auth.sendSmsCode")
                },
            )
        }
        SendCodeButton(
            onClick = { onComplete(emailCode, smsCode) },
            enabled = !state.loading && state.stepUpChallengeToken.isNotBlank() && (needsEmail || needsSms) &&
                (!needsEmail || emailCode.isNotBlank()) && (!needsSms || smsCode.isNotBlank()),
            text = t("auth.finishSignIn"),
            icon = Icons.Rounded.VerifiedUser,
        )
        BackButton(onBack)
    }
}

@Composable
private fun PhoneBindingForm(
    state: AppState,
    onSendCode: (String) -> Unit,
    onComplete: (String, String) -> Unit,
    onBack: () -> Unit,
    settings: UiSettings,
) {
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    MiuixCard(settings) {
        FieldRow(Icons.Rounded.VerifiedUser, t("field.phone")) {
            TextField(phone, { phone = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
        }
        SendCodeButton(
            onClick = { onSendCode(phone) },
            enabled = !state.loading && state.phoneBindingChallengeToken.isNotBlank() && phone.isNotBlank() && state.phoneBindingCodeCooldownSeconds <= 0,
            text = when {
                state.phoneBindingCodeCooldownSeconds > 0 -> "${t("auth.resendCode")} (${state.phoneBindingCodeCooldownSeconds}s)"
                state.loading -> t("action.sending")
                else -> t("auth.sendSmsCode")
            },
        )
        FieldRow(Icons.Rounded.VerifiedUser, t("field.smsCode")) {
            TextField(code, { code = it }, maxLines = 1, modifier = Modifier.fillMaxWidth())
        }
        SendCodeButton(
            onClick = { onComplete(phone, code) },
            enabled = !state.loading && state.phoneBindingChallengeToken.isNotBlank() && phone.isNotBlank() && code.isNotBlank(),
            text = t("auth.finishSignIn"),
            icon = Icons.Rounded.VerifiedUser,
        )
        BackButton(onBack)
    }
}

private fun String.isValidEmail(): Boolean {
    val value = trim()
    return value.contains("@") &&
        value.substringAfter("@").contains(".") &&
        value.substringBefore("@").isNotBlank() &&
        value.substringAfter("@").substringBefore(".").isNotBlank() &&
        value.substringAfterLast(".").length >= 2
}
