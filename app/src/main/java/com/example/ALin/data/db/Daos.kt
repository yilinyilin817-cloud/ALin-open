package com.example.ALin.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers")
    fun getAllProviders(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers WHERE id = :id")
    suspend fun getProviderById(id: Long): ProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: ProviderEntity): Long

    @Update
    suspend fun updateProvider(provider: ProviderEntity)

    @Delete
    suspend fun deleteProvider(provider: ProviderEntity)
}

@Dao
interface AIModelDao {
    @Query("SELECT * FROM ai_models WHERE providerId = :providerId")
    fun getModelsByProvider(providerId: Long): Flow<List<AIModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModels(models: List<AIModelEntity>)

    @Query("DELETE FROM ai_models WHERE providerId = :providerId")
    suspend fun deleteModelsByProvider(providerId: Long)

    @Query("SELECT * FROM ai_models WHERE modelId = :modelId")
    suspend fun getModelById(modelId: String): AIModelEntity?

    @Query("SELECT * FROM ai_models")
    fun getAllModels(): Flow<List<AIModelEntity>>
}

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters")
    fun getAllCharacters(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getCharacterById(id: Long): CharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterEntity): Long

    @Update
    suspend fun updateCharacter(character: CharacterEntity)

    @Delete
    suspend fun deleteCharacter(character: CharacterEntity)

    @Query("UPDATE characters SET affinity = affinity + :amount WHERE id = :characterId")
    suspend fun incrementAffinity(characterId: Long, amount: Int)

    @Query("UPDATE characters SET dailyAffinityCount = dailyAffinityCount + :amount, lastAffinityDate = :today WHERE id = :characterId")
    suspend fun incrementDailyAffinity(characterId: Long, amount: Int, today: String)

    @Query("UPDATE characters SET dailyAffinityCount = 0 WHERE lastAffinityDate != :today")
    suspend fun resetDailyAffinity(today: String)

    @Query("SELECT dailyAffinityCount FROM characters WHERE id = :characterId")
    suspend fun getDailyAffinityCount(characterId: Long): Int
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE characterId = :characterId ORDER BY timestamp ASC")
    fun getMessagesByCharacter(characterId: Long): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE characterId = :characterId")
    suspend fun deleteMessagesByCharacter(characterId: Long)

    @Query("SELECT * FROM chat_messages")
    suspend fun getAllMessages(): List<ChatMessageEntity>

    // ======== 下面是为云端同步新增的方法 ========

    // 1. 查询所有未同步的消息（用于备份上传）
    @Query("SELECT * FROM chat_messages WHERE syncStatus = 0")
    suspend fun getUnsyncedMessages(): List<ChatMessageEntity>

    // 2. 备份成功后，将这批上传过的消息标记为已同步
    @Query("UPDATE chat_messages SET syncStatus = 1 WHERE uuid IN (:uuids)")
    suspend fun markMessagesAsSynced(uuids: List<String>)

    // 3. 批量插入云端拉取的消息（IGNORE 策略防止相同 UUID 重复插入报错）
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnoreMessages(messages: List<ChatMessageEntity>)

    // 删除单条消息
    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)

    // 更新收藏状态
    @Query("UPDATE chat_messages SET isFavorite = :isFavorite WHERE id = :messageId")
    suspend fun updateMessageFavorite(messageId: Long, isFavorite: Boolean)

    // 删除消息对象
    suspend fun deleteMessage(message: ChatMessageEntity) {
        deleteMessageById(message.id)
    }
}

@Dao
interface MomentDao {
    @Query("SELECT * FROM moments ORDER BY timestamp DESC")
    fun getAllMoments(): Flow<List<MomentEntity>>

    @Query("SELECT * FROM moments WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getMomentsByCharacter(characterId: Long): Flow<List<MomentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoment(moment: MomentEntity): Long

    @Update
    suspend fun updateMoment(moment: MomentEntity)

    @Delete
    suspend fun deleteMoment(moment: MomentEntity)

    @Query("SELECT * FROM moments WHERE id = :id")
    suspend fun getMomentById(id: Long): MomentEntity?

    // Comments
    @Query("SELECT * FROM moment_comments WHERE momentId = :momentId ORDER BY timestamp ASC")
    fun getCommentsByMoment(momentId: Long): Flow<List<MomentCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: MomentCommentEntity)

    @Query("SELECT * FROM moments")
    suspend fun getAllMomentsSync(): List<MomentEntity>
}

@Dao
interface TtsProviderDao {
    @Query("SELECT * FROM tts_providers")
    fun getAllTtsProviders(): Flow<List<TtsProviderEntity>>

    @Query("SELECT * FROM tts_providers WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveTtsProvider(): TtsProviderEntity?

    @Query("SELECT * FROM tts_providers WHERE id = :id")
    suspend fun getTtsProviderById(id: Long): TtsProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTtsProvider(provider: TtsProviderEntity): Long

    @Update
    suspend fun updateTtsProvider(provider: TtsProviderEntity)

    @Delete
    suspend fun deleteTtsProvider(provider: TtsProviderEntity)
}