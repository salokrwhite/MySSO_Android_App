package com.XiaoBaiAccount.mobile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String = "",
    val email: String = "",
    val phone: String = "",
    @SerialName("display_name") val displayName: String = "",
    val role: String = "user",
    val status: String = "",
    val country: String = "",
    val gender: String = "",
    @SerialName("preferred_locale") val preferredLocale: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("mfa_enabled") val mfaEnabled: Boolean = false,
    @SerialName("mfa_method") val mfaMethod: String = "",
    @SerialName("last_login_at") val lastLoginAt: String? = null,
    @SerialName("last_device_ip") val lastDeviceIp: String = ""
)

@Serializable
data class MeResponse(val user: User)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class LoginResponse(
    val user: User? = null,
    @SerialName("requires_mfa") val requiresMfa: Boolean = false,
    @SerialName("challenge_token") val challengeToken: String = "",
    @SerialName("mfa_method") val mfaMethod: String = "",
    @SerialName("masked_target") val maskedTarget: String = "",
    @SerialName("requires_step_up_verification") val requiresStepUp: Boolean = false,
    @SerialName("step_up_challenge_token") val stepUpChallengeToken: String = "",
    @SerialName("step_up_mode") val stepUpMode: String = "",
    @SerialName("masked_email_target") val maskedEmailTarget: String = "",
    @SerialName("masked_phone_target") val maskedPhoneTarget: String = "",
    @SerialName("requires_phone_binding") val requiresPhoneBinding: Boolean = false,
    @SerialName("phone_binding_challenge_token") val phoneBindingChallengeToken: String = "",
    @SerialName("phone_binding_reason") val phoneBindingReason: String = "",
    @SerialName("requires_mfa_enrollment_setup") val requiresMfaEnrollment: Boolean = false,
    @SerialName("requires_deletion_confirmation") val requiresDeletionConfirmation: Boolean = false
)

@Serializable
data class PasswordLoginRequest(
    val email: String,
    val password: String,
    val captcha: String = "",
    @SerialName("captcha_ticket") val captchaTicket: String = "",
    @SerialName("captcha_challenge") val captchaChallenge: String = "",
    @SerialName("captcha_sign") val captchaSign: String = "",
    @SerialName("device_key_id") val deviceKeyId: String = "",
    @SerialName("device_public_key") val devicePublicKey: String = ""
)

@Serializable
data class CompleteMfaLoginRequest(
    @SerialName("challenge_token") val challengeToken: String,
    val otp: String,
    @SerialName("device_key_id") val deviceKeyId: String = "",
    @SerialName("device_public_key") val devicePublicKey: String = ""
)

@Serializable
data class ResendMfaLoginRequest(
    @SerialName("challenge_token") val challengeToken: String,
    val captcha: String = "",
    @SerialName("captcha_ticket") val captchaTicket: String = "",
    @SerialName("captcha_challenge") val captchaChallenge: String = "",
    @SerialName("captcha_sign") val captchaSign: String = ""
)

@Serializable
data class SendLoginStepUpCodeRequest(
    @SerialName("challenge_token") val challengeToken: String,
    val channel: String,
    val captcha: String = "",
    @SerialName("captcha_ticket") val captchaTicket: String = "",
    @SerialName("captcha_challenge") val captchaChallenge: String = "",
    @SerialName("captcha_sign") val captchaSign: String = ""
)

@Serializable
data class CompleteLoginStepUpRequest(
    @SerialName("challenge_token") val challengeToken: String,
    @SerialName("email_otp") val emailOtp: String = "",
    @SerialName("sms_otp") val smsOtp: String = "",
    @SerialName("device_key_id") val deviceKeyId: String = "",
    @SerialName("device_public_key") val devicePublicKey: String = ""
)

@Serializable
data class PhoneBindingCodeRequest(
    @SerialName("challenge_token") val challengeToken: String,
    val phone: String,
    val captcha: String = "",
    @SerialName("captcha_ticket") val captchaTicket: String = "",
    @SerialName("captcha_challenge") val captchaChallenge: String = "",
    @SerialName("captcha_sign") val captchaSign: String = ""
)

@Serializable
data class CompletePhoneBindingRequest(
    @SerialName("challenge_token") val challengeToken: String,
    val phone: String,
    val code: String,
    @SerialName("device_key_id") val deviceKeyId: String = "",
    @SerialName("device_public_key") val devicePublicKey: String = ""
)

@Serializable
data class RegisterRequest(
    val country: String = "CN",
    val email: String,
    val code: String,
    val password: String,
    @SerialName("device_key_id") val deviceKeyId: String = "",
    @SerialName("device_public_key") val devicePublicKey: String = ""
)

@Serializable
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    @SerialName("new_password") val newPassword: String
)

@Serializable
data class Consent(
    val id: String,
    @SerialName("client_id") val clientId: String = "",
    @SerialName("app_name") val appName: String = "",
    @SerialName("icon_url") val iconUrl: String = "",
    val scopes: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ConsentsResponse(val items: List<Consent> = emptyList())

@Serializable
data class PublicSettingsEnvelope(val data: PublicSettings = PublicSettings())

@Serializable
data class PublicSettings(
    @SerialName("site_name") val siteName: String = "MySSO",
    @SerialName("site_name_en") val siteNameEn: String = "",
    @SerialName("enable_qr_login") val enableQrLogin: Boolean = false,
    @SerialName("enable_phone_verification") val enablePhoneVerification: Boolean = true,
    @SerialName("app_current_version_code") val appCurrentVersionCode: Int = 1,
    @SerialName("app_current_version_name") val appCurrentVersionName: String = "",
    @SerialName("app_download_url") val appDownloadUrl: String = "",
    @SerialName("app_force_update") val appForceUpdate: Boolean = false,
    @SerialName("user_center_announcement_enabled") val announcementEnabled: Boolean = false,
    @SerialName("user_center_announcement_content") val announcementContent: String = ""
)

@Serializable
data class UpdateProfileRequest(
    @SerialName("display_name") val displayName: String? = null,
    val gender: String? = null,
    @SerialName("preferred_locale") val preferredLocale: String? = null,
    val email: String? = null,
    val code: String? = null,
    @SerialName("current_password") val currentPassword: String? = null
)

@Serializable
data class UpdatePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String
)

@Serializable
data class UpdateMfaRequest(
    val enabled: Boolean,
    val method: String,
    @SerialName("current_password") val currentPassword: String,
    @SerialName("current_mfa_code") val currentMfaCode: String = ""
)

@Serializable
data class EmailCodeRequest(
    val email: String,
    val purpose: String,
    val country: String = "",
    val captcha: String = "",
    @SerialName("captcha_ticket") val captchaTicket: String = "",
    @SerialName("captcha_challenge") val captchaChallenge: String = "",
    @SerialName("captcha_sign") val captchaSign: String = ""
)

@Serializable
data class EmailCodeResponse(
    @SerialName("cooldown_seconds") val cooldownSeconds: Int = 0
)

@Serializable
data class CurrentMfaCodeRequest(
    @SerialName("current_password") val currentPassword: String,
    val captcha: String = "",
    @SerialName("captcha_ticket") val captchaTicket: String = "",
    @SerialName("captcha_challenge") val captchaChallenge: String = "",
    @SerialName("captcha_sign") val captchaSign: String = ""
)

@Serializable
data class CurrentMfaCodeResponse(
    val sent: Boolean = false,
    @SerialName("cooldown_seconds") val cooldownSeconds: Int = 0,
    val method: String = ""
)

@Serializable
data class CaptchaPrecheckRequest(
    val flow: String,
    val purpose: String,
    val target: String
)

@Serializable
data class CaptchaPrecheckEnvelope(val data: CaptchaPrecheckData = CaptchaPrecheckData())

@Serializable
data class CaptchaPrecheckData(
    val required: Boolean = false,
    val challenge: String = "",
    val sign: String = ""
)

@Serializable
data class CaptchaImageRequest(
    val flow: String,
    val purpose: String,
    val target: String,
    val challenge: String,
    val sign: String
)

@Serializable
data class CaptchaImageEnvelope(val data: CaptchaImageData = CaptchaImageData())

@Serializable
data class CaptchaImageData(
    val image: String = "",
    val ticket: String = ""
)

data class CaptchaPayload(
    val captcha: String = "",
    val ticket: String = "",
    val challenge: String = "",
    val sign: String = ""
)

@Serializable
data class QrPayload(
    val type: String = "",
    @SerialName("api_base") val apiBase: String = "",
    @SerialName("scan_token") val scanToken: String = "",
    @SerialName("expires_at") val expiresAt: String = ""
)

@Serializable
data class QrScanRequest(@SerialName("scan_token") val scanToken: String)

@Serializable
data class QrConfirmRequest(
    @SerialName("scan_token") val scanToken: String,
    val confirm: Boolean,
    @SerialName("device_key_id") val deviceKeyId: String = "",
    @SerialName("device_public_key") val devicePublicKey: String = ""
)

@Serializable
data class QrStatusResponse(
    val status: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    val user: User? = null
)
