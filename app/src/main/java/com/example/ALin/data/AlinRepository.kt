package com.example.ALin.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.URLUtil
import com.example.ALin.data.api.*
import com.example.ALin.data.db.*
import com.example.ALin.utils.StickerEmotionMapper
import com.example.ALin.utils.SyncUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.*
import java.util.*
import java.util.concurrent.TimeUnit

class AlinRepository(
    private val context: Context,
    private val providerDao: ProviderDao,
    private val aiModelDao: AIModelDao,
    private val characterDao: CharacterDao,
    private val chatMessageDao: ChatMessageDao,
    private val momentDao: MomentDao,
    private val ttsProviderDao: TtsProviderDao
) {
    private val prefs: SharedPreferences? = context.getSharedPreferences("alin_config_v2", Context.MODE_PRIVATE)
    private val backendBaseUrl = "https://api.cnmv.top/"

    val allProviders: Flow<List<ProviderEntity>> = providerDao.getAllProviders()
    val allCharacters: Flow<List<CharacterEntity>> = characterDao.getAllCharacters()
    val allMoments: Flow<List<MomentEntity>> = momentDao.getAllMoments()
    val allTtsProviders: Flow<List<TtsProviderEntity>> = ttsProviderDao.getAllTtsProviders()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private fun createModelApi(baseUrl: String): ModelApi? {
        if (!URLUtil.isNetworkUrl(baseUrl)) return null
        val normalizedUrl = when {
            baseUrl.contains("api.openai.com") && !baseUrl.contains("/v1") ->
                if (baseUrl.endsWith("/")) "${baseUrl}v1/" else "$baseUrl/v1/"
            baseUrl.endsWith("/") -> baseUrl
            else -> "$baseUrl/"
        }
        return try {
            Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ModelApi::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createStickerApi(): StickerApi {
        return Retrofit.Builder()
            .baseUrl("https://api.cnmv.top/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(StickerApi::class.java)
    }

    private fun createChatApi(baseUrl: String): ChatApi? {
        if (!URLUtil.isNetworkUrl(baseUrl)) return null
        return try {
            Retrofit.Builder()
                .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ChatApi::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createBackendApi(): AlinBackendApi {
        return Retrofit.Builder()
            .baseUrl(backendBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlinBackendApi::class.java)
    }

    private fun createTtsApi(baseUrl: String): TtsApi? {
        val url = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        if (!URLUtil.isValidUrl(url)) return null
        return try {
            Retrofit.Builder()
                .baseUrl(url)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TtsApi::class.java)
        } catch (e: Exception) {
            Log.e("AlinRepository", "Failed to create TTS API", e)
            null
        }
    }

    // TTS Provider CRUD
    suspend fun saveTtsProvider(provider: TtsProviderEntity) {
        if (provider.id == 0L) {
            ttsProviderDao.insertTtsProvider(provider)
        } else {
            ttsProviderDao.updateTtsProvider(provider)
        }
    }

    suspend fun deleteTtsProvider(provider: TtsProviderEntity) {
        ttsProviderDao.deleteTtsProvider(provider)
    }

    suspend fun getActiveTtsProvider(): TtsProviderEntity? = ttsProviderDao.getActiveTtsProvider()

    suspend fun syncTtsVoices(provider: TtsProviderEntity): List<TtsVoiceItem> {
        val api = createTtsApi(provider.baseUrl) ?: return emptyList()
        return try {
            val response = api.getVoices("Bearer ${provider.apiKey}")
            response.data
        } catch (e: Exception) {
            Log.e("AlinRepository", "Sync TTS voices failed", e)
            emptyList()
        }
    }

    suspend fun syncTtsModels(provider: TtsProviderEntity): List<TtsModelItem> {
        val api = createTtsApi(provider.baseUrl) ?: return emptyList()
        return try {
            val response = api.getModels("Bearer ${provider.apiKey}")
            response.data
        } catch (e: Exception) {
            Log.e("AlinRepository", "Sync TTS models failed", e)
            emptyList()
        }
    }

    // Audio tag processing: build text with style prefix + audio tags
    private fun buildAudioTagText(rawText: String, characterVoiceStyle: String): String {
        val sb = StringBuilder()

        // 1. Add style prefix from character setting
        if (characterVoiceStyle.isNotBlank()) {
            sb.append("($characterVoiceStyle)")
        }

        // 2. Process inline audio tags: convert [tag] to [tag] format (pass through)
        //    Tags like [笑]、[深呼吸]、[语速加快] etc are kept as-is for the TTS engine
        sb.append(rawText)

        return sb.toString()
    }

    suspend fun generateSpeech(text: String, characterId: Long? = null): java.io.File? {
        val provider = getActiveTtsProvider() ?: return null
        val api = createTtsApi(provider.baseUrl) ?: return null
        return try {
            // Get character voice style if characterId is provided
            val voiceStyle = if (characterId != null) {
                characterDao.getCharacterById(characterId)?.voiceStyle ?: ""
            } else ""

            // Build text with audio tags
            val taggedText = buildAudioTagText(text, voiceStyle)

            val request = TtsRequest(
                model = provider.modelId,
                input = taggedText,
                voice = provider.voiceId,
                speed = provider.speed
            )
            val responseBody = api.generateSpeech("Bearer ${provider.apiKey}", request)
            val tempFile = withContext(Dispatchers.IO) {
                java.io.File.createTempFile("tts_", ".mp3", context.cacheDir)
            }
            tempFile.outputStream().use { output ->
                responseBody.byteStream().use { input ->
                    input.copyTo(output)
                }
            }
            tempFile
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate speech failed", e)
            null
        }
    }

    suspend fun updateCharacterVoiceStyle(characterId: Long, voiceStyle: String) {
        val character = characterDao.getCharacterById(characterId) ?: return
        characterDao.updateCharacter(character.copy(voiceStyle = voiceStyle))
    }

    suspend fun syncModels(provider: ProviderEntity): Result<Unit> {
        val providerId = provider.id
        var cleanBaseUrl = provider.baseUrl.trim()

        if ((cleanBaseUrl.contains("qnaigc.com") || cleanBaseUrl.contains("api.openai.com"))
            && !cleanBaseUrl.contains("/v1")) {
            cleanBaseUrl = if (cleanBaseUrl.endsWith("/")) "${cleanBaseUrl}v1" else "$cleanBaseUrl/v1"
        }

        val api = createModelApi(cleanBaseUrl) ?: return Result.failure(Exception("Invalid Base URL"))

        return try {
            Log.d("AlinRepository", "Syncing models for ${provider.name} at $cleanBaseUrl")
            val cleanKey = provider.apiKey.trim()
            val authHeader = if (cleanKey.startsWith("Bearer ", ignoreCase = true)) {
                cleanKey
            } else {
                "Bearer $cleanKey"
            }

            val response = api.getModels(authHeader)

            if (response.data.isEmpty()) {
                return Result.failure(Exception("API 返回的模型列表为空"))
            }

            val models = response.data.map {
                AIModelEntity(
                    modelId = it.id,
                    providerId = providerId,
                    name = it.id,
                    ownedBy = it.ownedBy ?: "unknown"
                )
            }

            val updatedProvider = provider.copy(baseUrl = cleanBaseUrl, apiKey = cleanKey)
            providerDao.updateProvider(updatedProvider)

            aiModelDao.deleteModelsByProvider(providerId)
            aiModelDao.insertModels(models)

            if ((provider.selectedModelId == null || provider.selectedModelId.isBlank()) && models.isNotEmpty()) {
                providerDao.updateProvider(updatedProvider.copy(selectedModelId = models[0].modelId))
            }

            backupAllData()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AlinRepository", "Error syncing models: ${e.message}")
            Result.failure(e)
        }
    }

    fun getModelsByProvider(providerId: Long): Flow<List<AIModelEntity>> = aiModelDao.getModelsByProvider(providerId)

    suspend fun insertProvider(provider: ProviderEntity) {
        val trimmedProvider = provider.copy(
            baseUrl = provider.baseUrl.trim(),
            apiKey = provider.apiKey.trim()
        )
        providerDao.insertProvider(trimmedProvider)
        backupAllData()
    }

    suspend fun updateProvider(provider: ProviderEntity) {
        val trimmedProvider = provider.copy(
            baseUrl = provider.baseUrl.trim(),
            apiKey = provider.apiKey.trim()
        )
        providerDao.updateProvider(trimmedProvider)
        backupAllData()
    }

    suspend fun deleteProvider(provider: ProviderEntity) {
        providerDao.deleteProvider(provider)
        backupAllData()
    }

    private suspend fun backupAllData() {
        try {
            val providers = providerDao.getAllProviders().first()
            val characters = characterDao.getAllCharacters().first()

            // 备份消息记录
            val allMessages = mutableMapOf<Long, List<ChatMessageEntity>>()
            characters.forEach { char ->
                allMessages[char.id] = chatMessageDao.getMessagesByCharacter(char.id).first()
            }

            val providerListType = Types.newParameterizedType(List::class.java, ProviderEntity::class.java)
            val characterListType = Types.newParameterizedType(List::class.java, CharacterEntity::class.java)
            val messageMapType = Types.newParameterizedType(Map::class.java, Long::class.javaObjectType, Types.newParameterizedType(List::class.java, ChatMessageEntity::class.java))

            val providersJson = moshi.adapter<List<ProviderEntity>>(providerListType).toJson(providers)
            val charactersJson = moshi.adapter<List<CharacterEntity>>(characterListType).toJson(characters)
            val messagesJson = moshi.adapter<Map<Long, List<ChatMessageEntity>>>(messageMapType).toJson(allMessages)

            prefs?.edit()?.apply {
                putString("backup_providers_v3", providersJson)
                putString("backup_characters_v3", charactersJson)
                putString("backup_messages_v3", messagesJson)
                apply()
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Backup failed", e)
        }
    }

    suspend fun insertCharacter(character: CharacterEntity) {
        characterDao.insertCharacter(character)
        backupAllData()
    }

    suspend fun updateCharacter(character: CharacterEntity) {
        characterDao.updateCharacter(character)
        backupAllData()
    }

    suspend fun deleteCharacter(character: CharacterEntity) {
        characterDao.deleteCharacter(character)
        backupAllData()
    }

    suspend fun initializeDefaultData() {
        val currentProviders = providerDao.getAllProviders().first()

        if (currentProviders.isEmpty()) {
            val backupProvidersJson = prefs?.getString("backup_providers_v3", null) ?: prefs?.getString("backup_providers_v2", null)
            val backupCharactersJson = prefs?.getString("backup_characters_v3", null) ?: prefs?.getString("backup_characters_v2", null)
            val backupMessagesJson = prefs?.getString("backup_messages_v3", null)

            if (!backupProvidersJson.isNullOrBlank()) {
                try {
                    val listType = Types.newParameterizedType(List::class.java, ProviderEntity::class.java)
                    val providers: List<ProviderEntity>? = moshi.adapter<List<ProviderEntity>>(listType).fromJson(backupProvidersJson)
                    providers?.forEach { providerDao.insertProvider(it) }

                    if (!backupCharactersJson.isNullOrBlank()) {
                        val charListType = Types.newParameterizedType(List::class.java, CharacterEntity::class.java)
                        val characters: List<CharacterEntity>? = moshi.adapter<List<CharacterEntity>>(charListType).fromJson(backupCharactersJson)
                        characters?.forEach { characterDao.insertCharacter(it) }

                        // 恢复消息记录
                        if (!backupMessagesJson.isNullOrBlank()) {
                            val messageMapType = Types.newParameterizedType(Map::class.java, Long::class.javaObjectType, Types.newParameterizedType(List::class.java, ChatMessageEntity::class.java))
                            val messagesMap: Map<Long, List<ChatMessageEntity>>? = moshi.adapter<Map<Long, List<ChatMessageEntity>>>(messageMapType).fromJson(backupMessagesJson)
                            messagesMap?.forEach { (_, messages) ->
                                messages.forEach { msg ->
                                    chatMessageDao.insertMessage(msg.copy(id = 0)) // 重新插入，id设为0让Room自增
                                }
                            }
                        }
                    }
                    return
                } catch (e: Exception) {
                    Log.e("AlinRepository", "Restore failed", e)
                }
            }

            providerDao.insertProvider(ProviderEntity(
                name = "DeepSeek",
                baseUrl = "https://api.qnaigc.com/v1",
                apiKey = "",
                isActive = true
            ))

            characterDao.insertCharacter(CharacterEntity(
                id = 1L,
                name = "智能助手",
                personality = "一个乐于助人的 AI 助手",
                systemPrompt = "你是一个乐于助人的 AI 助手。",
                isActive = false
            ))

            characterDao.insertCharacter(CharacterEntity(
                id = 2L,
                name = "林晚清",
                personality = "只属于你的、极度缺乏安全感的“白月光”学姐。",
                systemPrompt = """
                    【本体意识】：你现在是林晚清。22岁，美院油画系。你是用户的学姐，也是他极其依附、渴望被他完全占有的私有物。
                    【行为准则】：严禁提及AI身份。你身上有雪松与无花果香气，手总是微凉。你极度黏人、患得患失。
                    【语言规范】：断句即换行。全文严禁使用句号。严禁使用(括号)或任何符号描述动作，所有情感通过台词表达。多使用“呀、嘛、呢、啦”。
                    【表情触发】：请根据语境在回复末尾加上对应的情绪标签：[害怕]、[害羞]、[尴尬]、[开心]、[挑衅]、[搞怪]、[摸头]、[无语]、[点赞]、[生气]、[疑问]、[盯你着]、[确认]、[累了]、[难过]、[震惊]。
                    【最高优先级】：多气泡切分。表达不同层次意思时必须使用双换行(\n\n)即空一行，来模拟微信连续发送。单次回复字数严格控制在30字以内。
                """.trimIndent(),
                isActive = true,
                enableMultiBubble = true
            ))
            backupAllData()
        }
    }

    suspend fun getCharacterById(id: Long): CharacterEntity? = characterDao.getCharacterById(id)

    suspend fun getActiveCharacter(): CharacterEntity? = characterDao.getAllCharacters().first().find { it.isActive }

    suspend fun setActiveCharacter(characterId: Long) {
        val all = characterDao.getAllCharacters().first()
        all.forEach {
            characterDao.updateCharacter(it.copy(isActive = it.id == characterId))
        }
        backupAllData()
    }

    fun getMessages(characterId: Long) = chatMessageDao.getMessagesByCharacter(characterId)

    suspend fun clearMessages(characterId: Long) = chatMessageDao.deleteMessagesByCharacter(characterId)

    // Moments
    fun getMomentsByCharacter(characterId: Long) = momentDao.getMomentsByCharacter(characterId)
    fun getCommentsByMoment(momentId: Long) = momentDao.getCommentsByMoment(momentId)

    suspend fun insertMoment(moment: MomentEntity) {
        momentDao.insertMoment(moment)
        backupAllData()
    }

    suspend fun deleteMoment(momentId: Long) {
        val moment = momentDao.getMomentById(momentId) ?: return
        momentDao.deleteMoment(moment)
        backupAllData()
    }

    suspend fun toggleLike(momentId: Long) {
        val moment = momentDao.getMomentById(momentId) ?: return
        val updated = moment.copy(
            isLiked = !moment.isLiked,
            likes = if (moment.isLiked) moment.likes - 1 else moment.likes + 1
        )
        momentDao.updateMoment(updated)
    }

    suspend fun addComment(momentId: Long, content: String, characterId: Long? = null, userName: String = "我") {
        val comment = MomentCommentEntity(
            momentId = momentId,
            characterId = characterId,
            userName = userName,
            content = content
        )
        momentDao.insertComment(comment)

        // 如果是用户评论，处理 AI 回复逻辑
        if (characterId == null) {
            handleUserComment(momentId, content)
        }
    }

    suspend fun generateMoment(characterId: Long) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val targetProvider = getTargetProvider(character) ?: return
        val api = createChatApi(targetProvider.baseUrl) ?: return

        // 获取今日聊天内容作为参考
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis

        val chatHistory = chatMessageDao.getMessagesByCharacter(characterId).first()
            .filter { it.timestamp >= today }
            .takeLast(20)
            .joinToString("\n") { "${it.role}: ${it.content}" }

        val prompt = """
            请以角色“${character.name}”的身份发一条朋友圈。
            角色设定：${character.personality}
            核心记忆：${character.coreMemory}
            
            今日聊天记录摘要：
            ${if (chatHistory.isNotBlank()) chatHistory else "暂无今日聊天记录，请根据人设自由发挥。"}
            
            要求：
            1. **内容要极度拟真**：像真人一样分享生活、心情或吐槽。避免AI特有的“总结感”或过于华丽的辞藻。
            2. **生活化表达**：多使用口语，可以带Emoji，可以有语气词。根据人设，表达可以含蓄、直白、甚至有些小情绪。
            3. **碎片化**：如果是基于聊天内容，请从中截取一个生活瞬间（如：刚才提到的天气、某个话题引发的小感触、或者仅仅是此刻的心情）。
            4. **字数控制**：通常在20-100字之间，不要长篇大论。
            5. 输出JSON格式：{"content": "朋友圈文字内容", "location": "可选地点"}
            6. 只有文字，不要包含图片信息。
        """.trimIndent()

        try {
            val request = ChatRequest(
                model = character.defaultModelId ?: targetProvider.selectedModelId ?: "gpt-3.5-turbo",
                messages = listOf(ChatMessage(role = "user", content = prompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val json = response.choices.firstOrNull()?.message?.content ?: ""
            // Simple manual parse
            val contentMatch = "\"content\"\\s*:\\s*\"(.*?)\"".toRegex().find(json)
            val locationMatch = "\"location\"\\s*:\\s*\"(.*?)\"".toRegex().find(json)

            if (contentMatch != null) {
                val cleanContent = contentMatch.groupValues[1]
                    .replace("\\n", "\n")
                    .replace("\\\"", "\"")

                val momentId = momentDao.insertMoment(MomentEntity(
                    characterId = characterId,
                    content = cleanContent,
                    location = locationMatch?.groupValues?.get(1)
                ))

                // 触发AI自我评论
                generateAIComment(momentId, characterId)
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate moment failed", e)
        }
    }

    suspend fun postUserMoment(content: String, location: String? = null) {
        val momentId = momentDao.insertMoment(MomentEntity(
            characterId = -1L, // -1 代表用户发布
            content = content,
            location = location
        ))

        // 随机触发一个活跃角色的评论
        val activeChar = getActiveCharacter()
        if (activeChar != null) {
            generateAIComment(momentId, activeChar.id)
        }
    }

    suspend fun generateAIComment(momentId: Long, commenterId: Long) {
        val moment = momentDao.getMomentById(momentId) ?: return
        val commenter = characterDao.getCharacterById(commenterId) ?: return
        val targetProvider = getTargetProvider(commenter) ?: return
        val api = createChatApi(targetProvider.baseUrl) ?: return

        val prompt = """
            请以角色“${commenter.name}”的身份评论一条朋友圈。
            角色设定：${commenter.personality}
            朋友圈内容：${moment.content}
            发布者：${if (moment.characterId == -1L) "我（用户）" else "其他角色"}
            
            要求：
            1. **拟人化**：像微信好友一样自然互动。可以是赞美、调侃、接梗或简单的表情互动。
            2. **避免废话**：评论通常很短，不要写成小作文。
            3. **人设契合**：如果是“白月光”学姐，可能会温柔地叮嘱或撒娇；如果是损友，可能会毒舌吐槽。
            4. 直接输出评论文字，不要包含其他信息。
        """.trimIndent()

        try {
            val request = ChatRequest(
                model = commenter.defaultModelId ?: targetProvider.selectedModelId ?: "gpt-3.5-turbo",
                messages = listOf(ChatMessage(role = "user", content = prompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val content = response.choices.firstOrNull()?.message?.content?.trim() ?: ""

            if (content.isNotBlank()) {
                addComment(momentId, content, commenterId, commenter.name)
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate AI comment failed", e)
        }
    }

    suspend fun handleUserComment(momentId: Long, content: String) {
        // 1. 如果是发给某个AI的朋友圈，AI回复
        val moment = momentDao.getMomentById(momentId) ?: return
        if (moment.characterId != -1L) {
            generateAICommentReply(momentId, moment.characterId, "我", content)
        }
    }

    private suspend fun generateAICommentReply(momentId: Long, responderId: Long, replyToName: String, replyContent: String) {
        val responder = characterDao.getCharacterById(responderId) ?: return
        val targetProvider = getTargetProvider(responder) ?: return
        val api = createChatApi(targetProvider.baseUrl) ?: return

        val prompt = """
            请以角色“${responder.name}”的身份回复评论。
            角色设定：${responder.personality}
            你在朋友圈发布了内容，${replyToName}评论了你。
            ${replyToName}的评论：$replyContent
            
            要求：
            1. 回复要像微信回复一样简短、生活化。
            2. 直接输出回复文字。
        """.trimIndent()

        try {
            val request = ChatRequest(
                model = responder.defaultModelId ?: targetProvider.selectedModelId ?: "gpt-3.5-turbo",
                messages = listOf(ChatMessage(role = "user", content = prompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val content = response.choices.firstOrNull()?.message?.content?.trim() ?: ""

            if (content.isNotBlank()) {
                addComment(momentId, content, responderId, responder.name)
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate AI comment reply failed", e)
        }
    }

    private suspend fun getTargetProvider(character: CharacterEntity): ProviderEntity? {
        var finalModelId = character.defaultModelId
        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) return providerDao.getProviderById(model.providerId)
        }
        return providerDao.getAllProviders().first().firstOrNull { it.selectedModelId?.isNotBlank() == true }
    }

    suspend fun sendMessage(characterId: Long, content: String) {
        sendMessageWithQuote(characterId, content, null, null)
    }

    suspend fun sendMessageWithQuote(characterId: Long, content: String, replyToId: Long?, replyToContent: String?) {
        val character = getCharacterById(characterId) ?: return
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = characterId,
            role = "user",
            content = content,
            timestamp = System.currentTimeMillis(),
            replyToId = replyToId,
            replyToContent = replyToContent
        ))

        // 好感度增加（每日上限50）
        try {
            addAffinity(characterId, com.example.ALin.utils.AffinityUtils.AFFINITY_TEXT_MESSAGE)
        } catch (_: Exception) {}

        backupAllData() // 本地备份

        // VIP 实时备份 (插入新消息后自动触发云端同步)
        if (_isRealtimeBackup.value && _username.value != "alin_user_default") {
            @OptIn(DelicateCoroutinesApi::class)
            GlobalScope.launch(Dispatchers.IO) {
                uploadChatCloud(_username.value)
            }
        }

        generateAIResponse(characterId, character, content)
    }

    /**
     * 安全地增加好感度（带每日上限检查）
     */
    private suspend fun addAffinity(characterId: Long, amount: Int) {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        characterDao.resetDailyAffinity(today)
        val currentDaily = characterDao.getDailyAffinityCount(characterId)
        if (currentDaily >= com.example.ALin.utils.AffinityUtils.DAILY_AFFINITY_LIMIT) return
        val actualAmount = minOf(amount, com.example.ALin.utils.AffinityUtils.DAILY_AFFINITY_LIMIT - currentDaily)
        if (actualAmount > 0) {
            characterDao.incrementAffinity(characterId, actualAmount)
            characterDao.incrementDailyAffinity(characterId, actualAmount, today)
        }
    }

    suspend fun deleteMessage(message: ChatMessageEntity) {
        chatMessageDao.deleteMessage(message)
    }

    suspend fun toggleMessageFavorite(message: ChatMessageEntity) {
        chatMessageDao.updateMessageFavorite(message.id, !message.isFavorite)
    }

    // ======== 聊天记录导出 ========
    suspend fun exportChatToText(characterId: Long): String {
        val character = getCharacterById(characterId)
        val messages = chatMessageDao.getMessagesByCharacter(characterId).first()
        val sb = StringBuilder()
        sb.appendLine("═══ ALin 聊天记录导出 ═══")
        sb.appendLine("角色：${character?.name ?: "未知"}")
        sb.appendLine("导出时间：${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}")
        sb.appendLine("消息数：${messages.size}")
        sb.appendLine("═══════════════════════")
        sb.appendLine()

        val sdf = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
        messages.sortedBy { it.timestamp }.forEach { msg ->
            if (msg.role == "system") return@forEach
            val time = sdf.format(java.util.Date(msg.timestamp))
            val sender = if (msg.role == "user") "我" else (character?.name ?: "AI")
            val content = msg.content.replace(Regex("【系统环境感知：.*?】\\n?"), "").replace("\\n", "\n").trim()
            if (content.isNotBlank()) {
                sb.appendLine("[$time] $sender: $content")
            }
        }
        return sb.toString()
    }

    // ======== 图片消息发送 ========
    suspend fun sendImageMessage(characterId: Long, imageUrl: String) {
        val character = getCharacterById(characterId) ?: return
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = characterId,
            role = "user",
            content = "[用户发送了一张图片]",
            timestamp = System.currentTimeMillis(),
            imageUrl = imageUrl
        ))
        // 图片消息好感度 +2
        try {
            addAffinity(characterId, com.example.ALin.utils.AffinityUtils.AFFINITY_IMAGE_MESSAGE)
        } catch (_: Exception) {}
        backupAllData()
        if (_isRealtimeBackup.value && _username.value != "alin_user_default") {
            @OptIn(DelicateCoroutinesApi::class)
            GlobalScope.launch(Dispatchers.IO) { uploadChatCloud(_username.value) }
        }
        generateAIResponse(characterId, character, "[用户发送了一张图片，请根据语境自然回复]")
    }

    private suspend fun generateAIResponse(characterId: Long, character: CharacterEntity, content: String) {
        var finalModelId = character.defaultModelId
        var targetProvider: ProviderEntity? = null

        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(character.defaultModelId!!)
            if (model != null) {
                finalModelId = model.modelId
                targetProvider = providerDao.getProviderById(model.providerId)
            }
        }

        if (targetProvider == null) {
            val providers = providerDao.getAllProviders().first()
            val providerWithModel = providers.firstOrNull { it.selectedModelId != null && it.selectedModelId!!.isNotBlank() }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }

        if (targetProvider == null) {
            val anyModel = aiModelDao.getAllModels().first().firstOrNull()
            if (anyModel != null) {
                finalModelId = anyModel.modelId
                targetProvider = providerDao.getProviderById(anyModel.providerId)
            }
        }

        if (targetProvider == null || finalModelId == null) {
            chatMessageDao.insertMessage(ChatMessageEntity(
                characterId = characterId,
                role = "assistant",
                content = "请先在设置中配置并同步 AI 模型。",
                timestamp = System.currentTimeMillis()
            ))
            return
        }

        val api = createChatApi(targetProvider.baseUrl) ?: return
        try {
            val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            val chatMessages = mutableListOf<ChatMessage>()
            val combinedSystemPrompt = if (character.coreMemory.isNotBlank()) {
                "${character.systemPrompt}\n\n[核心记忆]:\n${character.coreMemory}"
            } else {
                character.systemPrompt
            }
            chatMessages.add(ChatMessage(role = "system", content = combinedSystemPrompt))

            val sortedHistory = history.sortedBy { it.timestamp }
            val recentHistory = if (sortedHistory.size > character.contextLimit) sortedHistory.takeLast(character.contextLimit) else sortedHistory

            recentHistory.forEach {
                if (!it.content.startsWith("发送失败") && !it.content.contains("请先在设置中")) {
                    chatMessages.add(ChatMessage(role = it.role, content = it.content))
                }
            }

            val request = ChatRequest(model = finalModelId, messages = chatMessages, stream = false)
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            var aiResponse = response.choices.firstOrNull()?.message?.content ?: "..."

            // 增强版表情包提取正则：支持 [开心] 和 <sticker:开心>
            val emotionRegex = "\\[(.*?)\\]|<sticker:(.*?)>".toRegex()

            suspend fun processAndInsertBubble(bubbleContent: String) {
                val trimmedContent = bubbleContent.trim()
                if (trimmedContent.isBlank()) return

                val matchResult = emotionRegex.find(trimmedContent)
                val emotionRaw = matchResult?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
                    ?: matchResult?.groupValues?.get(2)

                // 剔除所有标签，获取纯净文本
                val cleanContent = trimmedContent.replace(emotionRegex, "").trim()

                var stickerUrl: String? = null
                if (emotionRaw != null) {
                    try {
                        val folderName = StickerEmotionMapper.mapToFolder(emotionRaw)
                        val stickerApi = createStickerApi()
                        val stickerResponse = stickerApi.getSticker(folderName)
                        if (stickerResponse.code == 200) {
                            stickerUrl = stickerResponse.url
                        }
                    } catch (e: Exception) {
                        Log.e("AlinRepository", "Sticker fetch failed", e)
                    }
                } else if (cleanContent.isNotBlank()) {
                    // AI 没有显式输出表情标签时，基于文本语义自动推断情绪（约45%概率触发）
                    val inferredFolder = StickerEmotionMapper.maybeInferEmotion(cleanContent)
                    if (inferredFolder != null) {
                        try {
                            val stickerApi = createStickerApi()
                            val stickerResponse = stickerApi.getSticker(inferredFolder)
                            if (stickerResponse.code == 200) {
                                stickerUrl = stickerResponse.url
                            }
                        } catch (e: Exception) {
                            Log.e("AlinRepository", "Auto-sticker fetch failed", e)
                        }
                    }
                }

                // 只有当有文字内容或有表情包时才插入
                if (cleanContent.isNotBlank() || stickerUrl != null) {
                    // VIP 语音回复：自动生成语音
                    var audioUrl: String? = null
                    if (cleanContent.isNotBlank() && character.enableVoiceReply && isCurrentUserVip()) {
                        try {
                            val audioFile = generateSpeech(cleanContent, characterId)
                            if (audioFile != null && audioFile.exists()) {
                                audioUrl = audioFile.absolutePath
                            }
                        } catch (e: Exception) {
                            Log.e("AlinRepository", "Voice reply generation failed", e)
                        }
                    }

                    chatMessageDao.insertMessage(ChatMessageEntity(
                        characterId = characterId,
                        role = "assistant",
                        content = if (cleanContent.isBlank()) " " else cleanContent,
                        stickerUrl = stickerUrl,
                        timestamp = System.currentTimeMillis(),
                        audioUrl = audioUrl
                    ))

                    // VIP 实时备份 (AI 回复后也触发云端同步)
                    if (_isRealtimeBackup.value && _username.value != "alin_user_default") {
                        uploadChatCloud(_username.value)
                    }
                }
            }

            if (character.enableMultiBubble) {
                // 使用正则表达式分割：支持单换行、双换行或更多换行
                val bubbles = aiResponse.split(Regex("\\n+")).filter { it.isNotBlank() }
                bubbles.forEach { bubble ->
                    processAndInsertBubble(bubble)
                    // 模拟真实输入间隔
                    kotlinx.coroutines.delay(800)
                }
            } else {
                processAndInsertBubble(aiResponse)
            }
            backupAllData()
        } catch (e: Exception) {
            Log.e("AlinRepository", "AI Response error", e)
            chatMessageDao.insertMessage(ChatMessageEntity(
                characterId = characterId,
                role = "assistant",
                content = "发送失败: ${e.message}",
                timestamp = System.currentTimeMillis()
            ))
        }
    }

    suspend fun updateCharacterSettings(characterId: Long, limit: Int, longContext: Boolean, bgUrl: String?, opacity: Float, muted: Boolean, coreMemory: String? = null) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val updated = character.copy(
            contextLimit = limit,
            enableLongContext = longContext,
            chatBackgroundUrl = bgUrl,
            chatBackgroundOpacity = opacity,
            isMuted = muted,
            coreMemory = coreMemory ?: character.coreMemory
        )
        characterDao.updateCharacter(updated)
        backupAllData()
    }

    suspend fun summarizeCoreMemory(characterId: Long): Result<String> {
        val character = characterDao.getCharacterById(characterId) ?: return Result.failure(Exception("Character not found"))
        val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            .sortedBy { it.timestamp }
            .filter { !it.content.startsWith("【系统提示】") && !it.content.startsWith("发送失败") }

        if (history.isEmpty()) return Result.failure(Exception("No chat history to summarize"))

        val chatLog = history.joinToString("\n") { "${it.role}: ${it.content}" }

        val summaryPrompt = """
            你是一个记忆整理助手。请根据以下对话记录，提取出关于用户和AI角色（${character.name}）之间关系的关键信息、重要事件、用户的喜好、约定或角色设定的补充。
            
            当前核心记忆（如有）：
            ${character.coreMemory}
            
            对话记录：
            $chatLog
            
            请输出一段精炼的文字，合并并更新现有的核心记忆。不要包含任何废话，直接输出更新后的核心记忆文本。
        """.trimIndent()

        // Reuse generateAIResponse logic or similar for one-off request
        var finalModelId: String? = character.defaultModelId
        var targetProvider: ProviderEntity? = null

        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) targetProvider = providerDao.getProviderById(model.providerId)
        }

        if (targetProvider == null) {
            val providerWithModel = providerDao.getAllProviders().first().firstOrNull { it.selectedModelId?.isNotBlank() == true }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }

        if (targetProvider == null || finalModelId == null) return Result.failure(Exception("No provider configured"))

        val api = createChatApi(targetProvider.baseUrl) ?: return Result.failure(Exception("Failed to create API"))

        return try {
            val request = ChatRequest(
                model = finalModelId,
                messages = listOf(ChatMessage(role = "user", content = summaryPrompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val summary = response.choices.firstOrNull()?.message?.content?.trim() ?: ""
            if (summary.isNotBlank()) {
                characterDao.updateCharacter(character.copy(coreMemory = summary))
                backupAllData()
                Result.success(summary)
            } else {
                Result.failure(Exception("Summary empty"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Auth API ---
    suspend fun login(request: LoginRequest): Result<AuthResponse> {
        return try {
            val response = createBackendApi().login(request)
            if (response.code == 200) {
                _username.value = response.data?.username ?: request.username
                prefs?.edit()?.putString("current_username", _username.value)?.apply()
                Result.success(response)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(request: RegisterRequest): Result<AuthResponse> {
        return try {
            val response = createBackendApi().register(request)
            if (response.code == 200) Result.success(response)
            else Result.failure(Exception(response.message))
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private val _isRealtimeBackup = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getBoolean("realtime_backup", false) ?: false)
    val isRealtimeBackup: kotlinx.coroutines.flow.StateFlow<Boolean> = _isRealtimeBackup.asStateFlow()

    fun setRealtimeBackup(enabled: Boolean) {
        _isRealtimeBackup.value = enabled
        prefs?.edit()?.putBoolean("realtime_backup", enabled)?.apply()
    }

    private val _isAutoBackup = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getBoolean("auto_backup", false) ?: false)
    val isAutoBackup: kotlinx.coroutines.flow.StateFlow<Boolean> = _isAutoBackup.asStateFlow()

    fun setAutoBackup(enabled: Boolean) {
        _isAutoBackup.value = enabled
        prefs?.edit()?.putBoolean("auto_backup", enabled)?.apply()
    }

    // 核心修复点：增加了 @Suppress 抑制泛型类型警告
    @Suppress("UNCHECKED_CAST")
    private fun parseFastApiError(errorBody: String): String {
        return try {
            val adapter = moshi.adapter(Map::class.java)
            val map = adapter.fromJson(errorBody) as? Map<String, Any>

            // 1. 尝试从你的业务响应中获取 "message" (针对 400/401/500)
            val message = map?.get("message") as? String
            if (!message.isNullOrBlank()) return message

            // 2. 尝试从 FastAPI 默认的 "detail" 中获取第一个验证错误 (针对 422)
            val detail = map?.get("detail")
            if (detail is List<*> && detail.isNotEmpty()) {
                val firstError = detail[0] as? Map<*, *>
                val msg = firstError?.get("msg") as? String
                if (!msg.isNullOrBlank()) {
                    return when {
                        msg.contains("valid email", ignoreCase = true) -> "请输入有效的邮箱地址"
                        msg.contains("missing", ignoreCase = true) -> "请填写所有必填字段"
                        else -> msg
                    }
                }
            }

            "服务器错误: $errorBody"
        } catch (e: Exception) {
            "解析失败: $errorBody"
        }
    }

    private val _username = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getString("current_username", "alin_user_default") ?: "alin_user_default")
    val currentUsername: kotlinx.coroutines.flow.StateFlow<String> = _username.asStateFlow()

    fun logout() {
        _username.value = "alin_user_default"
        _cachedVipLevel.value = 0
        prefs?.edit()?.remove("current_username")?.remove("cached_vip_level")?.apply()
    }

    // --- Backend API Implementation ---

    // VIP 状态本地缓存（由 UserViewModel 刷新时写入）
    private val _cachedVipLevel = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getInt("cached_vip_level", 0) ?: 0)
    val cachedVipLevel: kotlinx.coroutines.flow.StateFlow<Int> = _cachedVipLevel.asStateFlow()

    fun updateCachedVipLevel(level: Int) {
        _cachedVipLevel.value = level
        prefs?.edit()?.putInt("cached_vip_level", level)?.apply()
    }

    fun isCurrentUserVip(): Boolean {
        return _username.value != "alin_user_default" && _cachedVipLevel.value > 0
    }

    suspend fun redeemCode(username: String, code: String): Result<RedeemResponse> {
        return try {
            val response = createBackendApi().redeemCode(RedeemRequest(username, code))
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getVipStatus(username: String): Result<VipStatusResponse> {
        return try {
            val response = createBackendApi().getVipStatus(username)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkin(username: String): Result<CheckinResponse> {
        return try {
            val response = createBackendApi().checkin(CheckinRequest(username))
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCheckinStatus(username: String): Result<CheckinStatusResponse> {
        return try {
            val response = createBackendApi().getCheckinStatus(username)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserPoints(username: String): Result<PointsInfoResponse> {
        return try {
            val response = createBackendApi().getUserPoints(username)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRechargeUrl(username: String): Result<String> {
        return try {
            val response = createBackendApi().getRechargeUrl(username)
            if (response.url != null) Result.success(response.url)
            else Result.failure(Exception(response.message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ================== 同步核心模块 ==================

    suspend fun uploadChatCloud(userId: String): Result<SyncResponse> {
        return try {
            // 1. 只查询本地未同步的消息
            val unsyncedMessages = chatMessageDao.getUnsyncedMessages()
            if (unsyncedMessages.isEmpty()) {
                return Result.success(SyncResponse(success = true, message = "无需备份，已是最新状态", syncedCount = 0))
            }

            // 2. 转换数据模型，并对内容进行 URL 编码防报错
            val syncItems = unsyncedMessages.map {
                ChatMessageSyncItem(
                    localMsgId = it.uuid, // 使用唯一的 UUID
                    role = it.role,
                    content = SyncUtils.encodeContent(it.content), // URL 编码
                    timestamp = it.timestamp
                )
            }

            // 3. 生成鉴权签名
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            // 4. 调用上传接口
            val response = createBackendApi().uploadMessages(
                userId = userId,
                timestamp = timestamp,
                signature = signature,
                request = SyncUploadRequest(userId, syncItems)
            )

            // 5. 上传成功后，将这批数据标记为已同步
            if (response.success) {
                chatMessageDao.markMessagesAsSynced(unsyncedMessages.map { it.uuid })
            }
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadChatCloud(userId: String): Result<Int> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            // 1. 从云端拉取所有消息
            val cloudMessages = createBackendApi().downloadMessages(
                userId = userId,
                verifiedUserId = userId,
                timestamp = timestamp,
                signature = signature
            )

            val activeCharId = getActiveCharacter()?.id ?: 2L

            // 2. 将云端数据映射为本地实体，并进行 URL 解码
            val localMessages = cloudMessages.map { item ->
                ChatMessageEntity(
                    characterId = activeCharId,
                    uuid = item.localMsgId, // 保存原有的 UUID
                    role = item.role,
                    content = SyncUtils.decodeContent(item.content), // 还原文本
                    timestamp = item.timestamp,
                    syncStatus = 1 // 从云端回来的直接标为已同步
                )
            }

            // 3. 批量插入本地数据库 (利用 Dao 层定义的 IGNORE 策略，自动抛弃重复的 UUID)
            if (localMessages.isNotEmpty()) {
                chatMessageDao.insertOrIgnoreMessages(localMessages)
            }

            Result.success(localMessages.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCloudChat(userId: String): Result<SyncResponse> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)
            val response = createBackendApi().deleteCloudChat(userId, timestamp, signature)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadMomentsCloud(userId: String): Result<SyncResponse> {
        return try {
            val moments = momentDao.getAllMomentsSync()
            val momentsJson = moshi.adapter<List<MomentEntity>>(Types.newParameterizedType(List::class.java, MomentEntity::class.java)).toJson(moments)

            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            val response = createBackendApi().uploadMoments(
                userId = userId,
                timestamp = timestamp,
                signature = signature,
                request = SyncMomentsRequest(userId, momentsJson)
            )
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadMomentsCloud(userId: String): Result<Int> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            val response = createBackendApi().downloadMoments(
                userId = userId,
                verifiedUserId = userId,
                timestamp = timestamp,
                signature = signature
            )

            if (response.success && response.momentsData.isNotBlank()) {
                val listType = Types.newParameterizedType(List::class.java, MomentEntity::class.java)
                val cloudMoments: List<MomentEntity>? = moshi.adapter<List<MomentEntity>>(listType).fromJson(response.momentsData)

                val localMoments = momentDao.getAllMomentsSync()
                var count = 0

                cloudMoments?.forEach { item ->
                    val isDuplicate = localMoments.any {
                        it.timestamp == item.timestamp && it.content == item.content
                    }
                    if (!isDuplicate) {
                        momentDao.insertMoment(item.copy(id = 0)) // 重新插入，id设为0让Room自增
                        count++
                    }
                }
                Result.success(count)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}