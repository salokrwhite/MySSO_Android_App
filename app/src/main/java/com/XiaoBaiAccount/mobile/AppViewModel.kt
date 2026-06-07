package com.XiaoBaiAccount.mobile

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.XiaoBaiAccount.mobile.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URI

data class AppState(
    val loading: Boolean = false,
    val error: String = "",
    val settings: PublicSettings = PublicSettings(),
    val user: User? = null,
    val consents: List<Consent> = emptyList(),
    val qrPayload: QrPayload? = null,
    val qrMessage: String = "",
    val updatePromptRequestedAt: Long = 0,
    val captchaChallenge: CaptchaUiChallenge? = null,
    val authMode: AuthMode = AuthMode.Login,
    val pendingLoginEmail: String = "",
    val pendingLoginPassword: String = "",
    val mfaChallengeToken: String = "",
    val mfaMethod: String = "",
    val mfaMaskedTarget: String = "",
    val stepUpChallengeToken: String = "",
    val stepUpMode: String = "",
    val stepUpMaskedEmailTarget: String = "",
    val stepUpMaskedPhoneTarget: String = "",
    val phoneBindingChallengeToken: String = "",
    val phoneBindingReason: String = "",
    val registerCodeCooldownSeconds: Int = 0,
    val resetPasswordCodeCooldownSeconds: Int = 0,
    val currentMfaCodeCooldownSeconds: Int = 0,
    val changeEmailCodeCooldownSeconds: Int = 0,
    val mfaLoginCodeCooldownSeconds: Int = 0,
    val loginStepUpCodeCooldownSeconds: Int = 0,
    val phoneBindingCodeCooldownSeconds: Int = 0,
)

enum class AuthMode {
    Login,
    Register,
    ForgotPassword,
    MfaLogin,
    RiskStepUp,
    PhoneBinding,
}

data class CaptchaUiChallenge(
    val flow: String,
    val purpose: String,
    val target: String,
    val country: String = "",
    val currentPassword: String = "",
    val channel: String = "",
    val phone: String = "",
    val email: String = "",
    val password: String = "",
    val image: String,
    val ticket: String,
    val challenge: String,
    val sign: String
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val logTag = "MySSOApp"
    private val store = SecureSessionStore(application)
    private val api = MySSOApi(store)
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state
    private var registerCooldownJob: Job? = null
    private var resetPasswordCooldownJob: Job? = null
    private var currentMfaCooldownJob: Job? = null
    private var changeEmailCooldownJob: Job? = null
    private var mfaLoginCooldownJob: Job? = null
    private var loginStepUpCooldownJob: Job? = null
    private var phoneBindingCooldownJob: Job? = null

    val isAppVersionExpired: Boolean
        get() {
            val requiredVersionCode = _state.value.settings.appCurrentVersionCode
            return requiredVersionCode > 0 && BuildConfig.VERSION_CODE < requiredVersionCode
        }

    val shouldForceUpdate: Boolean
        get() = isAppVersionExpired && _state.value.settings.appForceUpdate

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val settings = api.publicSettings().data
                val me = runCatching { api.me().user }.getOrNull()
                val consents = if (me != null) runCatching { api.consents().items }.getOrDefault(emptyList()) else emptyList()
                _state.update { it.copy(settings = settings, user = me, consents = consents, loading = false) }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun setAuthMode(mode: AuthMode) {
        _state.update { it.copy(authMode = mode, error = "") }
    }

    fun clearMessage() {
        _state.update { it.copy(error = "") }
    }

    fun backToLogin() {
        _state.update {
            it.copy(
                authMode = AuthMode.Login,
                error = "",
                pendingLoginEmail = "",
                pendingLoginPassword = "",
                mfaChallengeToken = "",
                mfaMethod = "",
                mfaMaskedTarget = "",
                stepUpChallengeToken = "",
                stepUpMode = "",
                stepUpMaskedEmailTarget = "",
                stepUpMaskedPhoneTarget = "",
                phoneBindingChallengeToken = "",
                phoneBindingReason = "",
            )
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "", captchaChallenge = null) }
            runCatching {
                completePasswordLogin(email.trim(), password)
            }.onFailure { error ->
                if (error is ApiException && error.captchaRequired) {
                    val captchaFlow = error.captchaFlow.ifBlank { "password_login_mfa" }
                    val captchaPurpose = error.captchaPurpose.ifBlank { "mfa_login" }
                    loadCaptcha(
                        flow = captchaFlow,
                        purpose = captchaPurpose,
                        target = email.trim(),
                        email = email.trim(),
                        password = password,
                    )
                    return@onFailure
                }
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    private suspend fun completePasswordLogin(email: String, password: String, captchaPayload: CaptchaPayload = CaptchaPayload()) {
        val result = api.login(
            PasswordLoginRequest(
                email = email.trim(),
                password = password,
                captcha = captchaPayload.captcha,
                captchaTicket = captchaPayload.ticket,
                captchaChallenge = captchaPayload.challenge,
                captchaSign = captchaPayload.sign,
            )
        )
        handleLoginFlowResult(result, email.trim(), password)
    }

    private suspend fun handleLoginFlowResult(result: LoginResponse, email: String = "", password: String = "") {
        Log.d(
            logTag,
            "loginFlow requiresMfa=${result.requiresMfa}, requiresStepUp=${result.requiresStepUp}, requiresPhoneBinding=${result.requiresPhoneBinding}, requiresMfaEnrollment=${result.requiresMfaEnrollment}, requiresDeletion=${result.requiresDeletionConfirmation}, hasUser=${result.user != null}"
        )
        if (result.requiresMfa) {
            _state.update {
                it.copy(
                    loading = false,
                    authMode = AuthMode.MfaLogin,
                    pendingLoginEmail = email.trim(),
                    pendingLoginPassword = password,
                    mfaChallengeToken = result.challengeToken,
                    mfaMethod = result.mfaMethod,
                    mfaMaskedTarget = result.maskedTarget,
                    captchaChallenge = null,
                )
            }
            return
        }
        if (result.requiresStepUp) {
            _state.update {
                it.copy(
                    loading = false,
                    authMode = AuthMode.RiskStepUp,
                    pendingLoginEmail = email.trim(),
                    pendingLoginPassword = password,
                    stepUpChallengeToken = result.stepUpChallengeToken,
                    stepUpMode = result.stepUpMode,
                    stepUpMaskedEmailTarget = result.maskedEmailTarget,
                    stepUpMaskedPhoneTarget = result.maskedPhoneTarget,
                    captchaChallenge = null,
                )
            }
            return
        }
        if (result.requiresPhoneBinding) {
            _state.update {
                it.copy(
                    loading = false,
                    authMode = AuthMode.PhoneBinding,
                    pendingLoginEmail = email.trim(),
                    pendingLoginPassword = password,
                    phoneBindingChallengeToken = result.phoneBindingChallengeToken,
                    phoneBindingReason = result.phoneBindingReason,
                    captchaChallenge = null,
                )
            }
            return
        }
        if (result.requiresMfaEnrollment || result.requiresDeletionConfirmation) {
            _state.update { it.copy(loading = false, error = "auth.extraVerificationRequired", captchaChallenge = null) }
            return
        }
        if (result.user == null) {
            throw IllegalStateException("auth.extraVerificationRequired")
        }
        Log.d(logTag, "loginFlow complete, refreshing current user")
        refresh()
    }

    fun completeMfaLogin(code: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.completeMfaLogin(CompleteMfaLoginRequest(_state.value.mfaChallengeToken, code.trim()))
                handleLoginFlowResult(result)
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun resendMfaLoginCode() {
        val token = _state.value.mfaChallengeToken
        if (token.isBlank()) return
        loadCaptcha("mfa_login", "mfa_login", token)
    }

    fun sendLoginStepUpCode(channel: String) {
        val token = _state.value.stepUpChallengeToken
        val normalizedChannel = channel.trim().lowercase()
        if (token.isBlank() || normalizedChannel !in setOf("email", "sms")) return
        loadCaptcha("login_step_up", "login_step_up", token, channel = normalizedChannel)
    }

    fun completeLoginStepUp(emailCode: String, smsCode: String) {
        val current = _state.value
        val mode = current.stepUpMode
        val needsEmail = mode == "email" || mode == "email_and_sms"
        val needsSms = mode == "sms" || mode == "email_and_sms"
        if (current.stepUpChallengeToken.isBlank() || (!needsEmail && !needsSms)) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.completeLoginStepUp(
                    CompleteLoginStepUpRequest(
                        challengeToken = current.stepUpChallengeToken,
                        emailOtp = emailCode.trim(),
                        smsOtp = smsCode.trim(),
                    )
                )
                handleLoginFlowResult(result)
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun sendPhoneBindingCode(phone: String) {
        val token = _state.value.phoneBindingChallengeToken
        val normalizedPhone = phone.trim()
        if (token.isBlank() || normalizedPhone.isBlank()) return
        loadCaptcha("phone_binding", "risk_phone_binding", token, phone = normalizedPhone)
    }

    fun completePhoneBinding(phone: String, code: String) {
        val current = _state.value
        val normalizedPhone = phone.trim()
        val normalizedCode = code.trim()
        if (current.phoneBindingChallengeToken.isBlank() || normalizedPhone.isBlank() || normalizedCode.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.completePhoneBinding(
                    CompletePhoneBindingRequest(
                        challengeToken = current.phoneBindingChallengeToken,
                        phone = normalizedPhone,
                        code = normalizedCode,
                    )
                )
                handleLoginFlowResult(result)
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun sendRegisterCode(country: String, email: String) {
        loadCaptcha("email_code", "register", email.trim(), country = country.trim().uppercase())
    }

    fun register(country: String, email: String, code: String, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.register(RegisterRequest(country = country.trim().uppercase(), email = email.trim(), code = code.trim(), password = password))
                if (result.user == null) {
                    throw IllegalStateException("auth.extraVerificationRequired")
                }
                _state.update {
                    it.copy(
                        loading = false,
                        authMode = AuthMode.Login,
                        error = "auth.registerSuccess",
                        captchaChallenge = null,
                        registerCodeCooldownSeconds = 0,
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun sendResetPasswordCode(email: String) {
        loadCaptcha("email_code", "reset_password", email.trim())
    }

    fun resetPassword(email: String, code: String, newPassword: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                api.resetPassword(ResetPasswordRequest(email.trim(), code.trim(), newPassword))
                _state.update { it.copy(loading = false, authMode = AuthMode.Login, error = "security.passwordUpdated") }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching { api.logout() }
            _state.update { it.copy(user = null, consents = emptyList(), qrPayload = null, qrMessage = "") }
        }
    }

    fun updateProfile(displayName: String, gender: String, preferredLocale: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.updateProfile(
                    UpdateProfileRequest(
                        displayName = displayName.trim(),
                        gender = gender.trim(),
                        preferredLocale = preferredLocale.trim(),
                    )
                )
                _state.update { it.copy(user = result.user, loading = false) }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun loadCaptcha(flow: String, purpose: String, target: String, country: String = "", currentPassword: String = "", channel: String = "", phone: String = "", email: String = "", password: String = "") {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "", captchaChallenge = null) }
            runCatching {
                val captchaTarget = captchaTargetFor(flow, purpose, target, channel, phone)
                val precheck = api.captchaPrecheck(CaptchaPrecheckRequest(flow, purpose, captchaTarget)).data
                if (!precheck.required) {
                    when (flow to purpose) {
                        "password_login_risk" to "risk_login" -> completePasswordLogin(email.ifBlank { target }, password)
                        "password_login_mfa" to "mfa_login" -> completePasswordLogin(email.ifBlank { target }, password)
                        "mfa_login" to "mfa_login" -> {
                            val result = api.resendMfaLogin(ResendMfaLoginRequest(target))
                            startCodeCooldown(CodeCooldown.MfaLogin, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                        }
                        "login_step_up" to "login_step_up" -> {
                            val result = api.sendLoginStepUpCode(SendLoginStepUpCodeRequest(challengeToken = target, channel = channel))
                            startCodeCooldown(CodeCooldown.LoginStepUp, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                        }
                        "phone_binding" to "risk_phone_binding" -> {
                            val result = api.sendPhoneBindingCode(PhoneBindingCodeRequest(challengeToken = target, phone = phone.trim()))
                            startCodeCooldown(CodeCooldown.PhoneBinding, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                        }
                        "email_code" to "register" -> {
                            val result = api.sendEmailCode(EmailCodeRequest(email = target.trim(), purpose = "register", country = country.ifBlank { "CN" }))
                            startCodeCooldown(CodeCooldown.Register, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
                        }
                        "email_code" to "reset_password" -> {
                            val result = api.sendEmailCode(EmailCodeRequest(email = target.trim(), purpose = "reset_password"))
                            startCodeCooldown(CodeCooldown.ResetPassword, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
                        }
                        "email_code" to "change_email" -> {
                            val result = api.sendEmailCode(EmailCodeRequest(email = target.trim(), purpose = "change_email"))
                            startCodeCooldown(CodeCooldown.ChangeEmail, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
                        }
                        "current_mfa" to "mfa_login" -> {
                            val result = api.sendCurrentMfaCode(CurrentMfaCodeRequest(currentPassword))
                            startCodeCooldown(CodeCooldown.CurrentMfa, result.cooldownSeconds)
                            _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                        }
                        else -> _state.update { it.copy(loading = false, captchaChallenge = null) }
                    }
                    return@runCatching
                }
                val image = api.captchaImage(CaptchaImageRequest(flow, purpose, captchaTarget, precheck.challenge, precheck.sign)).data
                _state.update {
                    it.copy(
                        loading = false,
                        captchaChallenge = CaptchaUiChallenge(
                            flow = flow,
                            purpose = purpose,
                            target = target,
                            country = country,
                            currentPassword = currentPassword,
                            channel = channel,
                            phone = phone,
                            email = email,
                            password = password,
                            image = image.image,
                            ticket = image.ticket,
                            challenge = precheck.challenge,
                            sign = precheck.sign,
                        )
                    )
                }
            }.onFailure { error ->
                if (error is ApiException && error.retryAfterSeconds > 0) {
                    cooldownTypeFor(flow, purpose)?.let { startCodeCooldown(it, error.retryAfterSeconds) }
                }
                _state.update { it.copy(loading = false, error = error.message.orEmpty(), captchaChallenge = null) }
            }
        }
    }

    fun clearCaptcha() {
        _state.update { it.copy(captchaChallenge = null) }
    }

    fun submitCaptcha(captchaPayload: CaptchaPayload) {
        val challenge = _state.value.captchaChallenge ?: return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                when (challenge.flow to challenge.purpose) {
                    "password_login_risk" to "risk_login" -> {
                        completePasswordLogin(
                            email = challenge.email.ifBlank { challenge.target },
                            password = challenge.password,
                            captchaPayload = captchaPayload,
                        )
                    }
                    "password_login_mfa" to "mfa_login" -> {
                        completePasswordLogin(
                            email = challenge.email.ifBlank { challenge.target },
                            password = challenge.password,
                            captchaPayload = captchaPayload,
                        )
                    }
                    "mfa_login" to "mfa_login" -> {
                        val result = api.resendMfaLogin(
                            ResendMfaLoginRequest(
                                challengeToken = challenge.target,
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.MfaLogin, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                    }
                    "login_step_up" to "login_step_up" -> {
                        val result = api.sendLoginStepUpCode(
                            SendLoginStepUpCodeRequest(
                                challengeToken = challenge.target,
                                channel = challenge.channel,
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.LoginStepUp, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                    }
                    "phone_binding" to "risk_phone_binding" -> {
                        val result = api.sendPhoneBindingCode(
                            PhoneBindingCodeRequest(
                                challengeToken = challenge.target,
                                phone = challenge.phone.trim(),
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.PhoneBinding, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                    }
                    "email_code" to "register" -> {
                        val result = api.sendEmailCode(
                            EmailCodeRequest(
                                email = challenge.target.trim(),
                                purpose = "register",
                                country = challenge.country.ifBlank { "CN" },
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.Register, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
                    }
                    "email_code" to "reset_password" -> {
                        val result = api.sendEmailCode(
                            EmailCodeRequest(
                                email = challenge.target.trim(),
                                purpose = "reset_password",
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.ResetPassword, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
                    }
                    "email_code" to "change_email" -> {
                        val result = api.sendEmailCode(
                            EmailCodeRequest(
                                email = challenge.target.trim(),
                                purpose = "change_email",
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.ChangeEmail, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
                    }
                    "current_mfa" to "mfa_login" -> {
                        val result = api.sendCurrentMfaCode(
                            CurrentMfaCodeRequest(
                                currentPassword = challenge.currentPassword,
                                captcha = captchaPayload.captcha,
                                captchaTicket = captchaPayload.ticket,
                                captchaChallenge = captchaPayload.challenge,
                                captchaSign = captchaPayload.sign,
                            )
                        )
                        startCodeCooldown(CodeCooldown.CurrentMfa, result.cooldownSeconds)
                        _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
                    }
                    else -> _state.update { it.copy(loading = false, captchaChallenge = null) }
                }
            }.onFailure { error ->
                if (error is ApiException && error.retryAfterSeconds > 0) {
                    cooldownTypeFor(challenge.flow, challenge.purpose)?.let { startCodeCooldown(it, error.retryAfterSeconds) }
                }
                _state.update { it.copy(loading = false, error = error.message.orEmpty(), captchaChallenge = null) }
            }
        }
    }

    private enum class CodeCooldown {
        Register,
        ResetPassword,
        CurrentMfa,
        ChangeEmail,
        MfaLogin,
        LoginStepUp,
        PhoneBinding,
    }

    private fun cooldownTypeFor(flow: String, purpose: String): CodeCooldown? = when (flow to purpose) {
        "email_code" to "register" -> CodeCooldown.Register
        "email_code" to "reset_password" -> CodeCooldown.ResetPassword
        "email_code" to "change_email" -> CodeCooldown.ChangeEmail
        "current_mfa" to "mfa_login" -> CodeCooldown.CurrentMfa
        "mfa_login" to "mfa_login" -> CodeCooldown.MfaLogin
        "login_step_up" to "login_step_up" -> CodeCooldown.LoginStepUp
        "phone_binding" to "risk_phone_binding" -> CodeCooldown.PhoneBinding
        else -> null
    }

    private fun captchaTargetFor(flow: String, purpose: String, target: String, channel: String, phone: String): String {
        return when {
            flow == "login_step_up" && purpose == "login_step_up" -> "${target}:${channel}"
            flow == "phone_binding" && purpose == "risk_phone_binding" -> "${target}:${phone.trim()}"
            else -> target
        }
    }

    private fun startCodeCooldown(type: CodeCooldown, seconds: Int) {
        val totalSeconds = maxOf(seconds, 60)
        val updateSeconds: (AppState, Int) -> AppState = when (type) {
            CodeCooldown.Register -> { state, value -> state.copy(registerCodeCooldownSeconds = value) }
            CodeCooldown.ResetPassword -> { state, value -> state.copy(resetPasswordCodeCooldownSeconds = value) }
            CodeCooldown.CurrentMfa -> { state, value -> state.copy(currentMfaCodeCooldownSeconds = value) }
            CodeCooldown.ChangeEmail -> { state, value -> state.copy(changeEmailCodeCooldownSeconds = value) }
            CodeCooldown.MfaLogin -> { state, value -> state.copy(mfaLoginCodeCooldownSeconds = value) }
            CodeCooldown.LoginStepUp -> { state, value -> state.copy(loginStepUpCodeCooldownSeconds = value) }
            CodeCooldown.PhoneBinding -> { state, value -> state.copy(phoneBindingCodeCooldownSeconds = value) }
        }
        val currentJob = when (type) {
            CodeCooldown.Register -> registerCooldownJob
            CodeCooldown.ResetPassword -> resetPasswordCooldownJob
            CodeCooldown.CurrentMfa -> currentMfaCooldownJob
            CodeCooldown.ChangeEmail -> changeEmailCooldownJob
            CodeCooldown.MfaLogin -> mfaLoginCooldownJob
            CodeCooldown.LoginStepUp -> loginStepUpCooldownJob
            CodeCooldown.PhoneBinding -> phoneBindingCooldownJob
        }
        currentJob?.cancel()
        val nextJob = viewModelScope.launch {
            for (remaining in totalSeconds downTo 0) {
                _state.update { updateSeconds(it, remaining) }
                if (remaining > 0) delay(1000)
            }
        }
        when (type) {
            CodeCooldown.Register -> registerCooldownJob = nextJob
            CodeCooldown.ResetPassword -> resetPasswordCooldownJob = nextJob
            CodeCooldown.CurrentMfa -> currentMfaCooldownJob = nextJob
            CodeCooldown.ChangeEmail -> changeEmailCooldownJob = nextJob
            CodeCooldown.MfaLogin -> mfaLoginCooldownJob = nextJob
            CodeCooldown.LoginStepUp -> loginStepUpCooldownJob = nextJob
            CodeCooldown.PhoneBinding -> phoneBindingCooldownJob = nextJob
        }
    }

    fun sendChangeEmailCode(email: String, captchaPayload: CaptchaPayload = CaptchaPayload()) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.sendEmailCode(
                    EmailCodeRequest(
                        email = email.trim(),
                        purpose = "change_email",
                        captcha = captchaPayload.captcha,
                        captchaTicket = captchaPayload.ticket,
                        captchaChallenge = captchaPayload.challenge,
                        captchaSign = captchaPayload.sign,
                    )
                )
                startCodeCooldown(CodeCooldown.ChangeEmail, result.cooldownSeconds)
                _state.update { it.copy(loading = false, error = "security.emailCodeSent", captchaChallenge = null) }
            }.onFailure { error ->
                if (error is ApiException && error.retryAfterSeconds > 0) {
                    startCodeCooldown(CodeCooldown.ChangeEmail, error.retryAfterSeconds)
                }
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun updateEmail(email: String, code: String, currentPassword: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                api.updateProfile(
                    UpdateProfileRequest(
                        email = email.trim(),
                        code = code.trim(),
                        currentPassword = currentPassword,
                    )
                )
                signOutAfterSecurityChange("security.emailUpdated")
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun updatePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                api.updatePassword(UpdatePasswordRequest(currentPassword, newPassword))
                signOutAfterSecurityChange("security.passwordUpdated")
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun updateMfa(enabled: Boolean, method: String, currentPassword: String, currentMfaCode: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                api.updateMfa(UpdateMfaRequest(enabled, method, currentPassword, currentMfaCode))
                signOutAfterSecurityChange("security.mfaUpdated")
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    private suspend fun signOutAfterSecurityChange(message: String) {
        runCatching { api.logout() }
        store.clearSession()
        _state.update {
            it.copy(
                loading = false,
                error = message,
                user = null,
                consents = emptyList(),
                qrPayload = null,
                qrMessage = "",
                authMode = AuthMode.Login,
                captchaChallenge = null,
                pendingLoginEmail = "",
                pendingLoginPassword = "",
                mfaChallengeToken = "",
                mfaMethod = "",
                mfaMaskedTarget = "",
                stepUpChallengeToken = "",
                stepUpMode = "",
                stepUpMaskedEmailTarget = "",
                stepUpMaskedPhoneTarget = "",
                phoneBindingChallengeToken = "",
                phoneBindingReason = "",
                currentMfaCodeCooldownSeconds = 0,
                changeEmailCodeCooldownSeconds = 0,
                mfaLoginCodeCooldownSeconds = 0,
                loginStepUpCodeCooldownSeconds = 0,
                phoneBindingCodeCooldownSeconds = 0,
            )
        }
    }

    fun sendCurrentMfaCode(currentPassword: String, captchaPayload: CaptchaPayload = CaptchaPayload()) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.sendCurrentMfaCode(
                    CurrentMfaCodeRequest(
                        currentPassword = currentPassword,
                        captcha = captchaPayload.captcha,
                        captchaTicket = captchaPayload.ticket,
                        captchaChallenge = captchaPayload.challenge,
                        captchaSign = captchaPayload.sign,
                    )
                )
                startCodeCooldown(CodeCooldown.CurrentMfa, result.cooldownSeconds)
                _state.update { it.copy(loading = false, error = "security.twoFactorCodeSent", captchaChallenge = null) }
            }.onFailure { error ->
                if (error is ApiException && error.retryAfterSeconds > 0) {
                    startCodeCooldown(CodeCooldown.CurrentMfa, error.retryAfterSeconds)
                }
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun revokeConsent(id: String) {
        viewModelScope.launch {
            runCatching { api.revokeConsent(id) }
            refresh()
        }
    }

    fun onQrScanned(raw: String) {
        val payload = api.decodeQrPayload(raw)
        Log.d(logTag, "qr scanned type=${payload.type}, scanTokenBlank=${payload.scanToken.isBlank()}, payloadApiBase=${payload.apiBase}, storeApiBase=${store.apiBase}")
        if (payload.type != "mysso_qr_login" || payload.scanToken.isBlank()) {
            _state.update { it.copy(error = "qr.invalid") }
            return
        }
        if (normalizeApiBase(payload.apiBase) != normalizeApiBase(store.apiBase)) {
            Log.w(logTag, "qr rejected by api base mismatch payload=${normalizeApiBase(payload.apiBase)} store=${normalizeApiBase(store.apiBase)}")
            _state.update { it.copy(error = "qr.otherServer") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(qrPayload = payload, qrMessage = "qr.notifyingWeb", error = "") }
            runCatching {
                api.scanQr(payload.scanToken)
                _state.update { it.copy(qrMessage = "qr.scannedConfirm") }
            }.onFailure { error ->
                Log.w(logTag, "qr scan request failed", error)
                _state.update { it.copy(qrPayload = null, qrMessage = "", error = error.message.orEmpty()) }
            }
        }
    }

    fun confirmQr(confirm: Boolean) {
        val payload = _state.value.qrPayload ?: return
        if (confirm && shouldForceUpdate) {
            openAppDownloadUrl()
            _state.update { it.copy(error = "app.versionExpired") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = "") }
            runCatching {
                val result = api.confirmQr(payload.scanToken, confirm)
                _state.update {
                    it.copy(
                        loading = false,
                        qrPayload = null,
                        qrMessage = if (result.status == "confirmed") "qr.webSignInConfirmed" else "qr.webSignInCanceled"
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.message.orEmpty()) }
            }
        }
    }

    fun downloadLatestApp() {
        openAppDownloadUrl()
    }

    fun checkForUpdate() {
        _state.update {
            it.copy(
                updatePromptRequestedAt = System.currentTimeMillis(),
                error = if (isAppVersionExpired) "" else "app.alreadyLatest",
            )
        }
    }

    private fun normalizeApiBase(value: String): String {
        val trimmed = value.trim().trimEnd('/')
        val withApiPath = if (trimmed.endsWith("/api")) trimmed else "$trimmed/api"
        return runCatching {
            val uri = URI(withApiPath)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            val port = when {
                uri.port < 0 -> ""
                scheme == "http" && uri.port == 80 -> ""
                scheme == "https" && uri.port == 443 -> ""
                else -> ":${uri.port}"
            }
            val path = uri.path.trimEnd('/').ifBlank { "/api" }
            "$scheme://$host$port$path"
        }.getOrDefault(withApiPath.lowercase())
    }

    private fun openAppDownloadUrl() {
        val downloadUrl = _state.value.settings.appDownloadUrl.trim()
        val uri = runCatching { Uri.parse(downloadUrl) }.getOrNull()
        if (uri == null || (uri.scheme != "http" && uri.scheme != "https") || uri.host.isNullOrBlank()) {
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<Application>().startActivity(intent) }
    }
}
