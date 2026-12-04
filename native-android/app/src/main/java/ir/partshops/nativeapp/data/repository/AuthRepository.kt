package ir.partshops.nativeapp.data.repository

import ir.partshops.nativeapp.data.local.PersistentCookieJar
import ir.partshops.nativeapp.data.remote.ApiException
import ir.partshops.nativeapp.data.remote.AuthResponse
import ir.partshops.nativeapp.data.remote.GoogleNativeRequest
import ir.partshops.nativeapp.data.remote.LoginRequest
import ir.partshops.nativeapp.data.remote.OtpRequest
import ir.partshops.nativeapp.data.remote.OtpRequestResponse
import ir.partshops.nativeapp.data.remote.OtpVerifyRequest
import ir.partshops.nativeapp.data.remote.PartshopApi
import ir.partshops.nativeapp.data.remote.RegisterRequest
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.data.remote.apiCall

class AuthRepository(
    private val api: PartshopApi,
    private val cookieJar: PersistentCookieJar,
) {

    suspend fun currentUser(): UserDto = apiCall {
        api.me().user ?: throw ApiException(401, "ابتدا وارد شوید")
    }

    suspend fun login(identifier: String, password: String): UserDto = apiCall {
        api.login(LoginRequest(identifier.trim(), password)).user
            ?: throw ApiException(0, "پاسخ سرور نامعتبر بود")
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        role: String,
        city: String?,
    ): UserDto = apiCall {
        api.register(
            RegisterRequest(
                name = name.trim(),
                email = email.trim().lowercase(),
                password = password,
                role = role,
                city = city?.trim()?.ifBlank { null },
            )
        ).user ?: throw ApiException(0, "پاسخ سرور نامعتبر بود")
    }

    suspend fun requestOtp(email: String): OtpRequestResponse = apiCall {
        api.requestOtp(OtpRequest(email.trim().lowercase()))
    }

    suspend fun verifyOtp(email: String, code: String): UserDto = apiCall {
        api.verifyOtp(OtpVerifyRequest(email.trim().lowercase(), code.trim())).user
            ?: throw ApiException(0, "پاسخ سرور نامعتبر بود")
    }

    suspend fun googleSignIn(idToken: String): UserDto = apiCall {
        api.googleNative(GoogleNativeRequest(idToken)).user
            ?: throw ApiException(0, "پاسخ سرور نامعتبر بود")
    }

    suspend fun logout() {
        runCatching { api.logout() }
        cookieJar.clear()
    }
}
