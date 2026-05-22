package com.example.ALin.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.CompanionScenarios
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.RelationshipEventEntity
import com.example.ALin.data.db.ScenarioProgressEntity
import com.example.ALin.data.db.SharedDiaryEntryEntity
import com.example.ALin.data.db.DailyTaskEntity
import com.example.ALin.utils.HolidayInfo
import com.example.ALin.utils.HolidayUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

class CompanionViewModel(private val repository: AlinRepository) : ViewModel() {

    private val _characterId = MutableStateFlow<Long?>(null)
    
    val todayTasks: StateFlow<List<DailyTaskEntity>> = flow {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        repository.refreshDailyTasks(date)
        repository.getDailyTasksForDate(date).collect { emit(it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingHolidays: StateFlow<List<Pair<HolidayInfo, Int>>> = flow {
        while (true) {
            emit(HolidayUtils.getUpcomingHolidays(14))
            kotlinx.coroutines.delay(3600000) // 每小时更新一次
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCharacter: StateFlow<CharacterEntity?> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getCharacterFlowById(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val relationshipEvents: StateFlow<List<RelationshipEventEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getRelationshipEvents(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val diaryEntries: StateFlow<List<SharedDiaryEntryEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getSharedDiaries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val scenarioProgress: StateFlow<List<ScenarioProgressEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getScenarioProgress(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allScenarios: StateFlow<List<com.example.ALin.data.db.ScenarioEntity>> = flow {
        repository.initializeScenariosIfNeeded()
        repository.getAllScenarios().collect { emit(it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scenarios = CompanionScenarios.all

    val isVip: StateFlow<Boolean> = MutableStateFlow(true)

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    private val _isDiaryLoading = MutableStateFlow(false)
    val isDiaryLoading: StateFlow<Boolean> = _isDiaryLoading.asStateFlow()

    fun setCharacter(characterId: Long) {
        _characterId.value = characterId
    }

    fun addDiaryEntry(content: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            _isDiaryLoading.value = true
            val result = repository.addSharedDiaryEntry(id, content)
            _isDiaryLoading.value = false
            if (result.isSuccess) {
                _uiMessage.emit("日记已保存，TA 正在写回应…")
            } else {
                _uiMessage.emit(result.exceptionOrNull()?.message ?: "保存失败")
            }
        }
    }

    fun startScenario(scenarioId: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            val result = repository.startScenario(id, scenarioId)
            if (result.isSuccess) {
                _uiMessage.emit("剧本已开始，去聊天里继续吧")
            } else {
                _uiMessage.emit(result.exceptionOrNull()?.message ?: "无法开始")
            }
        }
    }

    fun advanceScenario(scenarioId: String) {
        val charId = _characterId.value ?: return
        viewModelScope.launch {
            val result = repository.advanceScenario(charId, scenarioId)
            if (result.isSuccess) {
                val msg = if (result.getOrNull() == "completed") "剧本圆满落幕！" else "已进入下一幕"
                _uiMessage.emit(msg)
            } else {
                _uiMessage.emit(result.exceptionOrNull()?.message ?: "无法推进")
            }
        }
    }

    fun pinMilestone(title: String, description: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            repository.pinMilestone(id, title, description)
            _uiMessage.emit("已钉为纪念日")
        }
    }

    fun progressFor(scenarioId: String): ScenarioProgressEntity? =
        scenarioProgress.value.find { it.scenarioId == scenarioId }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CompanionViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CompanionViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
