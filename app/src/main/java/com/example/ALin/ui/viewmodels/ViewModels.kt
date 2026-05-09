package com.example.ALin.ui.viewmodels

import android.app.Application
import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.R
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.AIModelEntity
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.MomentEntity
import com.example.ALin.data.db.ProviderEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ProviderViewModel(application: Application, private val repository: AlinRepository) : AndroidViewModel(application) {

    val allProviders: StateFlow<List<ProviderEntity>> = repository.allProviders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getModelsByProvider(providerId: Long) = repository.getModelsByProvider(providerId)

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    fun saveProvider(provider: ProviderEntity) {
        viewModelScope.launch {
            try {
                if (provider.id == 0L) {
                    repository.insertProvider(provider)
                } else {
                    repository.updateProvider(provider)
                }
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_provider_saved)))

                val updatedProviders = repository.allProviders.first()
                val savedProvider = updatedProviders.find { it.name == provider.name && it.baseUrl == provider.baseUrl }

                savedProvider?.let {
                    val result = repository.syncModels(it)
                    if (result.isSuccess) {
                        _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_models_synced)))
                    } else {
                        _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_sync_failed, result.exceptionOrNull()?.message ?: "")))
                    }
                }
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_save_error, e.message ?: "")))
            }
        }
    }

    fun testProvider(providerId: Long) {
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowSnackbar("正在连接并发送测试消息..."))
            try {
                repository.sendMessage(1L, "Connection Test: Hello!")
                _uiEvent.emit(UiEvent.ShowSnackbar("测试成功：消息已成功送达模型"))
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowSnackbar("测试失败: ${e.message}"))
            }
        }
    }

    fun syncModels(provider: ProviderEntity) {
        viewModelScope.launch {
            val result = repository.syncModels(provider)
            if (result.isSuccess) {
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_models_synced)))
            } else {
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_sync_failed, result.exceptionOrNull()?.message ?: "")))
            }
        }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
    }

    class Factory(private val application: Application, private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProviderViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ProviderViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class CharacterViewModel(private val repository: AlinRepository) : ViewModel() {

    val allCharacters: StateFlow<List<CharacterEntity>> = repository.allCharacters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProviders = repository.allProviders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getModelsByProvider(providerId: Long): Flow<List<AIModelEntity>> {
        return repository.getModelsByProvider(providerId)
    }

    fun saveCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            if (character.id == 0L) {
                repository.insertCharacter(character)
            } else {
                repository.updateCharacter(character)
            }
        }
    }

    fun selectCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repository.setActiveCharacter(character.id)
        }
    }

    fun deleteCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repository.deleteCharacter(character)
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CharacterViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CharacterViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// 【注意】：ChatViewModel 已经被移除了，因为它现在独立存在于 ChatViewModel.kt 文件中

class MomentViewModel(private val repository: AlinRepository) : ViewModel() {
    val allMoments: StateFlow<List<MomentEntity>> = repository.allMoments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCharacters = repository.allCharacters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getComments(momentId: Long) = repository.getCommentsByMoment(momentId)

    fun toggleLike(momentId: Long) {
        viewModelScope.launch { repository.toggleLike(momentId) }
    }

    fun addComment(momentId: Long, content: String) {
        viewModelScope.launch { repository.addComment(momentId, content) }
    }

    fun deleteMoment(momentId: Long) {
        viewModelScope.launch { repository.deleteMoment(momentId) }
    }

    fun postUserMoment(content: String) {
        viewModelScope.launch { repository.postUserMoment(content) }
    }

    fun generateMoment(characterId: Long) {
        viewModelScope.launch { repository.generateMoment(characterId) }
    }

    fun updateMomentBackground(characterId: Long, url: String) {
        viewModelScope.launch {
            val character = repository.getCharacterById(characterId) ?: return@launch
            repository.updateCharacter(character.copy(momentBackgroundUrl = url))
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MomentViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MomentViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class UserViewModel(private val repository: AlinRepository) : ViewModel() {
    val username: StateFlow<String> = repository.currentUsername

    private val _vipStatus = MutableStateFlow<com.example.ALin.data.api.VipStatusResponse?>(null)
    val vipStatus: StateFlow<com.example.ALin.data.api.VipStatusResponse?> = _vipStatus.asStateFlow()

    private val _pointsInfo = MutableStateFlow<com.example.ALin.data.api.PointsInfoResponse?>(null)
    val pointsInfo: StateFlow<com.example.ALin.data.api.PointsInfoResponse?> = _pointsInfo.asStateFlow()

    private val _checkinStatus = MutableStateFlow<com.example.ALin.data.api.CheckinStatusResponse?>(null)
    val checkinStatus: StateFlow<com.example.ALin.data.api.CheckinStatusResponse?> = _checkinStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message = _message.asSharedFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    val isRealtimeBackup = repository.isRealtimeBackup
    val isAutoBackup = repository.isAutoBackup

    fun setRealtimeBackup(enabled: Boolean) {
        repository.setRealtimeBackup(enabled)
    }

    fun setAutoBackup(enabled: Boolean) {
        repository.setAutoBackup(enabled)
    }

    init {
        viewModelScope.launch {
            username.collect { name ->
                _isLoggedIn.value = name != "alin_user_default"
                if (_isLoggedIn.value) {
                    refreshUserInfo()
                }
            }
        }
    }

    fun login(user: String, pass: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.login(com.example.ALin.data.api.LoginRequest(user, pass))
            if (result.isSuccess) {
                _message.emit("登录成功")
            } else {
                _message.emit("登录失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun register(user: String, pass: String, email: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.register(com.example.ALin.data.api.RegisterRequest(user, pass, email))
            if (result.isSuccess) {
                _message.emit("注册成功，请登录")
            } else {
                _message.emit("注册失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun logout() {
        repository.logout()
    }

    fun refreshUserInfo() {
        viewModelScope.launch {
            _isLoading.value = true
            val user = username.value

            val vipResult = repository.getVipStatus(user)
            if (vipResult.isSuccess) {
                _vipStatus.value = vipResult.getOrNull()
                vipResult.getOrNull()?.let { repository.updateCachedVipLevel(it.vipLevel) }
            }

            val pointsResult = repository.getUserPoints(user)
            if (pointsResult.isSuccess) _pointsInfo.value = pointsResult.getOrNull()

            val checkinResult = repository.getCheckinStatus(user)
            if (checkinResult.isSuccess) _checkinStatus.value = checkinResult.getOrNull()

            _isLoading.value = false
        }
    }

    fun checkin() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.checkin(username.value)
            if (result.isSuccess) {
                val response = result.getOrThrow()
                _message.emit(response.message)
                refreshUserInfo()
            } else {
                _message.emit("签到失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun redeemCode(code: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.redeemCode(username.value, code)
            if (result.isSuccess) {
                val response = result.getOrThrow()
                _message.emit(response.message)
                if (response.success) refreshUserInfo()
            } else {
                _message.emit("兑换失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun getRechargeUrl(onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.getRechargeUrl(username.value)
            if (result.isSuccess) {
                onSuccess(result.getOrThrow())
            } else {
                _message.emit("获取充值链接失败: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun uploadChat() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.uploadChatCloud(username.value)
            if (result.isSuccess) {
                _message.emit("聊天记录上传成功: ${result.getOrThrow().message}")
            } else {
                _message.emit("上传失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun downloadChat() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.downloadChatCloud(username.value)
            if (result.isSuccess) {
                _message.emit("聊天记录下载成功，同步了 ${result.getOrThrow()} 条消息")
            } else {
                _message.emit("下载失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun deleteCloudChat() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.deleteCloudChat(username.value)
            if (result.isSuccess) {
                _message.emit("云端聊天记录已清空")
            } else {
                _message.emit("清空失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun uploadMoments() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.uploadMomentsCloud(username.value)
            if (result.isSuccess) {
                _message.emit("朋友圈上传成功: ${result.getOrThrow().message}")
            } else {
                _message.emit("上传失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun downloadMoments() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.downloadMomentsCloud(username.value)
            if (result.isSuccess) {
                _message.emit("朋友圈同步成功")
            } else {
                _message.emit("同步失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(UserViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return UserViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// ================= 全局个性化 MainViewModel =================
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("alin_main_prefs", Context.MODE_PRIVATE)

    private val _userAvatarPath = mutableStateOf<String?>(prefs.getString("userAvatar", null))
    val userAvatarPath: State<String?> = _userAvatarPath
    fun setUserAvatar(path: String?) {
        _userAvatarPath.value = path
        prefs.edit().putString("userAvatar", path).apply()
    }

    private val _chatBackgroundPath = mutableStateOf<String?>(prefs.getString("chatBg", null))
    val chatBackgroundPath: State<String?> = _chatBackgroundPath
    fun setChatBackground(path: String?) {
        _chatBackgroundPath.value = path
        prefs.edit().putString("chatBg", path).apply()
    }

    private val _momentsBackgroundPath = mutableStateOf<String?>(prefs.getString("momentsBg", null))
    val momentsBackgroundPath: State<String?> = _momentsBackgroundPath
    fun setMomentsBackground(path: String?) {
        _momentsBackgroundPath.value = path
        prefs.edit().putString("momentsBg", path).apply()
    }

    private val _splashBackgroundPath = mutableStateOf<String?>(prefs.getString("splashBg", null))
    val splashBackgroundPath: State<String?> = _splashBackgroundPath
    fun setSplashBackground(path: String?) {
        _splashBackgroundPath.value = path
        prefs.edit().putString("splashBg", path).apply()
    }

    private val _chatBackgroundOpacity = mutableFloatStateOf(prefs.getFloat("chatOpacity", 0.7f))
    val chatBackgroundOpacity: State<Float> = _chatBackgroundOpacity
    fun setChatBackgroundOpacity(opacity: Float) {
        _chatBackgroundOpacity.floatValue = opacity
        prefs.edit().putFloat("chatOpacity", opacity).apply()
    }

    private val _bubbleStyle = mutableIntStateOf(prefs.getInt("bubbleStyle", if (prefs.getBoolean("streamer", true)) 1 else 0))
    val bubbleStyle: State<Int> = _bubbleStyle

    val enableStreamerBubble = derivedStateOf { _bubbleStyle.intValue > 0 }

    fun setBubbleStyle(style: Int) {
        _bubbleStyle.intValue = style
        prefs.edit().putInt("bubbleStyle", style).apply()
        prefs.edit().putBoolean("streamer", style > 0).apply()
    }

    private val _enableParticles = mutableStateOf(prefs.getBoolean("particles", true))
    val enableParticles: State<Boolean> = _enableParticles
    fun setParticles(enable: Boolean) {
        _enableParticles.value = enable
        prefs.edit().putBoolean("particles", enable).apply()
    }

    // Particle effect type: 0=classic, 1=stardust, 2=sakura, 3=hearts, 4=bubbles
    private val _particleEffectType = mutableIntStateOf(prefs.getInt("particleEffectType", 0))
    val particleEffectType: State<Int> = _particleEffectType
    fun setParticleEffectType(type: Int) {
        _particleEffectType.intValue = type
        prefs.edit().putInt("particleEffectType", type).apply()
    }

    // Theme selection (VIP exclusive themes)
    private val _themeId = mutableIntStateOf(prefs.getInt("themeId", 0))
    val themeId: State<Int> = _themeId
    fun setThemeId(id: Int) {
        _themeId.intValue = id
        prefs.edit().putInt("themeId", id).apply()
    }

    // Dark mode: 0=跟随系统, 1=浅色, 2=深色
    private val _darkMode = mutableIntStateOf(prefs.getInt("darkMode", 0))
    val darkMode: State<Int> = _darkMode
    fun setDarkMode(mode: Int) {
        _darkMode.intValue = mode
        prefs.edit().putInt("darkMode", mode).apply()
    }

    // Bubble style range extended
    private val _enableReadReceipt = mutableStateOf(prefs.getBoolean("readReceipt", false))
    val enableReadReceipt: State<Boolean> = _enableReadReceipt
    fun setReadReceipt(enable: Boolean) {
        _enableReadReceipt.value = enable
        prefs.edit().putBoolean("readReceipt", enable).apply()
    }

    // Message Font Size: 12..24, default 16
    private val _fontSize = mutableFloatStateOf(prefs.getFloat("fontSize", 16f))
    val fontSize: State<Float> = _fontSize
    fun setFontSize(size: Float) {
        _fontSize.floatValue = size
        prefs.edit().putFloat("fontSize", size).apply()
    }
}

class TtsProviderViewModel(private val repository: AlinRepository) : ViewModel() {
    val allTtsProviders: StateFlow<List<com.example.ALin.data.db.TtsProviderEntity>> = repository.allTtsProviders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _syncStatus = MutableStateFlow("")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    fun saveTtsProvider(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch { repository.saveTtsProvider(provider) }
    }

    fun deleteTtsProvider(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch { repository.deleteTtsProvider(provider) }
    }

    fun syncVoices(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch {
            _syncStatus.value = "正在获取语音列表..."
            val voices = repository.syncTtsVoices(provider)
            if (voices.isNotEmpty()) {
                val voicesJson = voices.joinToString(",") { "${it.voice_id}:${it.name}" }
                repository.saveTtsProvider(provider.copy(availableVoices = voicesJson))
                _syncStatus.value = "获取成功，共 ${voices.size} 个语音"
            } else {
                _syncStatus.value = "获取失败，请检查服务商配置"
            }
            kotlinx.coroutines.delay(3000)
            _syncStatus.value = ""
        }
    }

    fun syncModels(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch {
            _syncStatus.value = "正在获取模型列表..."
            val models = repository.syncTtsModels(provider)
            if (models.isNotEmpty()) {
                val modelsJson = models.joinToString(",") { "${it.id}:${it.id}" }
                repository.saveTtsProvider(provider.copy(availableModels = modelsJson))
                _syncStatus.value = "获取成功，共 ${models.size} 个模型"
            } else {
                _syncStatus.value = "获取模型失败，请检查服务商配置"
            }
            kotlinx.coroutines.delay(3000)
            _syncStatus.value = ""
        }
    }

    fun syncAll(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch {
            _syncStatus.value = "正在同步模型与语音..."
            val models = repository.syncTtsModels(provider)
            val voices = repository.syncTtsVoices(provider)
            
            val modelsJson = if (models.isNotEmpty()) models.joinToString(",") { "${it.id}:${it.id}" } else provider.availableModels
            val voicesJson = if (voices.isNotEmpty()) voices.joinToString(",") { "${it.voice_id}:${it.name}" } else provider.availableVoices
            
            // Auto-select first model/voice if currently empty
            var finalModelId = provider.modelId
            if (finalModelId.isBlank() || finalModelId == "tts-1") {
                models.firstOrNull()?.let { finalModelId = it.id }
            }
            var finalVoiceId = provider.voiceId
            if (finalVoiceId.isBlank() || finalVoiceId == "alloy") {
                voices.firstOrNull()?.let { finalVoiceId = it.voice_id }
            }

            repository.saveTtsProvider(provider.copy(
                availableModels = modelsJson, 
                availableVoices = voicesJson,
                modelId = finalModelId,
                voiceId = finalVoiceId
            ))
            
            val modelCount = if (models.isNotEmpty()) models.size else getAvailableModels(provider).size
            val voiceCount = if (voices.isNotEmpty()) voices.size else getAvailableVoices(provider).size
            _syncStatus.value = "同步完成: ${modelCount}模型 / ${voiceCount}声音"
            kotlinx.coroutines.delay(3000)
            _syncStatus.value = ""
        }
    }

    fun getAvailableVoices(provider: com.example.ALin.data.db.TtsProviderEntity): List<Pair<String, String>> {
        if (provider.availableVoices.isBlank()) return emptyList()
        return provider.availableVoices.split(",").mapNotNull {
            val parts = it.split(":", limit = 2)
            if (parts.size == 2) Pair(parts[0], parts[1]) else null
        }
    }

    fun getAvailableModels(provider: com.example.ALin.data.db.TtsProviderEntity): List<Pair<String, String>> {
        if (provider.availableModels.isBlank()) return emptyList()
        return provider.availableModels.split(",").mapNotNull {
            val parts = it.split(":", limit = 2)
            if (parts.size == 2) Pair(parts[0], parts[1]) else null
        }
    }

    fun testTts(provider: com.example.ALin.data.db.TtsProviderEntity, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                _syncStatus.value = "正在测试连接并同步..."
                // 如果目前没有语音/模型，尝试先同步
                val syncedVoices = if (provider.availableVoices.isBlank()) repository.syncTtsVoices(provider) else emptyList()
                val syncedModels = if (provider.availableModels.isBlank()) repository.syncTtsModels(provider) else emptyList()
                
                if (syncedVoices.isNotEmpty() || syncedModels.isNotEmpty()) {
                    val voicesJson = if (syncedVoices.isNotEmpty()) syncedVoices.joinToString(",") { "${it.voice_id}:${it.name}" } else provider.availableVoices
                    val modelsJson = if (syncedModels.isNotEmpty()) syncedModels.joinToString(",") { "${it.id}:${it.id}" } else provider.availableModels
                    repository.saveTtsProvider(provider.copy(availableVoices = voicesJson, availableModels = modelsJson))
                }

                _syncStatus.value = "正在试听生成..."
                // 测试生成
                val file = repository.generateSpeech("你好，这是语音连接测试。")
                if (file != null && file.exists()) {
                    val sizeKB = file.length() / 1024
                    _syncStatus.value = "✅ 测试通过！生成成功 (${sizeKB}KB)"
                    onResult(true, "测试成功")
                } else {
                    _syncStatus.value = "❌ 语音生成失败，请检查模型ID和语音ID"
                    onResult(false, "生成失败")
                }
            } catch (e: Exception) {
                _syncStatus.value = "❌ 连接失败: ${e.message}"
                onResult(false, e.message ?: "连接失败")
            }
            kotlinx.coroutines.delay(3000)
            _syncStatus.value = ""
        }
    }

    @Deprecated("Use testTts(provider, onResult) instead", replaceWith = ReplaceWith("testTts(provider, onResult)"))
    fun testTts(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val file = repository.generateSpeech("你好，这是语音测试。")
            if (file != null) {
                onResult(true, "语音生成成功，大小 ${file.length() / 1024}KB")
            } else {
                onResult(false, "语音生成失败，请检查配置")
            }
        }
    }

    fun updateCharacterVoiceStyle(characterId: Long, voiceStyle: String) {
        viewModelScope.launch { repository.updateCharacterVoiceStyle(characterId, voiceStyle) }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TtsProviderViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return TtsProviderViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class VoiceCallViewModel(private val repository: AlinRepository) : ViewModel() {

    enum class CallState { IDLE, LISTENING, THINKING, SPEAKING }

    data class CallMessage(
        val role: String, // "user" or "assistant"
        val content: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    private val _callState = MutableStateFlow(CallState.IDLE)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _currentSubtitle = MutableStateFlow("")
    val currentSubtitle: StateFlow<String> = _currentSubtitle.asStateFlow()

    private val _callHistory = MutableStateFlow<List<CallMessage>>(emptyList())
    val callHistory: StateFlow<List<CallMessage>> = _callHistory.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isFloating = MutableStateFlow(false)
    val isFloating: StateFlow<Boolean> = _isFloating.asStateFlow()

    private val _isMinimized = MutableStateFlow(false)
    val isMinimized: StateFlow<Boolean> = _isMinimized.asStateFlow()

    private val _currentCharacter = MutableStateFlow<com.example.ALin.data.db.CharacterEntity?>(null)
    val currentCharacter: StateFlow<com.example.ALin.data.db.CharacterEntity?> = _currentCharacter.asStateFlow()

    private var currentCharacterId: Long = 0L

    fun setCharacter(characterId: Long) {
        currentCharacterId = characterId
        viewModelScope.launch {
            _currentCharacter.value = repository.getCharacterById(characterId)
        }
    }

    fun setListening() {
        _callState.value = CallState.LISTENING
    }

    fun onPartialResult(text: String) {
        _currentSubtitle.value = text
    }

    fun onRecognized(text: String) {
        if (text.isBlank()) return
        _callHistory.value = _callHistory.value + CallMessage("user", text)
        _callState.value = CallState.THINKING
        _currentSubtitle.value = "思考中..."
        viewModelScope.launch {
            repository.sendMessage(currentCharacterId, text)
        }
    }

    fun onAiResponse(text: String) {
        _callHistory.value = _callHistory.value + CallMessage("assistant", text)
        _currentSubtitle.value = text
        _callState.value = CallState.SPEAKING
    }

    fun onSpeechFinished() {
        _callState.value = CallState.LISTENING
        _currentSubtitle.value = ""
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun setFloating(floating: Boolean) {
        _isFloating.value = floating
    }

    fun setMinimized(minimized: Boolean) {
        _isMinimized.value = minimized
    }

    fun endCall() {
        _callState.value = CallState.IDLE
        _currentSubtitle.value = ""
        _callHistory.value = emptyList()
        _isFloating.value = false
        _isMinimized.value = false
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VoiceCallViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return VoiceCallViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}