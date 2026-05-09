package com.example.ALin.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ModelListResponse(
    val data: List<ModelResponse>
)

@JsonClass(generateAdapter = true)
data class ModelResponse(
    val id: String,
    @Json(name = "object") val objectType: String? = null,
    val created: Long? = null,
    @Json(name = "owned_by") val ownedBy: String? = null
)

@JsonClass(generateAdapter = true)
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ChatMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ChatResponse(
    val id: String,
    val choices: List<Choice>
)

@JsonClass(generateAdapter = true)
data class Choice(
    val message: ChatMessage,
    val finish_reason: String?
)

@JsonClass(generateAdapter = true)
data class StickerResponse(
    val code: Int,
    val emotion: String,
    val url: String
)

// --- Auth Models ---

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val username: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val code: Int,
    val message: String,
    val data: AuthData? = null
)

@JsonClass(generateAdapter = true)
data class AuthData(
    @Json(name = "user_id") val userId: Int,
    val username: String
)

@JsonClass(generateAdapter = true)
data class CommonResponse(
    val code: Int,
    val message: String
)

// --- VIP and Recharge Models ---

@JsonClass(generateAdapter = true)
data class RedeemRequest(
    val username: String,
    val code: String
)

@JsonClass(generateAdapter = true)
data class RedeemResponse(
    val success: Boolean,
    val message: String,
    @Json(name = "vip_name") val vipName: String? = null,
    @Json(name = "vip_level") val vipLevel: Int? = null,
    @Json(name = "remaining_days") val remainingDays: Int? = null,
    @Json(name = "expire_time") val expireTime: String? = null
)

@JsonClass(generateAdapter = true)
data class VipStatusResponse(
    @Json(name = "vip_level") val vipLevel: Int,
    @Json(name = "vip_name") val vipName: String,
    @Json(name = "expire_time") val expireTime: String?
)

@JsonClass(generateAdapter = true)
data class CheckinRequest(
    val username: String
)

@JsonClass(generateAdapter = true)
data class CheckinResponse(
    val success: Boolean,
    val message: String = "",
    val streak: Int = 0,
    @Json(name = "checked_today") val checkedToday: Boolean = false,
    @Json(name = "points_added") val pointsAdded: Int = 0,
    @Json(name = "points_total") val pointsTotal: Int = 0
)

@JsonClass(generateAdapter = true)
data class CheckinStatusResponse(
    val success: Boolean,
    @Json(name = "checked_today") val checkedToday: Boolean,
    val streak: Int,
    val message: String
)

@JsonClass(generateAdapter = true)
data class PointsInfoResponse(
    @Json(name = "total_points") val totalPoints: Int = 0,
    @Json(name = "checkin_points") val checkinPoints: Int = 0,
    @Json(name = "recharge_points") val rechargePoints: Int = 0
)

@JsonClass(generateAdapter = true)
data class RechargeUrlResponse(
    val url: String? = null,
    val message: String = ""
)

// --- Sync Models ---

@JsonClass(generateAdapter = true)
data class ChatMessageSyncItem(
    @Json(name = "local_msg_id") val localMsgId: String,
    val role: String,
    val content: String,
    val timestamp: Long
)

@JsonClass(generateAdapter = true)
data class SyncUploadRequest(
    @Json(name = "user_id") val userId: String,
    val messages: List<ChatMessageSyncItem>
)

@JsonClass(generateAdapter = true)
data class SyncResponse(
    val success: Boolean,
    val message: String,
    @Json(name = "synced_count") val syncedCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class SyncMomentsRequest(
    @Json(name = "user_id") val userId: String,
    @Json(name = "moments_data") val momentsData: String
)

@JsonClass(generateAdapter = true)
data class SyncMomentsResponse(
    val success: Boolean,
    val message: String,
    @Json(name = "moments_data") val momentsData: String = ""
)

// --- TTS Models ---

@JsonClass(generateAdapter = true)
data class TtsRequest(
    val model: String,
    val input: String,
    val voice: String,
    val response_format: String = "mp3",
    val speed: Double = 1.0
)

@JsonClass(generateAdapter = true)
data class TtsVoicesResponse(
    val data: List<TtsVoiceItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TtsVoiceItem(
    val voice_id: String,
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val preview_url: String? = null
)

@JsonClass(generateAdapter = true)
data class TtsModelsResponse(
    val data: List<TtsModelItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TtsModelItem(
    val id: String,
    @Json(name = "owned_by") val ownedBy: String? = null
)

