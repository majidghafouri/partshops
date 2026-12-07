package ir.partshops.nativeapp.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface PartshopApi {

    @GET("api/auth/me")
    suspend fun me(): MeResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/auth/otp/request")
    suspend fun requestOtp(@Body body: OtpRequest): OtpRequestResponse

    @POST("api/auth/otp/verify")
    suspend fun verifyOtp(@Body body: OtpVerifyRequest): AuthResponse

    @POST("api/auth/google/native")
    suspend fun googleNative(@Body body: GoogleNativeRequest): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): TextResponse

    @POST("api/auth/password")
    suspend fun changePassword(@Body body: ChangePasswordInput): TextResponse

    @PATCH("api/account/profile")
    suspend fun updateProfile(@Body body: UpdateProfileInput): TextResponse

    @GET("api/categories")
    suspend fun categories(@Query("flat") flat: Int = 0): CategoriesResponse

    @GET("api/account/defaults")
    suspend fun deliveryDefaults(): DeliveryDefaultsResponse

    @GET("api/requests")
    suspend fun customerRequests(): RequestsResponse

    @GET("api/requests/{id}")
    suspend fun request(@Path("id") id: String): RequestDetailResponse

    @POST("api/requests")
    suspend fun createRequest(@Body body: CreateRequestInput): CreateRequestResponse

    @PATCH("api/requests/{id}")
    suspend fun requestAction(
        @Path("id") id: String,
        @Body body: RequestActionRequest,
    ): TextResponse

    @POST("api/requests/{id}/offers")
    suspend fun createOffer(
        @Path("id") id: String,
        @Body body: OfferInput,
    ): OfferResponse

    @POST("api/offers/{id}/accept")
    suspend fun acceptOffer(@Path("id") id: String): AcceptOfferResponse

    @GET("api/notifications")
    suspend fun notifications(): NotificationsResponse

    @PATCH("api/notifications")
    suspend fun markNotifications(@Body body: MarkNotificationsRequest): MarkNotificationsResponse

    @GET("api/seller/requests")
    suspend fun sellerRequests(@Query("scope") scope: String? = null): RequestsResponse

    @GET("api/seller/offers")
    suspend fun sellerOffers(): SellerOffersResponse

    @GET("api/seller/profile")
    suspend fun sellerProfile(): SellerProfileResponse

    @PATCH("api/seller/profile")
    suspend fun updateSellerProfile(@Body body: SellerProfileInput): TextResponse

    @POST("api/notifications/fcm-token")
    suspend fun registerFcmToken(@Body body: FcmTokenRequest): TextResponse

    @DELETE("api/notifications/fcm-token")
    suspend fun deleteFcmToken(): TextResponse

    @Multipart
    @POST("api/uploads")
    suspend fun uploadAttachment(
        @Part("kind") kind: RequestBody,
        @Part file: MultipartBody.Part,
    ): UploadResponse
}
