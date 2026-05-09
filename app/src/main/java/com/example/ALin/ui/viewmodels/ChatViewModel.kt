package com.example.ALin.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.ChatMessageEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChatViewModel(private val repository: AlinRepository) : ViewModel() {

    private val _currentCharacter = MutableStateFlow<CharacterEntity?>(null)
    val currentCharacter: StateFlow<CharacterEntity?> = _currentCharacter.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _characterId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ChatMessageEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { id -> repository.getMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setCharacter(characterId: Long) {
        if (_characterId.value == characterId) return
        _characterId.value = characterId
        viewModelScope.launch {
            val character = repository.getCharacterById(characterId)
            _currentCharacter.value = character
        }
    }

    fun getMessages(characterId: Long): StateFlow<List<ChatMessageEntity>> = messages

    fun sendMessage(content: String) {
        val characterId = _currentCharacter.value?.id ?: return
        if (content.isBlank()) return

        // AI 的时间与场景感知注入
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val timeContext = when (hour) {
            in 5..8 -> "清晨，刚起不久"
            in 9..11 -> "上午，正处在学习或工作状态"
            in 12..13 -> "中午，正处于午休或吃饭时间"
            in 14..17 -> "下午，处于工作或学习状态"
            in 18..19 -> "傍晚，下班或放学，吃晚饭"
            in 20..22 -> "晚上，是一天中放松休息和娱乐的时刻"
            in 23..24 -> "深夜，准备休息睡觉了"
            else -> "凌晨夜深人静，这时候应该在熟睡"
        }
        val timeString = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(calendar.time)
        // 构造对用户无感、只给 AI 看的系统隐性提示
        val timePrefix = "【系统环境感知：当前现实时间是 $timeString($timeContext)，请结合你的设定和此时该做的事自然回复。】\n"

        viewModelScope.launch {
            _isLoading.value = true
            // 自动拼接场景感知前缀发给底层大模型
            repository.sendMessage(characterId, timePrefix + content)
            _isLoading.value = false
        }
    }

    fun updateCharacterSettings(
        limit: Int,
        longContext: Boolean,
        backgroundUrl: String? = null,
        opacity: Float = 1f,
        isMuted: Boolean = false,
        coreMemory: String? = null,
        enableVoiceReply: Boolean? = null,
        showTimestamp: Boolean? = null
    ) {
        val character = _currentCharacter.value ?: return
        viewModelScope.launch {
            val updated = character.copy(
                contextLimit = limit,
                enableLongContext = longContext,
                chatBackgroundUrl = backgroundUrl,
                chatBackgroundOpacity = opacity,
                isMuted = isMuted,
                coreMemory = coreMemory ?: character.coreMemory,
                enableVoiceReply = enableVoiceReply ?: character.enableVoiceReply,
                showTimestamp = showTimestamp ?: character.showTimestamp
            )
            repository.updateCharacter(updated)
            _currentCharacter.value = updated
        }
    }

    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing: StateFlow<Boolean> = _isSummarizing.asStateFlow()

    fun summarizeCoreMemory() {
        val characterId = _characterId.value ?: return
        viewModelScope.launch {
            _isSummarizing.value = true
            val result = repository.summarizeCoreMemory(characterId)
            if (result.isSuccess) {
                _currentCharacter.value = repository.getCharacterById(characterId)
            }
            _isSummarizing.value = false
        }
    }

    fun clearMessages(characterId: Long) {
        viewModelScope.launch {
            repository.clearMessages(characterId)
        }
    }

    fun updateCharacterVoiceStyle(characterId: Long, voiceStyle: String) {
        viewModelScope.launch {
            repository.updateCharacterVoiceStyle(characterId, voiceStyle)
            _currentCharacter.value = repository.getCharacterById(characterId)
        }
    }

    // ======== 引用回复 ========
    private val _quotedMessage = MutableStateFlow<ChatMessageEntity?>(null)
    val quotedMessage: StateFlow<ChatMessageEntity?> = _quotedMessage.asStateFlow()

    fun setQuoteMessage(msg: ChatMessageEntity?) {
        _quotedMessage.value = msg
    }

    fun sendQuotedMessage(content: String) {
        val characterId = _currentCharacter.value?.id ?: return
        if (content.isBlank()) return
        val quoted = _quotedMessage.value
        _quotedMessage.value = null

        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val timeContext = when (hour) {
            in 5..8 -> "清晨，刚起不久"
            in 9..11 -> "上午，正处在学习或工作状态"
            in 12..13 -> "中午，正处于午休或吃饭时间"
            in 14..17 -> "下午，处于工作或学习状态"
            in 18..19 -> "傍晚，下班或放学，吃晚饭"
            in 20..22 -> "晚上，是一天中放松休息和娱乐的时刻"
            in 23..24 -> "深夜，准备休息睡觉了"
            else -> "凌晨夜深人静，这时候应该在熟睡"
        }
        val timeString = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(calendar.time)
        val timePrefix = "【系统环境感知：当前现实时间是 $timeString($timeContext)，请结合你的设定和此时该做的事自然回复。】\n"

        viewModelScope.launch {
            _isLoading.value = true
            val fullContent = if (quoted != null) {
                val quoteText = quoted.content.take(50)
                "[引用 \"$quoteText\"] $content"
            } else content
            repository.sendMessageWithQuote(characterId, timePrefix + fullContent, quoted?.id, quoted?.content?.take(80))
            _isLoading.value = false
        }
    }

    // ======== 删除消息 & 收藏 ========
    fun deleteMessage(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.deleteMessage(message)
        }
    }

    fun toggleFavorite(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.toggleMessageFavorite(message)
        }
    }

    // ======== 聊天记录导出 ========
    private val _exportedText = MutableStateFlow<String?>(null)
    val exportedText: StateFlow<String?> = _exportedText.asStateFlow()

    fun exportChat() {
        val characterId = _characterId.value ?: return
        viewModelScope.launch {
            _exportedText.value = repository.exportChatToText(characterId)
        }
    }

    fun clearExportedText() {
        _exportedText.value = null
    }

    // ======== 图片发送 ========
    fun sendImage(imageUrl: String) {
        val characterId = _currentCharacter.value?.id ?: return
        viewModelScope.launch {
            _isLoading.value = true
            repository.sendImageMessage(characterId, imageUrl)
            _isLoading.value = false
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ChatViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}