package com.example.ALin.data.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface ModelApi {
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("models")
    suspend fun getModels(
        @Header("Authorization") apiKey: String
    ): ModelListResponse
}

interface ChatApi {
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @POST("chat/completions")
    suspend fun chatCompletion(
        @Header("Authorization") apiKey: String,
        @Body request: ChatRequest
    ): ChatResponse
}

interface StickerApi {
    @GET("sticker_api.php")
    suspend fun getSticker(
        @Query("emotion") emotion: String
    ): StickerResponse
}

interface TtsApi {
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("audio/voices")
    suspend fun getVoices(
        @Header("Authorization") apiKey: String
    ): TtsVoicesResponse

    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("audio/models")
    suspend fun getModels(
        @Header("Authorization") apiKey: String
    ): TtsModelsResponse

    @Headers("Accept: audio/mpeg", "User-Agent: ALin/1.0.0")
    @retrofit2.http.Streaming
    @POST("audio/speech")
    suspend fun generateSpeech(
        @Header("Authorization") apiKey: String,
        @Body request: TtsRequest
    ): okhttp3.ResponseBody
}

interface AlinBackendApi {
    // Auth
    @POST("api/app/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("api/app/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @GET("api/app/check_db")
    suspend fun checkDb(): CommonResponse

    // VIP and Redeem
    @POST("api/redeem")
    suspend fun redeemCode(@Body request: RedeemRequest): RedeemResponse

    @GET("api/user/{username}/vip")
    suspend fun getVipStatus(@retrofit2.http.Path("username") username: String): VipStatusResponse

    // Points and Checkin
    @POST("api/checkin")
    suspend fun checkin(@Body request: CheckinRequest): CheckinResponse

    @GET("api/checkin/status/{username}")
    suspend fun getCheckinStatus(@retrofit2.http.Path("username") username: String): CheckinStatusResponse

    @GET("api/user/{username}/points")
    suspend fun getUserPoints(@retrofit2.http.Path("username") username: String): PointsInfoResponse

    // Recharge
    @GET("api/recharge/url")
    suspend fun getRechargeUrl(@Query("username") username: String): RechargeUrlResponse

    // Sync
    @POST("api/sync/upload")
    suspend fun uploadMessages(
        @Header("X-User-Id") userId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String,
        @Body request: SyncUploadRequest
    ): SyncResponse

    @GET("api/sync/download/{user_id}")
    suspend fun downloadMessages(
        @retrofit2.http.Path("user_id") userId: String,
        @Header("X-User-Id") verifiedUserId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String
    ): List<ChatMessageSyncItem>

    @POST("api/sync/moments/upload")
    suspend fun uploadMoments(
        @Header("X-User-Id") userId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String,
        @Body request: SyncMomentsRequest
    ): SyncResponse

    @GET("api/sync/moments/download/{user_id}")
    suspend fun downloadMoments(
        @retrofit2.http.Path("user_id") userId: String,
        @Header("X-User-Id") verifiedUserId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String
    ): SyncMomentsResponse

    @retrofit2.http.DELETE("api/sync/chat")
    suspend fun deleteCloudChat(
        @Header("X-User-Id") userId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String
    ): SyncResponse
}

