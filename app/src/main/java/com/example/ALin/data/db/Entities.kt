package com.example.ALin.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val isActive: Boolean = true,
    val autoSync: Boolean = true,
    val selectedModelId: String? = null
)

@Entity(
    tableName = "ai_models",
    foreignKeys = [
        ForeignKey(
            entity = ProviderEntity::class,
            parentColumns = ["id"],
            childColumns = ["providerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["providerId"])]
)
data class AIModelEntity(
    @PrimaryKey val modelId: String,
    val providerId: Long,
    val name: String,
    val ownedBy: String? = null
)

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarUrl: String? = null,
    val personality: String,
    val systemPrompt: String,
    val defaultModelId: String? = null,
    val isActive: Boolean = false,

    // Companion Settings
    val enableMultiBubble: Boolean = false,
    val enableRandomCheckIn: Boolean = false,
    val quietModeStart: String = "23:00",
    val quietModeEnd: String = "07:00",
    val contextLimit: Int = 20,
    val enableLongContext: Boolean = true,
    val chatBackgroundUrl: String? = null,
    val chatBackgroundOpacity: Float = 1f,
    val isMuted: Boolean = false,
    val coreMemory: String = "", // 核心记忆：存储关键人设关系、重要事件等
    val momentBackgroundUrl: String? = null, // 朋友圈背景图
    val voiceStyle: String = "", // 语音风格标签，如 "温柔"、"磁性"、"东北话" 等
    val enableVoiceReply: Boolean = false, // VIP专属：AI回复时自动生成语音
    val affinity: Int = 0, // 好感度积分
    val dailyAffinityCount: Int = 0, // 今日已获取好感度
    val lastAffinityDate: String = "", // 上次获取好感度的日期（yyyy-MM-dd）
    val showTimestamp: Boolean = false // 是否显示消息时间戳
)

@Entity(
    tableName = "moments",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class MomentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val content: String,
    val imageUrls: String = "", // JSON string of list of image URLs
    val timestamp: Long = System.currentTimeMillis(),
    val location: String? = null,
    val likes: Int = 0,
    val isLiked: Boolean = false
)

@Entity(
    tableName = "moment_comments",
    foreignKeys = [
        ForeignKey(
            entity = MomentEntity::class,
            parentColumns = ["id"],
            childColumns = ["momentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["momentId"])]
)
data class MomentCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val momentId: Long,
    val characterId: Long?, // null if user
    val userName: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    // 增加对 uuid 的唯一索引，防止云端数据重复拉取导致本地出现相同 UUID 的脏数据
    indices = [Index(value = ["characterId"]), Index(value = ["uuid"], unique = true)]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val stickerUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),

    // ======== 下面是为云端同步新增的字段 ========

    // 给 uuid 赋予默认值，这样你现有的 insert 代码不需要修改，新的消息会自动获得一个 UUID
    val uuid: String = UUID.randomUUID().toString(),

    // 0 = 未同步, 1 = 已同步
    val syncStatus: Int = 0,

    // ======== 语音回复（VIP专属）新增字段 ========
    // AI 回复的语音文件本地路径，null 表示无语音
    val audioUrl: String? = null,

    // ======== 引用回复 & 收藏 ========
    val replyToId: Long? = null,
    val replyToContent: String? = null,
    val isFavorite: Boolean = false,
    val imageUrl: String? = null // 图片消息本地路径
)

@Entity(tableName = "tts_providers")
data class TtsProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val modelId: String = "tts-1",
    val voiceId: String = "alloy",
    val speed: Double = 1.0,
    val isActive: Boolean = true,
    val availableVoices: String = "", // JSON string of available voices
    val availableModels: String = "" // JSON string of available models: modelId:modelName,modelId:modelName
)