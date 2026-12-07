package ir.partshops.nativeapp.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class ApiError(
    val error: String? = null,
    val field: String? = null,
)

// ---------- Auth / account ----------

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val role: String,
    val city: String? = null,
    val sellerProfileId: String? = null,
    val shopName: String? = null,
    val sellerStatus: String? = null,
)

@Serializable
data class MeResponse(val user: UserDto? = null)

@Serializable
data class AuthResponse(val message: String? = null, val user: UserDto? = null)

@Serializable
data class LoginRequest(val identifier: String, val password: String)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String,
    val city: String? = null,
)

@Serializable
data class OtpRequest(val email: String)

@Serializable
data class OtpRequestResponse(val message: String? = null, val devCode: String? = null)

@Serializable
data class OtpVerifyRequest(val email: String, val code: String)

@Serializable
data class GoogleNativeRequest(val idToken: String)

@Serializable
data class UpdateProfileInput(
    val name: String? = null,
    val city: String? = null,
    val phone: String? = null,
)

@Serializable
data class ChangePasswordInput(val currentPassword: String, val newPassword: String)

@Serializable
data class TextResponse(val message: String? = null, val status: String? = null)

@Serializable
data class DeliveryDefaultsDto(
    val name: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val address: String? = null,
    val carMake: String? = null,
    val carModel: String? = null,
    val carYear: Int? = null,
    val plateNumber: String? = null,
)

@Serializable
data class DeliveryDefaultsResponse(val defaults: DeliveryDefaultsDto? = null)

// ---------- Categories ----------

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val slug: String = "",
    val icon: String? = null,
    val parentId: String? = null,
    val sortOrder: Int? = null,
    val children: List<CategoryDto> = emptyList(),
    val requestCount: Int? = null,
    val sellerCount: Int? = null,
)

@Serializable
data class CategoryRef(val id: String, val name: String, val icon: String? = null)

@Serializable
data class CategoriesResponse(val categories: List<CategoryDto> = emptyList())

// ---------- Requests ----------

@Serializable
data class AttachmentDto(
    val id: String,
    val kind: String,
    val mimeType: String = "",
    val size: Int = 0,
    val durationSeconds: Int? = null,
    val url: String = "",
)

@Serializable
data class CustomerDto(val id: String, val name: String, val phone: String? = null)

@Serializable
data class RequestItemDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val brand: String? = null,
    val partNumber: String? = null,
    val quantity: Int = 1,
    val notes: String? = null,
    val category: CategoryRef,
    val attachments: List<AttachmentDto> = emptyList(),
)

@Serializable
data class SellerDto(
    val id: String,
    val shopName: String,
    val city: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val rating: Double = 0.0,
    val totalSales: Int = 0,
    val status: String = "PENDING",
    val description: String? = null,
)

@Serializable
data class OfferDto(
    val id: String,
    val totalPrice: Int,
    val deliveryFee: Int = 0,
    val estimatedDeliveryHours: Int? = null,
    val note: String? = null,
    val status: String,
    val createdAt: String,
    val seller: SellerDto,
    val isMine: Boolean? = null,
)

@Serializable
data class RequestDto(
    val id: String,
    val status: String,
    val createdAt: String,
    val expiresAt: String,
    val closedAt: String? = null,
    val city: String? = null,
    val address: String = "",
    val phone: String? = null,
    val plateNumber: String? = null,
    val carMake: String? = null,
    val carModel: String? = null,
    val carYear: Int? = null,
    val notes: String? = null,
    val customer: CustomerDto,
    val items: List<RequestItemDto> = emptyList(),
    val attachments: List<AttachmentDto> = emptyList(),
    val offers: List<OfferDto> = emptyList(),
    val offerCount: Int = 0,
    val myOffer: OfferDto? = null,
    val acceptedOffer: OfferDto? = null,
    val acceptedSeller: SellerDto? = null,
    val hasMatchingCategory: Boolean? = null,
)

@Serializable
data class RequestsResponse(val requests: List<RequestDto> = emptyList())

@Serializable
data class RequestDetailResponse(val request: RequestDto)

@Serializable
data class AttachmentInput(
    val pathname: String,
    val kind: String,
    val durationSeconds: Int? = null,
)

@Serializable
data class UploadResponse(
    val pathname: String,
    val url: String? = null,
    val type: String? = null,
)

@Serializable
data class CreateItemInput(
    val categoryId: String,
    val title: String,
    val description: String? = null,
    val brand: String? = null,
    val partNumber: String? = null,
    val quantity: Int = 1,
    val notes: String? = null,
    val attachments: List<AttachmentInput> = emptyList(),
)

@Serializable
data class CreateRequestInput(
    val items: List<CreateItemInput>,
    val attachments: List<AttachmentInput> = emptyList(),
    val city: String? = null,
    val address: String,
    val phone: String? = null,
    val plateNumber: String? = null,
    val carMake: String? = null,
    val carModel: String? = null,
    val carYear: Int? = null,
    val notes: String? = null,
)

@Serializable
data class CreatedRequestRef(val id: String, val expiresAt: String? = null, val status: String? = null)

@Serializable
data class CreateRequestResponse(
    val message: String? = null,
    val request: CreatedRequestRef? = null,
)

@Serializable
data class RequestActionRequest(val action: String)

@Serializable
data class OfferInput(
    val totalPrice: Int,
    val deliveryFee: Int = 0,
    val estimatedDeliveryHours: Int? = null,
    val note: String? = null,
)

@Serializable
data class OfferRef(val id: String, val totalPrice: Int = 0, val deliveryFee: Int = 0)

@Serializable
data class OfferResponse(val message: String? = null, val offer: OfferRef? = null)

@Serializable
data class AcceptOfferResponse(
    val message: String? = null,
    val request: CreatedRequestRef? = null,
)

// ---------- Notifications ----------

@Serializable
data class NotificationDto(
    val id: String,
    val type: String,
    val title: String,
    val message: String,
    val requestId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String,
)

@Serializable
data class NotificationsResponse(
    val unreadCount: Int = 0,
    val notifications: List<NotificationDto> = emptyList(),
)

@Serializable
data class MarkNotificationsRequest(val id: String? = null, val all: Boolean? = null)

@Serializable
data class MarkNotificationsResponse(val message: String? = null, val unreadCount: Int = 0)

// ---------- FCM ----------

@Serializable
data class FcmTokenRequest(val token: String)

// ---------- Seller ----------

@Serializable
data class SellerProfileUserDto(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
)

@Serializable
data class SellerProfileDto(
    val id: String,
    val shopName: String,
    val description: String? = null,
    val logo: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val address: String? = null,
    val status: String,
    val rejectionReason: String? = null,
    val rating: Double = 0.0,
    val totalSales: Int = 0,
    val categories: List<CategoryRef> = emptyList(),
    val user: SellerProfileUserDto? = null,
)

@Serializable
data class SellerProfileResponse(val profile: SellerProfileDto? = null)

@Serializable
data class SellerProfileInput(
    val shopName: String,
    val description: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val address: String? = null,
    val categoryIds: List<String>,
)

@Serializable
data class SellerOfferRequestDto(
    val id: String,
    val status: String,
    val createdAt: String,
    val expiresAt: String,
    val city: String? = null,
    val items: List<SellerOfferItemDto> = emptyList(),
)

@Serializable
data class SellerOfferItemDto(
    val id: String,
    val title: String,
    val category: CategoryRef,
)

@Serializable
data class SellerOfferDto(
    val id: String,
    val totalPrice: Int,
    val deliveryFee: Int = 0,
    val estimatedDeliveryHours: Int? = null,
    val note: String? = null,
    val status: String,
    val createdAt: String,
    val request: SellerOfferRequestDto,
)

@Serializable
data class SellerOffersResponse(
    val offers: List<SellerOfferDto> = emptyList(),
    val acceptedRequests: List<RequestDto> = emptyList(),
)
