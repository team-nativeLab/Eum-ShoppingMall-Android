package com.nativelap.eumshoppingmall.core.network

import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Authenticated account endpoints. JsonElement keeps the wire boundary tolerant while preserving server fields. */
interface AccountApiService {
    @GET("api/v1/me")
    suspend fun getMe(): Response<ApiEnvelope<ApiMe>>

    @PATCH("api/v1/me")
    suspend fun updateMe(@Body body: ApiProfileUpdateRequest): Response<ApiEnvelope<ApiMe>>

    @PATCH("api/v1/me/password")
    suspend fun updatePassword(@Body body: ApiPasswordChangeRequest): Response<ApiEnvelope<JsonElement>>

    @PUT("api/v1/me/marketing-consent")
    suspend fun updateMarketingConsent(@Body body: ApiMarketingConsentRequest): Response<ApiEnvelope<ApiMarketingConsentResponse>>

    @GET("api/v1/me/social-accounts")
    suspend fun getSocialAccounts(): Response<ApiEnvelope<List<ApiSocialAccount>>>

    @POST("api/v1/me/social-accounts/{provider}")
    suspend fun linkSocialAccount(@Path("provider") provider: String, @Body body: ApiSocialLinkRequest): Response<ApiEnvelope<List<ApiSocialAccount>>>

    @DELETE("api/v1/me/social-accounts/{provider}")
    suspend fun unlinkSocialAccount(@Path("provider") provider: String): Response<ApiEnvelope<JsonElement>>

    @PUT("api/v1/me/business")
    suspend fun updateBusiness(@Body body: ApiBusinessRequest): Response<ApiEnvelope<ApiBusinessProfile>>

    @DELETE("api/v1/me/business")
    suspend fun deleteBusiness(): Response<ApiEnvelope<JsonElement>>

    @GET("api/v1/me/addresses")
    suspend fun getAddresses(): Response<ApiEnvelope<List<ApiAddress>>>

    @POST("api/v1/me/addresses")
    suspend fun createAddress(@Body body: ApiAddressRequest): Response<ApiEnvelope<ApiAddress>>

    @PUT("api/v1/me/addresses/{addressId}")
    suspend fun updateAddress(@Path("addressId") id: Long, @Body body: ApiAddressRequest): Response<ApiEnvelope<ApiAddress>>

    @DELETE("api/v1/me/addresses/{addressId}")
    suspend fun deleteAddress(@Path("addressId") id: Long): Response<ApiEnvelope<JsonElement>>

    @GET("api/v1/me/coupons")
    suspend fun getCoupons(): Response<ApiEnvelope<List<ApiCoupon>>>

    @GET("api/v1/me/coupons/offers")
    suspend fun getCouponOffers(): Response<ApiEnvelope<List<ApiCouponOffer>>>

    @POST("api/v1/me/coupons/{couponId}/download")
    suspend fun downloadCoupon(@Path("couponId") id: Long): Response<ApiEnvelope<ApiCoupon>>

    @POST("api/v1/me/coupons/redeem")
    suspend fun redeemCoupon(@Body body: ApiCouponRedeemRequest): Response<ApiEnvelope<ApiCoupon>>

    @GET("api/v1/me/points")
    suspend fun getPoints(@Query("page") page: Int, @Query("size") size: Int): Response<ApiEnvelope<ApiPoints>>

    @GET("api/v1/me/withdrawal-check")
    suspend fun getWithdrawalCheck(): Response<ApiEnvelope<ApiWithdrawalCheck>>

    @HTTP(method = "DELETE", path = "api/v1/me", hasBody = true)
    suspend fun withdraw(@Body body: ApiWithdrawalRequest, @retrofit2.http.Tag session: AuthenticatedSessionTag): Response<ApiEnvelope<JsonElement>>
}

interface AppAuthApiService {
    @POST("api/v1/app/auth/login")
    suspend fun login(@Body body: ApiLoginRequest): Response<ApiEnvelope<ApiAuthResult>>

    @POST("api/v1/app/auth/refresh")
    suspend fun refresh(@Body body: ApiRefreshRequest): Response<ApiEnvelope<ApiAuthResult>>

    @POST("api/v1/app/auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String, @Body body: ApiRefreshRequest): Response<ApiEnvelope<JsonElement>>

    @POST("api/v1/app/auth/social/{provider}/login")
    suspend fun socialLogin(@Path("provider") provider: String, @Body body: ApiProviderTokenRequest): Response<ApiEnvelope<ApiAuthResult>>

    @POST("api/v1/app/auth/social/signup")
    suspend fun socialSignup(@Body body: ApiSocialSignupRequest): Response<ApiEnvelope<ApiAuthResult>>
}
