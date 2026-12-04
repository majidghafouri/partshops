package ir.partshops.nativeapp.data.repository

import ir.partshops.nativeapp.data.remote.AcceptOfferResponse
import ir.partshops.nativeapp.data.remote.CategoriesResponse
import ir.partshops.nativeapp.data.remote.CategoryDto
import ir.partshops.nativeapp.data.remote.CreateRequestInput
import ir.partshops.nativeapp.data.remote.CreateRequestResponse
import ir.partshops.nativeapp.data.remote.ChangePasswordInput
import ir.partshops.nativeapp.data.remote.MarkNotificationsRequest
import ir.partshops.nativeapp.data.remote.MarkNotificationsResponse
import ir.partshops.nativeapp.data.remote.NotificationsResponse
import ir.partshops.nativeapp.data.remote.OfferInput
import ir.partshops.nativeapp.data.remote.OfferResponse
import ir.partshops.nativeapp.data.remote.PartshopApi
import ir.partshops.nativeapp.data.remote.RequestActionRequest
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.data.remote.RequestDetailResponse
import ir.partshops.nativeapp.data.remote.RequestsResponse
import ir.partshops.nativeapp.data.remote.SellerOffersResponse
import ir.partshops.nativeapp.data.remote.SellerProfileInput
import ir.partshops.nativeapp.data.remote.SellerProfileResponse
import ir.partshops.nativeapp.data.remote.TextResponse
import ir.partshops.nativeapp.data.remote.UpdateProfileInput
import ir.partshops.nativeapp.data.remote.apiCall

class PartshopRepository(private val api: PartshopApi) {

    suspend fun categories(flat: Boolean): List<CategoryDto> = apiCall {
        val response: CategoriesResponse = api.categories(if (flat) 1 else 0)
        response.categories
    }

    suspend fun customerRequests(): List<RequestDto> = apiCall {
        val response: RequestsResponse = api.customerRequests()
        response.requests
    }

    suspend fun request(id: String): RequestDto = apiCall {
        val response: RequestDetailResponse = api.request(id)
        response.request
    }

    suspend fun createRequest(input: CreateRequestInput): CreateRequestResponse = apiCall {
        api.createRequest(input)
    }

    suspend fun cancelRequest(id: String): TextResponse = apiCall {
        api.requestAction(id, RequestActionRequest("cancel"))
    }

    suspend fun shipRequest(id: String): TextResponse = apiCall {
        api.requestAction(id, RequestActionRequest("ship"))
    }

    suspend fun deliverRequest(id: String): TextResponse = apiCall {
        api.requestAction(id, RequestActionRequest("deliver"))
    }

    suspend fun createOffer(id: String, input: OfferInput): OfferResponse = apiCall {
        api.createOffer(id, input)
    }

    suspend fun acceptOffer(id: String): AcceptOfferResponse = apiCall {
        api.acceptOffer(id)
    }

    suspend fun notifications(): NotificationsResponse = apiCall {
        api.notifications()
    }

    suspend fun markNotificationRead(id: String): Int = apiCall {
        val response: MarkNotificationsResponse =
            api.markNotifications(MarkNotificationsRequest(id = id))
        response.unreadCount
    }

    suspend fun markAllNotificationsRead(): Int = apiCall {
        val response: MarkNotificationsResponse =
            api.markNotifications(MarkNotificationsRequest(all = true))
        response.unreadCount
    }

    suspend fun updateProfile(name: String?, city: String?): TextResponse = apiCall {
        api.updateProfile(UpdateProfileInput(name = name, city = city))
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): TextResponse =
        apiCall {
            api.changePassword(ChangePasswordInput(currentPassword, newPassword))
        }

    suspend fun sellerRequests(): List<RequestDto> = apiCall {
        val response: RequestsResponse = api.sellerRequests()
        response.requests
    }

    suspend fun sellerOffers(): SellerOffersResponse = apiCall {
        api.sellerOffers()
    }

    suspend fun sellerProfile(): SellerProfileResponse = apiCall {
        api.sellerProfile()
    }

    suspend fun updateSellerProfile(input: SellerProfileInput): TextResponse = apiCall {
        api.updateSellerProfile(input)
    }
}
