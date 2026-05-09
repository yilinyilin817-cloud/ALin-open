package com.example.ALin.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController // 引入键盘控制器
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ALin.R
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.ChatMessageEntity
import com.example.ALin.ui.viewmodels.ChatViewModel
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.UserViewModel
import com.example.ALin.ui.viewmodels.VoiceCallViewModel
import com.example.ALin.utils.ImageUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.gestures.detectTransformGestures
import kotlin.math.roundToInt

private val stickerRegex = Regex("<sticker:(.*?)>")
private val envAwarenessRegex = Regex("【系统环境感知：.*?】\\n?")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    mainViewModel: MainViewModel,
    userViewModel: com.example.ALin.ui.viewmodels.UserViewModel,
    voiceCallViewModel: com.example.ALin.ui.viewmodels.VoiceCallViewModel,
    characterId: Long,
    isHomeScreen: Boolean = false,
    onMenuClick: () -> Unit = {},
    onBack: () -> Unit
) {
    LaunchedEffect(characterId) {
        viewModel.setCharacter(characterId)
    }

    val character by viewModel.currentCharacter.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val vipStatus by userViewModel.vipStatus.collectAsState()
    val isVip = (vipStatus?.vipLevel ?: 0) > 0 ||
            listOf("银", "金", "钻", "黑", "白金").any { vipStatus?.vipName?.contains(it) == true }

    val listState = rememberLazyListState()
    var showTools by remember { mutableStateOf(false) }
    var showChatInfo by remember { mutableStateOf(false) }
    var showVoiceCallOverlay by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }

    val globalBgPath = mainViewModel.chatBackgroundPath.value
    val globalOpacity = mainViewModel.chatBackgroundOpacity.value
    val userAvatarPath = mainViewModel.userAvatarPath.value
    val bubbleStyle by mainViewModel.bubbleStyle
    val enableParticles by mainViewModel.enableParticles
    val particleEffectType by mainViewModel.particleEffectType
    val chatFontSize by mainViewModel.fontSize

    // 导出聊天记录
    val exportedText by viewModel.exportedText.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(exportedText) {
        exportedText?.let { text ->
            if (text.isNotBlank()) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_TEXT, text)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(intent, "导出聊天记录"))
                viewModel.clearExportedText()
            }
        }
    }

    // 图片选择器
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            val localPath = ImageUtils.saveImageToInternalStorage(context, it)
            if (localPath != null) viewModel.sendImage(localPath)
        }
    }

    // 【新增】：键盘控制器
    val keyboardController = LocalSoftwareKeyboardController.current

    // 好感度升级提示
    val snackbarHostState = remember { SnackbarHostState() }
    var lastAffinityLevel by remember { mutableIntStateOf(-1) }
    LaunchedEffect(character?.affinity) {
        val currentAffinity = character?.affinity ?: 0
        val currentLevel = com.example.ALin.utils.AffinityUtils.getLevel(currentAffinity).level
        if (lastAffinityLevel >= 0 && currentLevel > lastAffinityLevel) {
            val rewardText = com.example.ALin.utils.AffinityUtils.getLevelUpReward(currentLevel)
            if (rewardText.isNotBlank()) {
                snackbarHostState.showSnackbar(rewardText, duration = SnackbarDuration.Long)
            }
        }
        lastAffinityLevel = currentLevel
    }

    val infiniteTransition = rememberInfiniteTransition(label = "streamer")
    val streamerOffsetState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "offset"
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && !isSearching) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val imeState = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(imeState) {
        if (imeState > 0 && messages.isNotEmpty() && !isSearching) {
            // 等待键盘动画完成后再滚动，避免键盘弹起过程中频繁触发滚动
            kotlinx.coroutines.delay(300)
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // 【核心交互优化】：当用户主动滑动聊天列表时（非键盘弹出导致），才自动隐藏工具栏
    // 使用 debounce 避免键盘弹出时的布局变化被误判为滚动
    val isUserScrolling = listState.isScrollInProgress
    LaunchedEffect(isUserScrolling) {
        if (isUserScrolling) {
            // 延迟一小段时间确认是真正的用户滚动，而非键盘弹出导致的布局重排
            kotlinx.coroutines.delay(100)
            if (listState.isScrollInProgress) {
                showTools = false
                keyboardController?.hide()
            }
        }
    }

    if (showChatInfo && character != null) {
        ChatInfoDialog(
            character = character!!,
            onDismiss = { showChatInfo = false },
            onClearHistory = { viewModel.clearMessages(characterId); showChatInfo = false },
            onUpdateSettings = { limit, longContext, bgUrl, opacity, muted -> viewModel.updateCharacterSettings(limit, longContext, bgUrl, opacity, muted) },
            onUpdateCoreMemory = { memory -> viewModel.updateCharacterSettings(character!!.contextLimit, character!!.enableLongContext, character!!.chatBackgroundUrl, character!!.chatBackgroundOpacity, character!!.isMuted, memory) },
            onSummarizeCoreMemory = { viewModel.summarizeCoreMemory() },
            isSummarizing = viewModel.isSummarizing.collectAsState().value,
            onSearchOpen = { showChatInfo = false; isSearching = true },
            onUpdateVoiceStyle = { style -> viewModel.updateCharacterVoiceStyle(characterId, style) },
            isVip = isVip,
            onToggleVoiceReply = { enabled -> viewModel.updateCharacterSettings(character!!.contextLimit, character!!.enableLongContext, character!!.chatBackgroundUrl, character!!.chatBackgroundOpacity, character!!.isMuted, null, enabled) },
            onExportChat = { viewModel.exportChat() },
            onToggleTimestamp = { enabled -> viewModel.updateCharacterSettings(character!!.contextLimit, character!!.enableLongContext, character!!.chatBackgroundUrl, character!!.chatBackgroundOpacity, character!!.isMuted, null, null, enabled) }
        )
    }

    val filteredMessages = remember(messages, searchQuery) {
        messages.filter { msg ->
            val processedContent = msg.content.replace("\\n", "\n").replace(envAwarenessRegex, "")
            val isSystem = msg.role == "system" || (processedContent.startsWith("【系统提示】") && processedContent.contains("拍了拍"))
            if (isSystem) return@filter true
            val isSearchMatch = searchQuery.isBlank() || processedContent.contains(searchQuery, ignoreCase = true)
            val stickerMatch = stickerRegex.find(processedContent)
            val extractedSticker = stickerMatch?.groupValues?.get(1)
            val finalStickerUrl = msg.stickerUrl ?: extractedSticker
            val cleanText = processedContent.replace("\\[(.*?)\\]".toRegex(), "").replace(stickerRegex, "").trim()
            isSearchMatch && (cleanText.isNotBlank() || finalStickerUrl != null)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isSearching) {
                Box(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f)).statusBarsPadding()) {
                    SearchTopBar(query = searchQuery, onQueryChange = { searchQuery = it }, onClose = { isSearching = false; searchQuery = "" })
                }
            } else {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Column(verticalArrangement = Arrangement.Top, modifier = Modifier.fillMaxHeight().padding(top = 8.dp)) {
                            Text(
                                text = if (isHomeScreen) (character?.name ?: stringResource(R.string.title_home)) else (character?.name ?: ""),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                                maxLines = 1
                            )
                            character?.let { ch ->
                                val affinityLevel = com.example.ALin.utils.AffinityUtils.getLevel(ch.affinity)
                                val progress = com.example.ALin.utils.AffinityUtils.getProgress(ch.affinity)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(affinityLevel.icon, fontSize = 9.sp)
                                    Spacer(Modifier.width(3.dp))
                                    Text(text = affinityLevel.name, fontSize = 9.sp, color = affinityLevel.color, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.width(6.dp))
                                    Box(modifier = Modifier.width(32.dp).height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))) {
                                        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(fraction = progress.coerceAtLeast(0.05f)).clip(CircleShape).background(affinityLevel.color))
                                    }
                                }
                            }
                            if (isLoading) {
                                Text("正在输入...", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    navigationIcon = {
                        val iconModifier = Modifier.fillMaxHeight().padding(top = 4.dp)
                        if (isHomeScreen) IconButton(onClick = { showTools = false; keyboardController?.hide(); onMenuClick() }, modifier = iconModifier) { Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.desc_menu)) }
                        else IconButton(onClick = onBack, modifier = iconModifier) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.desc_back)) }
                    },
                    actions = {
                        IconButton(onClick = { showChatInfo = true }, modifier = Modifier.fillMaxHeight().padding(top = 4.dp)) { Icon(Icons.Default.MoreHoriz, contentDescription = "聊天信息", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
                )
            }
        },
        bottomBar = {
            if (!isSearching) {
                val quotedMsg by viewModel.quotedMessage.collectAsState()
                ChatInput(
                    onSendMessage = { viewModel.sendQuotedMessage(it) },
                    isLoading = isLoading,
                    showTools = showTools,
                    onToggleTools = { showTools = !showTools; if (showTools) { keyboardController?.hide() } },
                    onVoiceCall = { showVoiceCallOverlay = true },
                    quotedMessage = quotedMsg,
                    onCancelQuote = { viewModel.setQuoteMessage(null) },
                    onImagePick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
            }
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) {
                    showTools = false
                    keyboardController?.hide()
                }
        ) {
            val bgUrl = character?.chatBackgroundUrl ?: globalBgPath
            val bgOpacity = if (character?.chatBackgroundUrl != null) character?.chatBackgroundOpacity ?: 1f else globalOpacity
            if (bgUrl != null) {
                val bgModel = remember(bgUrl) { if (bgUrl.startsWith("/")) File(bgUrl) else bgUrl }
                AsyncImage(model = bgModel, contentDescription = "聊天背景", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = bgOpacity)
            }
            if (enableParticles) {
                ParticleEffectCanvas(modifier = Modifier.fillMaxSize(), effectType = particleEffectType)
            }

            // 引用回复栏
            val quotedMsg by viewModel.quotedMessage.collectAsState()

            if (filteredMessages.isEmpty() && !isLoading) {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    com.example.ALin.ui.components.EmptyStateView(
                        icon = Icons.Default.ChatBubbleOutline,
                        title = "开始对话吧",
                        description = "发送第一条消息，和 ${character?.name ?: "AI"} 聊聊吧"
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 16.dp, start = 16.dp, end = 16.dp, top = 8.dp)
                ) {
                    itemsIndexed(
                    items = filteredMessages,
                    key = { _, msg -> msg.id }
                ) { index, message ->
                    val prevMessage = filteredMessages.getOrNull(index - 1)

                    fun isSystemMsg(msg: ChatMessageEntity?): Boolean {
                        if (msg == null) return false
                        val content = msg.content.replace("\\n", "\n").replace(envAwarenessRegex, "")
                        return msg.role == "system" || (content.startsWith("【系统提示】") && content.contains("拍了拍"))
                    }

                    // 时间分组：间隔>5分钟插入时间分隔条
                    val showTimeDivider = prevMessage == null ||
                        (message.timestamp - prevMessage.timestamp > 5 * 60 * 1000)
                    if (showTimeDivider) {
                        val cal = java.util.Calendar.getInstance().apply { timeInMillis = message.timestamp }
                        val now = java.util.Calendar.getInstance()
                        val timeText = when {
                            cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) &&
                            cal.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR) -> {
                                val h = String.format(java.util.Locale.getDefault(), "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                                "今天 $h"
                            }
                            cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) &&
                            cal.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR) - 1 -> {
                                val h = String.format(java.util.Locale.getDefault(), "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                                "昨天 $h"
                            }
                            else -> String.format(java.util.Locale.getDefault(), "%d/%d/%d %02d:%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH)+1, cal.get(java.util.Calendar.DAY_OF_MONTH), cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                        }
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(timeText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                    }

                    val isFirstInGroup = prevMessage == null || prevMessage.role != message.role || isSystemMsg(prevMessage)

                    MessageBubble(
                        message = message,
                        avatarUrl = character?.avatarUrl,
                        userAvatarPath = userAvatarPath,
                        bubbleStyle = bubbleStyle,
                        streamerOffsetState = streamerOffsetState,
                        fontSize = chatFontSize,
                        isFirstInGroup = isFirstInGroup,
                        showTimestamp = character?.showTimestamp == true,
                        onAvatarDoubleClick = { isUserAvatar ->
                            val prompt = if (isUserAvatar) "你拍了拍自己" else "你拍了拍${character?.name}"
                            viewModel.sendMessage("【系统提示】：$prompt")
                        },
                        onQuoteReply = { msg -> viewModel.setQuoteMessage(msg) },
                        onDeleteMessage = { msg -> viewModel.deleteMessage(msg) },
                        onToggleFavorite = { msg -> viewModel.toggleFavorite(msg) }
                    )
                }
            }
            }
        }

        // Floating voice call overlay
        if (showVoiceCallOverlay && character != null) {
            VoiceCallFloatingOverlay(
                character = character!!,
                onClose = { showVoiceCallOverlay = false },
                viewModel = voiceCallViewModel,
                repository = (LocalContext.current.applicationContext as com.example.ALin.AlinApplication).repository
            )
        }
    }
}

@Composable
fun VoiceCallFloatingOverlay(
    character: com.example.ALin.data.db.CharacterEntity,
    onClose: () -> Unit,
    viewModel: com.example.ALin.ui.viewmodels.VoiceCallViewModel,
    repository: com.example.ALin.data.AlinRepository
) {
    val context = LocalContext.current
    val callState by viewModel.callState.collectAsState()
    val subtitle by viewModel.currentSubtitle.collectAsState()
    
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val scope = rememberCoroutineScope()

    // Draggable state
    var offset by remember { mutableStateOf(Offset(0f, 0f)) }

    DisposableEffect(Unit) {
        viewModel.setCharacter(character.id)
        onDispose {
            speechRecognizer?.stopListening(); speechRecognizer?.destroy()
            mediaPlayer?.release(); speechRecognizer = null; mediaPlayer = null
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            speechRecognizer = it
            it.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { viewModel.setListening() }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    if (viewModel.callState.value == com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.LISTENING) {
                        scope.launch { kotlinx.coroutines.delay(500); startListening() }
                    }
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        viewModel.onRecognized(text)
                    } else if (viewModel.callState.value == com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.LISTENING) {
                        scope.launch { kotlinx.coroutines.delay(300); startListening() }
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    viewModel.onPartialResult(text)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.CHINESE.toString())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.startListening(intent)
    }

    fun playAudio(text: String) {
        scope.launch {
            val file = repository.generateSpeech(text)
            if (file != null && file.exists()) {
                try {
                    mediaPlayer?.release()
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(file.absolutePath); prepare(); start()
                        setOnCompletionListener { it.release(); file.delete(); viewModel.onSpeechFinished() }
                    }
                } catch (_: Exception) { file.delete(); viewModel.onSpeechFinished() }
            } else { viewModel.onSpeechFinished() }
        }
    }

    LaunchedEffect(callState) {
        when (callState) {
            com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.THINKING -> {
                var attempts = 0
                while (attempts < 60) {
                    kotlinx.coroutines.delay(500)
                    val messages = repository.getMessages(character.id).first()
                    val last = messages.lastOrNull { it.role == "assistant" }
                    if (last != null && last.content.isNotBlank()) {
                        viewModel.onAiResponse(last.content)
                        playAudio(last.content)
                        break
                    }
                    attempts++
                }
                if (attempts >= 60) { viewModel.onSpeechFinished() }
            }
            com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.LISTENING -> startListening()
            else -> {}
        }
    }

    // Floating Draggable Card
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
                .size(width = 170.dp, height = 240.dp)
                .align(Alignment.Center)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, _, _ ->
                        offset = Offset(offset.x + pan.x, offset.y + pan.y)
                    }
                }
                .shadow(16.dp, RoundedCornerShape(24.dp)),
            color = Color.Black.copy(alpha = 0.85f),
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top control: minimize
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { viewModel.setMinimized(true); onClose() }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.CloseFullscreen, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    }
                }

                // Avatar
                Surface(modifier = Modifier.size(64.dp), shape = CircleShape, color = Color(0xFF2A2A4A)) {
                    val avatarUrl = character.avatarUrl
                    if (avatarUrl != null) {
                        val avModel = remember(avatarUrl) { if (avatarUrl.startsWith("/")) File(avatarUrl) else avatarUrl }
                        AsyncImage(model = avModel, contentDescription = null, contentScale = ContentScale.Crop)
                    } else {
                        Box(contentAlignment = Alignment.Center) { Text(character.name.take(1), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                    }
                }

                Text(character.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)

                val statusColor = when (callState) {
                    com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.LISTENING -> Color(0xFF42A5F5)
                    com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.THINKING -> Color(0xFFFFCA28)
                    com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.SPEAKING -> Color(0xFF66BB6A)
                    else -> Color.White.copy(alpha = 0.6f)
                }
                Text(
                    text = when(callState) {
                        com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.LISTENING -> "正在聆听..."
                        com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.THINKING -> "思考中..."
                        com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.SPEAKING -> "回复中..."
                        else -> "准备就绪"
                    },
                    color = statusColor, fontSize = 11.sp
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.endCall(); onClose() }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.CallEnd, null, tint = Color(0xFFEF5350), modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = {
                        if (callState == com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.IDLE) { viewModel.setListening() }
                        else { speechRecognizer?.stopListening(); viewModel.endCall(); onClose() }
                    }, modifier = Modifier.size(40.dp)) {
                        Icon(if (callState == com.example.ALin.ui.viewmodels.VoiceCallViewModel.CallState.IDLE) Icons.Default.Phone else Icons.Default.MicOff, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

// ==================== 粒子效果系统 ====================

open class BaseParticle {
    var x = 0f; var y = 0f
    var radius = (2..6).random().toFloat()
    var alpha = Math.random().toFloat() * 0.6f + 0.1f
    var speed = Math.random().toFloat() * 1.5f + 0.5f
    var phase = Math.random().toFloat() * 6.28f // 用于摇摆动画的相位
    var initialized = false

    open fun init(width: Float, height: Float) {
        if (!initialized) {
            x = Math.random().toFloat() * width
            y = Math.random().toFloat() * height
            initialized = true
        }
    }

    open fun update(width: Float, height: Float) {
        init(width, height)
        y -= speed
        if (y < -10f) {
            y = height + 10f
            x = Math.random().toFloat() * width
            alpha = Math.random().toFloat() * 0.6f + 0.1f
        }
    }
}

class StardustParticle : BaseParticle() {
    private var twinklePhase = Math.random().toFloat() * 6.28f
    private var twinkleSpeed = Math.random().toFloat() * 0.04f + 0.02f

    override fun update(width: Float, height: Float) {
        init(width, height)
        twinklePhase += twinkleSpeed
        alpha = (0.3f + 0.4f * kotlin.math.sin(twinklePhase)).coerceIn(0.05f, 0.7f)
        radius = (1.5f + 1.5f * kotlin.math.sin(twinklePhase * 0.7f)).coerceIn(1f, 4f)
        // 缓慢漂移
        x += kotlin.math.sin(phase + twinklePhase * 0.3f) * 0.3f
        y -= speed * 0.2f
        if (y < -10f) { y = height + 10f; x = Math.random().toFloat() * width }
    }
}

class SakuraParticle : BaseParticle() {
    private var swayAmplitude = Math.random().toFloat() * 80f + 30f
    private var swaySpeed = Math.random().toFloat() * 0.02f + 0.01f
    private var rotationSpeed = Math.random().toFloat() * 0.03f + 0.01f

    override fun init(width: Float, height: Float) {
        if (!initialized) {
            x = Math.random().toFloat() * width
            y = -Math.random().toFloat() * height * 0.5f // 从顶部上方开始
            radius = (3..8).random().toFloat()
            alpha = Math.random().toFloat() * 0.4f + 0.2f
            speed = Math.random().toFloat() * 0.8f + 0.3f
            initialized = true
        }
    }

    override fun update(width: Float, height: Float) {
        init(width, height)
        phase += swaySpeed
        y += speed
        x += kotlin.math.sin(phase) * swayAmplitude * 0.02f
        if (y > height + 20f) {
            y = -20f
            x = Math.random().toFloat() * width
        }
    }
}

class HeartParticle : BaseParticle() {
    override fun init(width: Float, height: Float) {
        if (!initialized) {
            x = Math.random().toFloat() * width
            y = height + Math.random().toFloat() * 50f
            radius = (4..10).random().toFloat()
            alpha = Math.random().toFloat() * 0.4f + 0.15f
            speed = Math.random().toFloat() * 0.6f + 0.3f
            initialized = true
        }
    }

    override fun update(width: Float, height: Float) {
        init(width, height)
        phase += 0.015f
        y -= speed
        x += kotlin.math.sin(phase) * 0.5f
        alpha = (0.15f + 0.15f * kotlin.math.sin(phase * 2f)).coerceIn(0.05f, 0.4f)
        if (y < -20f) {
            y = height + 20f
            x = Math.random().toFloat() * width
        }
    }
}

class BubbleParticle : BaseParticle() {
    override fun init(width: Float, height: Float) {
        if (!initialized) {
            x = Math.random().toFloat() * width
            y = height + Math.random().toFloat() * 50f
            radius = (5..14).random().toFloat()
            alpha = Math.random().toFloat() * 0.2f + 0.05f
            speed = Math.random().toFloat() * 0.5f + 0.2f
            initialized = true
        }
    }

    override fun update(width: Float, height: Float) {
        init(width, height)
        phase += 0.01f
        y -= speed
        x += kotlin.math.sin(phase) * 0.8f
        radius += 0.01f // 气泡缓慢膨胀
        alpha = (alpha - 0.0005f).coerceAtLeast(0.02f)
        if (y < -20f || alpha <= 0.02f) {
            y = height + 20f
            x = Math.random().toFloat() * width
            radius = (5..14).random().toFloat()
            alpha = Math.random().toFloat() * 0.2f + 0.05f
        }
    }
}

/**
 * 多种粒子效果 Canvas
 * @param effectType 0=经典漂浮, 1=星光闪烁, 2=樱花飘落, 3=心形漂浮, 4=气泡上升
 */
@Composable
fun ParticleEffectCanvas(modifier: Modifier = Modifier, effectType: Int = 0) {
    val particles = remember(effectType) {
        when (effectType) {
            1 -> List(50) { StardustParticle() }
            2 -> List(25) { SakuraParticle() }
            3 -> List(20) { HeartParticle() }
            4 -> List(15) { BubbleParticle() }
            else -> List(40) { BaseParticle() }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "tick"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val heartColor = Color(0xFFE91E63)
    val sakuraColor = Color(0xFFF48FB1)

    Canvas(modifier = modifier) {
        tick.hashCode()
        particles.forEach { particle ->
            particle.update(size.width, size.height)
            val color = when (effectType) {
                2 -> sakuraColor.copy(alpha = particle.alpha)
                3 -> heartColor.copy(alpha = particle.alpha)
                else -> primaryColor.copy(alpha = particle.alpha)
            }
            when (effectType) {
                3 -> {
                    // 绘制心形
                    val r = particle.radius
                    val cx = particle.x
                    val cy = particle.y
                    drawCircle(color = color, radius = r * 0.5f, center = Offset(cx - r * 0.3f, cy - r * 0.2f))
                    drawCircle(color = color, radius = r * 0.5f, center = Offset(cx + r * 0.3f, cy - r * 0.2f))
                    drawCircle(color = color, radius = r * 0.35f, center = Offset(cx, cy + r * 0.15f))
                }
                4 -> {
                    // 绘制气泡（空心圆）
                    drawCircle(
                        color = color,
                        radius = particle.radius,
                        center = Offset(particle.x, particle.y),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                    )
                    // 高光
                    drawCircle(
                        color = Color.White.copy(alpha = particle.alpha * 0.5f),
                        radius = particle.radius * 0.2f,
                        center = Offset(particle.x - particle.radius * 0.3f, particle.y - particle.radius * 0.3f)
                    )
                }
                2 -> {
                    // 樱花花瓣（椭圆效果用多个小圆模拟）
                    drawCircle(color = color, radius = particle.radius * 0.6f, center = Offset(particle.x, particle.y))
                    drawCircle(color = color.copy(alpha = particle.alpha * 0.6f), radius = particle.radius * 0.4f, center = Offset(particle.x + particle.radius * 0.3f, particle.y + particle.radius * 0.2f))
                    drawCircle(color = color.copy(alpha = particle.alpha * 0.6f), radius = particle.radius * 0.4f, center = Offset(particle.x - particle.radius * 0.3f, particle.y + particle.radius * 0.2f))
                }
                else -> {
                    drawCircle(color = color, radius = particle.radius, center = Offset(particle.x, particle.y))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val keyboardController = LocalSoftwareKeyboardController.current
    TopAppBar(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { 
            TextField(
                value = query, 
                onValueChange = onQueryChange, 
                placeholder = { Text("搜索聊天记录...") }, 
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp), 
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, disabledContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent), 
                singleLine = true
            ) 
        },
        navigationIcon = { IconButton(onClick = { keyboardController?.hide(); onClose() }, modifier = Modifier.padding(top = 4.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "取消搜索") } },
        actions = { if (query.isNotBlank()) IconButton(onClick = { onQueryChange("") }, modifier = Modifier.padding(top = 4.dp)) { Icon(Icons.Default.Clear, contentDescription = "清除") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    )
}

@Composable
fun MessageBubble(
    message: ChatMessageEntity,
    avatarUrl: String?,
    userAvatarPath: String?,
    bubbleStyle: Int,
    streamerOffsetState: State<Float>,
    fontSize: Float = 16f,
    isFirstInGroup: Boolean,
    showTimestamp: Boolean = false,
    onAvatarDoubleClick: (Boolean) -> Unit,
    onQuoteReply: (ChatMessageEntity) -> Unit = {},
    onDeleteMessage: (ChatMessageEntity) -> Unit = {},
    onToggleFavorite: (ChatMessageEntity) -> Unit = {}
) {
    val processedContent = remember(message.content) { message.content.replace("\\n", "\n").replace(envAwarenessRegex, "") }
    var showActionSheet by remember { mutableStateOf(false) }
    var showQuoteTooltip by remember { mutableStateOf(false) }

    // 长按操作面板
    if (showActionSheet) {
        AlertDialog(
            onDismissRequest = { showActionSheet = false },
            title = { Text("消息操作", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    if (processedContent.isNotBlank()) {
                        ListItem(
                            headlineContent = { Text("复制") },
                            leadingContent = { Icon(Icons.Default.ContentCopy, null) },
                            modifier = Modifier.clickable { /* clipboard */ showActionSheet = false }
                        )
                    }
                    ListItem(
                        headlineContent = { Text("引用回复") },
                        leadingContent = { Icon(Icons.Default.FormatQuote, null) },
                        modifier = Modifier.clickable { onQuoteReply(message); showActionSheet = false }
                    )
                    ListItem(
                        headlineContent = { Text(if (message.isFavorite) "取消收藏" else "收藏") },
                        leadingContent = { Icon(if (message.isFavorite) Icons.Default.Star else Icons.Default.StarOutline, null) },
                        modifier = Modifier.clickable { onToggleFavorite(message); showActionSheet = false }
                    )
                    ListItem(
                        headlineContent = { Text("删除", color = Color.Red) },
                        leadingContent = { Icon(Icons.Default.DeleteOutline, null, tint = Color.Red) },
                        modifier = Modifier.clickable { onDeleteMessage(message); showActionSheet = false }
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showActionSheet = false }) { Text("取消") } }
        )
    }

    if (message.role == "system" || (processedContent.startsWith("【系统提示】") && processedContent.contains("拍了拍"))) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = processedContent.replace("【系统提示】：", "").replace("【系统提示】", ""),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        return
    }

    val isUser = message.role == "user"
    val topPadding = if (isFirstInGroup) 16.dp else 4.dp

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = topPadding)
            .pointerInput(Unit) { detectTapGestures(onLongPress = { showActionSheet = true }) },
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier.size(36.dp).pointerInput(Unit) { detectTapGestures(onDoubleTap = { onAvatarDoubleClick(false) }) }
            ) {
                if (isFirstInGroup) {
                    val avatarModel = remember(avatarUrl) { if (avatarUrl?.startsWith("/") == true) File(avatarUrl) else avatarUrl }
                    AsyncImage(
                        model = avatarModel, contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        val shape = if (isUser) {
            RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = if (isFirstInGroup) 4.dp else 16.dp, bottomEnd = 16.dp)
        } else {
            RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp, topStart = if (isFirstInGroup) 4.dp else 16.dp, bottomStart = 16.dp)
        }

        val surfaceColor = MaterialTheme.colorScheme.surface

        val backgroundModifier = Modifier.drawBehind {
            if (isUser && bubbleStyle > 0) {
                val offset = streamerOffsetState.value
                val colors = when(bubbleStyle) {
                    1 -> listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF), Color(0xFFA1C4FD), Color(0xFFFF9A9E))
                    2 -> listOf(Color(0xFF8A2BE2), Color(0xFF00FFFF), Color(0xFFFF1493), Color(0xFF8A2BE2))
                    3 -> listOf(Color(0xFF2C2C2C), Color(0xFFDAA520), Color(0xFF1A1A1A), Color(0xFF2C2C2C))
                    4 -> listOf(Color(0xFFD8B4FE), Color(0xFFF0ABFC), Color(0xFFFDA4AF), Color(0xFFD8B4FE)) // 薰衣草紫
                    5 -> listOf(Color(0xFF34D399), Color(0xFF6EE7B7), Color(0xFF5EEAD4), Color(0xFF34D399)) // 极光绿
                    else -> listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF), Color(0xFFA1C4FD), Color(0xFFFF9A9E))
                }
                drawRect(Brush.linearGradient(colors, start = Offset(offset, offset), end = Offset(offset + 500f, offset + 500f)))
            } else {
                drawRect(if (isUser) Color(0xFF95EC69) else surfaceColor)
            }
        }

        val stickerMatch = remember(processedContent) { stickerRegex.find(processedContent) }
        val extractedSticker = stickerMatch?.groupValues?.get(1)
        val finalStickerUrl = message.stickerUrl ?: extractedSticker
        val cleanText = remember(processedContent) { processedContent.replace("\\[(.*?)\\]".toRegex(), "").replace(stickerRegex, "").trim() }
        val isOnlySticker = finalStickerUrl != null && cleanText.isBlank()

        if (isOnlySticker) {
            Box(modifier = Modifier.sizeIn(maxWidth = 110.dp, maxHeight = 110.dp).clip(RoundedCornerShape(8.dp))) {
                val stickerModel = remember(finalStickerUrl) { if (finalStickerUrl?.startsWith("/") == true) File(finalStickerUrl) else finalStickerUrl }
                AsyncImage(model = stickerModel, contentDescription = "表情包", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        } else {
            Box(modifier = Modifier.widthIn(max = 280.dp).shadow(0.5.dp, shape).clip(shape).then(backgroundModifier)) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    // 引用消息预览
                    if (message.replyToContent != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.width(3.dp).height(28.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                                Spacer(Modifier.width(8.dp))
                                Text(message.replyToContent!!.take(50), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    // 图片消息
                    if (message.imageUrl != null) {
                        Box(modifier = Modifier.sizeIn(maxWidth = 200.dp, maxHeight = 200.dp).clip(RoundedCornerShape(8.dp)).padding(bottom = if (cleanText.isNotBlank()) 6.dp else 0.dp)) {
                            val imgModel = remember(message.imageUrl) { if (message.imageUrl!!.startsWith("/")) File(message.imageUrl!!) else message.imageUrl }
                            AsyncImage(model = imgModel, contentDescription = "图片", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    if (cleanText.isNotBlank()) {
                        Text(
                            text = cleanText,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.4f).sp),
                            color = if (isUser && bubbleStyle > 0) {
                                when (bubbleStyle) {
                                    3 -> Color(0xFFFFD700)
                                    2, 4 -> Color.White
                                    else -> Color.DarkGray
                                }
                            } else Color.Unspecified
                        )
                    }
                    if (finalStickerUrl != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.sizeIn(maxWidth = 110.dp, maxHeight = 110.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.1f))) {
                            val stickerModel = remember(finalStickerUrl) { if (finalStickerUrl?.startsWith("/") == true) File(finalStickerUrl) else finalStickerUrl }
                            AsyncImage(model = stickerModel, contentDescription = "表情包", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                    }
                    // VIP 语音回复播放按钮
                    if (!isUser && message.audioUrl != null) {
                        var isPlaying by remember { mutableStateOf(false) }
                        var player by remember { mutableStateOf<MediaPlayer?>(null) }
                        DisposableEffect(Unit) {
                            onDispose { player?.release(); player = null }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .clickable {
                                    if (isPlaying) {
                                        player?.stop(); player?.release(); player = null
                                        isPlaying = false
                                    } else {
                                        try {
                                            player?.release()
                                            player = MediaPlayer().apply {
                                                setDataSource(message.audioUrl)
                                                prepare(); start()
                                                setOnCompletionListener { it.release(); player = null; isPlaying = false }
                                            }
                                            isPlaying = true
                                        } catch (_: Exception) { isPlaying = false }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "暂停" else "播放语音",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                if (isPlaying) "播放中..." else "语音",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(4.dp))
                    .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onAvatarDoubleClick(true) }) },
                contentAlignment = Alignment.Center
            ) {
                if (isFirstInGroup) {
                    if (userAvatarPath != null) {
                        val avatarModel = remember(userAvatarPath) { if (userAvatarPath.startsWith("/") == true) File(userAvatarPath) else userAvatarPath }
                        AsyncImage(model = avatarModel, contentDescription = "User Avatar", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            Text("我", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
    // 消息时间戳
    if (showTimestamp) {
        val isUser = message.role == "user"
        val timeText = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(message.timestamp))
        Box(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
            val indent = if (isUser) 0.dp else 44.dp
            Text(
                timeText,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = indent, end = if (isUser) 44.dp else 0.dp)
            )
        }
    }
}

@Composable
fun ChatInput(
    onSendMessage: (String) -> Unit,
    isLoading: Boolean,
    showTools: Boolean,
    onToggleTools: () -> Unit,
    onVoiceCall: () -> Unit,
    quotedMessage: ChatMessageEntity? = null,
    onCancelQuote: () -> Unit = {},
    onImagePick: () -> Unit = {}
) {
    var text by remember { mutableStateOf("") }
    var isVoiceMode by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            .navigationBarsPadding()
            .imePadding()
    ) {
        // 引用回复预览栏
        if (quotedMessage != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.FormatQuote, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    quotedMessage.content.replace(envAwarenessRegex, "").take(40).ifBlank { "[表情包]" },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCancelQuote, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(14.dp))
                }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Voice mode toggle / Long press recording
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isRecording) Color(0xFFE53935).copy(alpha = 0.15f)
                        else Color.Transparent
                    ),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { isVoiceMode = !isVoiceMode },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        if (isVoiceMode) Icons.Default.Keyboard else Icons.Default.MicNone,
                        contentDescription = null,
                        tint = if (isRecording) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isVoiceMode) {
                // Voice recording button
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isRecording = true
                                    tryAwaitRelease()
                                    isRecording = false
                                }
                            )
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isRecording) Color(0xFFE53935).copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = if (isRecording) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.3f)) else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isRecording) {
                            // 音量波形动画
                            val waveInfinite = rememberInfiniteTransition(label = "wave")
                            repeat(5) { i ->
                                val amp by waveInfinite.animateFloat(
                                    initialValue = 0.3f, targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        tween(400 + i * 100, easing = FastOutSlowInEasing),
                                        RepeatMode.Reverse
                                    ), label = "wave$i"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((16 * amp).dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFFE53935))
                                )
                                if (i < 4) Spacer(Modifier.width(3.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("松开发送", color = Color(0xFFE53935), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        } else {
                            Text("按住说话", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    placeholder = { Text("输入消息...") },
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent
                    )
                )
            }

            if (text.isNotBlank()) {
                val sendScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow),
                    label = "sendScale"
                )
                IconButton(
                    onClick = { onSendMessage(text); text = "" },
                    enabled = !isLoading,
                    modifier = Modifier.scale(sendScale),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                }
            } else {
                IconButton(onClick = onToggleTools) {
                    Icon(
                        if (showTools) Icons.Default.Close else Icons.Default.AddCircleOutline,
                        contentDescription = "更多工具",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showTools,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ToolsPanel(
                onEmojiSelected = { emoji -> text += emoji },
                onVoiceCall = onVoiceCall,
                onImagePick = onImagePick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChatInfoDialog(
    character: com.example.ALin.data.db.CharacterEntity,
    onDismiss: () -> Unit,
    onClearHistory: () -> Unit,
    onUpdateSettings: (Int, Boolean, String?, Float, Boolean) -> Unit,
    onUpdateCoreMemory: (String) -> Unit,
    onSummarizeCoreMemory: () -> Unit,
    isSummarizing: Boolean,
    onSearchOpen: () -> Unit,
    onUpdateVoiceStyle: (String) -> Unit = {},
    isVip: Boolean = false,
    onToggleVoiceReply: (Boolean) -> Unit = {},
    onExportChat: () -> Unit = {},
    onToggleTimestamp: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var coreMemoryText by remember(character.coreMemory) { mutableStateOf(character.coreMemory) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                val localPath = com.example.ALin.utils.ImageUtils.saveImageToInternalStorage(context, uri)
                onUpdateSettings(character.contextLimit, character.enableLongContext, localPath, character.chatBackgroundOpacity, character.isMuted)
            } catch (e: Exception) {}
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = { Text("聊天信息", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 8.dp)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.padding(top = 4.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 40.dp)
            ) {
                // Character Header
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            val avatarModel = remember(character.avatarUrl) {
                                if (character.avatarUrl?.startsWith("/") == true) File(character.avatarUrl) else character.avatarUrl
                            }
                            AsyncImage(
                                model = avatarModel,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(character.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                                Spacer(modifier = Modifier.height(4.dp))
                                val affinityLevel = com.example.ALin.utils.AffinityUtils.getLevel(character.affinity)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(affinityLevel.icon, fontSize = 12.sp)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${affinityLevel.name} (好感度: ${character.affinity})",
                                        fontSize = 12.sp,
                                        color = affinityLevel.color,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Core Memory
                item {
                    SectionHeader("核心记忆 (关键人设与重要事件)")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp)
                    ) {
                        OutlinedTextField(
                            value = coreMemoryText,
                            onValueChange = { coreMemoryText = it; onUpdateCoreMemory(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp, max = 200.dp),
                            placeholder = { Text("记录重要的约定、用户的喜好、关键剧情等...", fontSize = 14.sp) },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onSummarizeCoreMemory,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isSummarizing,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            if (isSummarizing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("正在同步上下文记忆...")
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("自动获取核心记忆")
                            }
                        }
                    }
                }

                // AI Settings
                item {
                    SectionHeader("AI 交互设定")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("上下文连贯", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = character.enableLongContext,
                                onCheckedChange = { onUpdateSettings(character.contextLimit, it, character.chatBackgroundUrl, character.chatBackgroundOpacity, character.isMuted) },
                                modifier = Modifier.scale(0.8f)
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("上下文记忆上限", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    if (character.contextLimit >= 100) "不限" else "${character.contextLimit} 条",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = character.contextLimit.toFloat(),
                                onValueChange = { val newLimit = if (it >= 99f) 100 else it.toInt(); onUpdateSettings(newLimit, character.enableLongContext, character.chatBackgroundUrl, character.chatBackgroundOpacity, character.isMuted) },
                                valueRange = 5f..100f,
                                steps = 19
                            )
                        }
                    }
                }

                // Style Settings
                item {
                    SectionHeader("语音风格设定")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp)
                    ) {
                        var voiceStyleText by remember(character.voiceStyle) { mutableStateOf(character.voiceStyle) }
                        Text("系统会自动在文本开头添加风格标签，如：(温柔)你好呀~", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = voiceStyleText,
                            onValueChange = { voiceStyleText = it; onUpdateVoiceStyle(it) },
                            placeholder = { Text("如：温柔、磁性、粤语...", fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val presetStyles = listOf("温柔", "高冷", "活泼", "磁性", "甜美", "沙哑", "东北话", "四川话", "粤语", "开心", "悲伤", "慵懒")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetStyles.forEach { style ->
                                val selected = voiceStyleText == style
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.clickable {
                                        val nextStyle = if (selected) "" else style
                                        voiceStyleText = nextStyle
                                        onUpdateVoiceStyle(nextStyle)
                                    }
                                ) {
                                    Text(
                                        style,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontSize = 12.sp,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Personalized
                item {
                    SectionHeader("界面展示设定")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("设置当前聊天背景", style = MaterialTheme.typography.bodyLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (character.chatBackgroundUrl != null) {
                                    Text("已设置", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 4.dp))
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                        if (character.chatBackgroundUrl != null) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("背景透明度", style = MaterialTheme.typography.bodyLarge)
                                    Text("${(character.chatBackgroundOpacity * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = character.chatBackgroundOpacity,
                                    onValueChange = { onUpdateSettings(character.contextLimit, character.enableLongContext, character.chatBackgroundUrl, it, character.isMuted) },
                                    valueRange = 0.1f..1f
                                )
                            }
                            TextButton(
                                onClick = { onUpdateSettings(character.contextLimit, character.enableLongContext, null, 1f, character.isMuted) },
                                modifier = Modifier.align(Alignment.End),
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("移除背景")
                            }
                        }
                    }
                }

                // Voice Reply
                item {
                    SectionHeader("AI 语音回复")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("语音回复", style = MaterialTheme.typography.bodyLarge)
                                    if (!isVip) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFFF9800).copy(alpha = 0.15f)) {
                                            Text("VIP", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text("AI 回复时自动生成语音消息", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = character.enableVoiceReply,
                                onCheckedChange = { enabled -> if (isVip) onToggleVoiceReply(enabled) },
                                modifier = Modifier.scale(0.8f),
                                enabled = isVip
                            )
                        }
                        if (!isVip) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("语音回复为 VIP 专属功能，请先开通会员", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF9800))
                        }
                    }
                }

                // More Settings
                item {
                    SectionHeader("更多操作")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("显示消息时间", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = character.showTimestamp, onCheckedChange = { onToggleTimestamp(it) }, modifier = Modifier.scale(0.8f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("查找聊天记录", Icons.Default.Search) { onSearchOpen() }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("消息免打扰", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = character.isMuted, onCheckedChange = { onUpdateSettings(character.contextLimit, character.enableLongContext, character.chatBackgroundUrl, character.chatBackgroundOpacity, it) }, modifier = Modifier.scale(0.8f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("导出聊天记录", Icons.Default.IosShare) { onExportChat() }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("重置角色设定", Icons.Default.Refresh) {
                            onUpdateSettings(20, true, null, 1f, false)
                            onToggleTimestamp(false)
                            onUpdateVoiceStyle("")
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("清空聊天记录", Icons.Default.DeleteOutline, isRed = true) { onClearHistory() }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )
}

@Composable
fun MenuItem(label: String, icon: ImageVector, isRed: Boolean = false, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (isRed) Color.Red.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = if (isRed) Color.Red.copy(alpha = 0.7f) else Color.Unspecified)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun ToolsPanel(
    onEmojiSelected: (String) -> Unit = {},
    onVoiceCall: () -> Unit = {},
    onImagePick: () -> Unit = {}
) {
    var showEmojiPanel by remember { mutableStateOf(false) }

    // 最近使用的表情
    val recentEmojis = remember { mutableStateListOf("😊", "❤️", "😂", "👍", "😭", "🥰") }

    val emojis = remember {
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🥲", "☺️", "😊", "😇", "🙂", "🙃", "😉",
            "😌", "😍", "🥰", "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓",
            "😎", "🥸", "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", "😖", "😫",
            "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰",
            "😥", "😓", "🤗", "🤔", "🤭", "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄", "😯", "😦", "😧",
            "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉",
            "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "💪",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔", "💕", "💞", "💓", "💗", "💖"
        )
    }
    val gestures = remember {
        listOf(
            "😀", "😊", "😂", "🤣", "😍", "🥰", "😘", "😋", "🤗", "🤔", "😏", "😎",
            "🥺", "😢", "😭", "😤", "😡", "🤯", "😱", "😴", "🤮", "🤧", "🤠", "🥳"
        )
    }
    val hearts = remember {
        listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔", "💕", "💞",
            "💓", "💗", "💖", "💘", "💝", "💟", "♥️", "❣️", "💌", "🫶", "💏", "💑"
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=最近, 1=表情, 2=手势, 3=爱心

    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))) {
        // Emoji grid
        if (showEmojiPanel) {
            // Tab 行
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("最近", "表情", "手势", "爱心").forEachIndexed { index, tab ->
                    Text(
                        tab,
                        fontSize = 12.sp,
                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { selectedTab = index }.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

            val displayEmojis = when (selectedTab) {
                0 -> if (recentEmojis.isNotEmpty()) recentEmojis.toList() else emojis.take(24)
                1 -> emojis
                2 -> gestures
                3 -> hearts
                else -> emojis
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier.height(180.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(displayEmojis) { emoji ->
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            onEmojiSelected(emoji)
                            // 添加到最近使用（去重并保持最多16个）
                            recentEmojis.remove(emoji)
                            recentEmojis.add(0, emoji)
                            if (recentEmojis.size > 16) recentEmojis.removeRange(16, recentEmojis.size)
                        },
                        contentAlignment = Alignment.Center
                    ) { Text(text = emoji, fontSize = 22.sp) }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
        }

        // Tool grid
        val tools = listOf(
            ToolItemData(Icons.Default.SentimentSatisfiedAlt, "表情包", onClick = { showEmojiPanel = !showEmojiPanel }),
            ToolItemData(Icons.Default.Call, stringResource(R.string.tool_voice_call), onClick = onVoiceCall),
            ToolItemData(Icons.Default.Image, stringResource(R.string.tool_album), onClick = onImagePick),
            ToolItemData(Icons.Default.Description, stringResource(R.string.tool_file)),
            ToolItemData(Icons.Default.Star, stringResource(R.string.tool_favorites)),
            ToolItemData(Icons.Default.Public, stringResource(R.string.tool_web_search)),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.height(130.dp).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(tools) { tool -> ToolItem(tool) }
        }
    }
}

data class ToolItemData(val icon: ImageVector, val label: String, val onClick: () -> Unit = {})

@Composable
fun ToolItem(tool: ToolItemData) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { tool.onClick() }) {
        Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            Icon(imageVector = tool.icon, contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = tool.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}