package com.XiaoBaiAccount.mobile.data

import android.util.Log
import com.XiaoBaiAccount.mobile.BuildConfig
import com.XiaoBaiAccount.mobile.risk.RiskHeaderInterceptor
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

class MySSOApi(private val store: SecureSessionStore) {
    private val logTag = "MySSOApi"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()
    private val cookieJar = SessionCookieJar(store)
    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .addInterceptor(RiskHeaderInterceptor(store.appContext))
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .build()

    suspend fun publicSettings(): PublicSettingsEnvelope = get("/public/settings")
    suspend fun captchaPrecheck(request: CaptchaPrecheckRequest): CaptchaPrecheckEnvelope = post("/public/captcha/precheck", request)
    suspend fun captchaImage(request: CaptchaImageRequest): CaptchaImageEnvelope = post("/public/captcha", request)
    suspend fun me(): MeResponse = get("/me")
    suspend fun consents(): ConsentsResponse = get("/consents")
    suspend fun login(request: PasswordLoginRequest): LoginResponse = post("/auth/login", request.withDeviceBinding())
    suspend fun completeMfaLogin(request: CompleteMfaLoginRequest): LoginResponse = post("/auth/login-mfa", request.withDeviceBinding())
    suspend fun resendMfaLogin(request: ResendMfaLoginRequest): EmailCodeResponse = post("/auth/login-mfa/resend", request)
    suspend fun sendLoginStepUpCode(request: SendLoginStepUpCodeRequest): EmailCodeResponse = post("/auth/login-step-up/code", request)
    suspend fun completeLoginStepUp(request: CompleteLoginStepUpRequest): LoginResponse = post("/auth/login-step-up/complete", request.withDeviceBinding())
    suspend fun sendPhoneBindingCode(request: PhoneBindingCodeRequest): EmailCodeResponse = post("/auth/phone-binding/code", request)
    suspend fun completePhoneBinding(request: CompletePhoneBindingRequest): LoginResponse = post("/auth/phone-binding/complete", request.withDeviceBinding())
    suspend fun register(request: RegisterRequest): LoginResponse = post("/auth/register", request.withDeviceBinding())
    suspend fun resetPassword(request: ResetPasswordRequest) {
        postRaw("/auth/reset-password", json.encodeToString(request))
    }
    suspend fun sendEmailCode(request: EmailCodeRequest): EmailCodeResponse = post("/auth/email-code", request)
    suspend fun logout() {
        postRaw("/auth/logout", "{}")
        store.clearSession()
    }
    suspend fun updateProfile(request: UpdateProfileRequest): MeResponse = put("/me/profile", request)
    suspend fun updatePassword(request: UpdatePasswordRequest) {
        putRaw("/me/password", json.encodeToString(request))
    }
    suspend fun updateMfa(request: UpdateMfaRequest): MeResponse = put("/me/mfa", request)
    suspend fun sendCurrentMfaCode(request: CurrentMfaCodeRequest): CurrentMfaCodeResponse = post("/me/mfa/code", request)
    suspend fun revokeConsent(id: String) {
        postRaw("/consents/$id/revoke", "{}")
    }
    suspend fun scanQr(scanToken: String): QrStatusResponse = post("/auth/qr-login/scan", QrScanRequest(scanToken))
    suspend fun confirmQr(scanToken: String, confirm: Boolean): QrStatusResponse = post("/auth/qr-login/confirm", QrConfirmRequest(scanToken, confirm).withDeviceBinding())

    private suspend inline fun <reified T> get(path: String): T = request(path, "GET", null)
    private suspend inline fun <reified Req : Any, reified Res> post(path: String, body: Req): Res =
        request(path, "POST", json.encodeToString(body))
    private suspend inline fun <reified Req : Any, reified Res> put(path: String, body: Req): Res =
        request(path, "PUT", json.encodeToString(body))

    private suspend fun postRaw(path: String, body: String) {
        request<Unit>(path, "POST", body)
    }

    private suspend fun putRaw(path: String, body: String) {
        request<Unit>(path, "PUT", body)
    }

    private suspend inline fun <reified T> request(path: String, method: String, body: String?): T {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val url = "${store.apiBase.trimEnd('/')}$path"
            val builder = Request.Builder().url(url)
            val requestBody = body?.toRequestBody(mediaType)
            when (method) {
                "GET" -> builder.get()
                "POST" -> builder.post(requestBody ?: "{}".toRequestBody(mediaType))
                "PUT" -> builder.put(requestBody ?: "{}".toRequestBody(mediaType))
            }
            signSessionRequest(builder, method, url, body)
            val response = client.newCall(builder.build()).execute()
            saveSessionCookieFromHeaders(response.headers("Set-Cookie"))
            val text = response.body.string()
            if (BuildConfig.DEBUG) {
                Log.d(
                    logTag,
                    "$method $path -> ${response.code}, setSessionCookie=${response.headers("Set-Cookie").any { it.startsWith("mysso_session=", ignoreCase = true) }}, hasSession=${store.sessionCookie.isNotBlank()}"
                )
            }
            if (!response.isSuccessful) {
                val error = runCatching { json.decodeFromString<ApiErrorEnvelope>(text) }.getOrNull()
                throw ApiException(
                    message = error?.error ?: response.message,
                    status = response.code,
                    captchaRequired = error?.captchaRequired ?: false,
                    retryAfterSeconds = error?.retryAfterSeconds ?: 0,
                    captchaFlow = error?.captchaFlow ?: "",
                    captchaPurpose = error?.captchaPurpose ?: "",
                )
            }
            if (T::class == Unit::class) Unit as T else json.decodeFromString<T>(text)
        }
    }

    private fun saveSessionCookieFromHeaders(headers: List<String>) {
        val raw = headers.firstOrNull { it.startsWith("mysso_session=", ignoreCase = true) } ?: return
        val pair = raw.substringBefore(";").trim()
        val value = pair.substringAfter("=", missingDelimiterValue = "")
        if (value.isBlank()) {
            store.clearSession()
        } else {
            store.sessionCookie = pair
        }
    }

    private fun PasswordLoginRequest.withDeviceBinding() = copy(
        deviceKeyId = store.deviceKeyStore.keyId,
        devicePublicKey = store.deviceKeyStore.publicKeyBase64()
    )

    private fun CompleteMfaLoginRequest.withDeviceBinding() = copy(
        deviceKeyId = store.deviceKeyStore.keyId,
        devicePublicKey = store.deviceKeyStore.publicKeyBase64()
    )

    private fun CompleteLoginStepUpRequest.withDeviceBinding() = copy(
        deviceKeyId = store.deviceKeyStore.keyId,
        devicePublicKey = store.deviceKeyStore.publicKeyBase64()
    )

    private fun CompletePhoneBindingRequest.withDeviceBinding() = copy(
        deviceKeyId = store.deviceKeyStore.keyId,
        devicePublicKey = store.deviceKeyStore.publicKeyBase64()
    )

    private fun RegisterRequest.withDeviceBinding() = copy(
        deviceKeyId = store.deviceKeyStore.keyId,
        devicePublicKey = store.deviceKeyStore.publicKeyBase64()
    )

    private fun QrConfirmRequest.withDeviceBinding() = copy(
        deviceKeyId = store.deviceKeyStore.keyId,
        devicePublicKey = store.deviceKeyStore.publicKeyBase64()
    )

    private fun signSessionRequest(builder: Request.Builder, method: String, url: String, body: String?) {
        if (store.sessionCookie.isBlank()) return
        val requestURL = url.toHttpUrl()
        val requestURI = buildString {
            append(requestURL.encodedPath)
            requestURL.encodedQuery?.let {
                append('?')
                append(it)
            }
        }
        val bodyBytes = (body ?: "").toByteArray(Charsets.UTF_8)
        val bodyHash = MessageDigest.getInstance("SHA-256").digest(bodyBytes).toHex()
        val timestamp = Instant.now().toString()
        val nonce = UUID.randomUUID().toString()
        val payload = listOf(
            method.uppercase(),
            requestURI,
            timestamp,
            nonce,
            bodyHash
        ).joinToString("\n")
        val signature = store.deviceKeyStore.sign(payload)
        builder.header("X-Device-Key-ID", store.deviceKeyStore.keyId)
        builder.header("X-Device-Timestamp", timestamp)
        builder.header("X-Device-Nonce", nonce)
        builder.header("X-Device-Body-SHA256", bodyHash)
        builder.header("X-Device-Signature", signature)
    }

    fun decodeQrPayload(raw: String): QrPayload {
        return try {
            json.decodeFromString<QrPayload>(raw)
        } catch (error: SerializationException) {
            QrPayload()
        }
    }
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

class ApiException(
    message: String,
    val status: Int,
    val captchaRequired: Boolean = false,
    val retryAfterSeconds: Int = 0,
    val captchaFlow: String = "",
    val captchaPurpose: String = "",
) : IOException(message)

@kotlinx.serialization.Serializable
private data class ApiErrorEnvelope(
    val error: String = "request failed",
    @kotlinx.serialization.SerialName("captcha_required") val captchaRequired: Boolean = false,
    @kotlinx.serialization.SerialName("retry_after_seconds") val retryAfterSeconds: Int = 0,
    @kotlinx.serialization.SerialName("captcha_flow") val captchaFlow: String = "",
    @kotlinx.serialization.SerialName("captcha_purpose") val captchaPurpose: String = "",
)

private class SessionCookieJar(private val store: SecureSessionStore) : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.firstOrNull { it.name == "mysso_session" }?.let {
            store.sessionCookie = "${it.name}=${it.value}"
            if (BuildConfig.DEBUG) {
                Log.d("MySSOApi", "CookieJar saved mysso_session for ${url.host}")
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val raw = store.sessionCookie
        if (raw.isBlank()) return emptyList()
        return listOfNotNull(Cookie.parse(url, raw))
    }
}
