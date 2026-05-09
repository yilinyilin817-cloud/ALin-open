package com.example.ALin.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.media.MediaPlayer
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.VoiceCallViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCallScreen(
    characterId: Long,
    repository: AlinRepository,
    mainViewModel: MainViewModel,
    viewModel: VoiceCallViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val callState by viewModel.callState.collectAsState()
    val subtitle by viewModel.currentSubtitle.collectAsState()
    val callHistory by viewModel.callHistory.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()

    var character by remember { mutableStateOf<CharacterEntity?>(null) }
    var hasPermission by remember { mutableStateOf(false) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val scope = rememberCoroutineScope()

    // Call duration timer
    var callStartTime by remember { mutableStateOf(0L) }
    var callDuration by remember { mutableStateOf(0L) }
    LaunchedEffect(callState) {
        if (callState == VoiceCallViewModel.CallState.LISTENING && callStartTime == 0L) {
            callStartTime = System.currentTimeMillis()
        }
        if (callState == VoiceCallViewModel.CallState.IDLE) {
            callStartTime = 0L
            callDuration = 0L
        }
    }
    LaunchedEffect(callStartTime) {
        if (callStartTime > 0) {
            while (true) {
                callDuration = System.currentTimeMillis() - callStartTime
                delay(1000)
            }
        }
    }
    val durationText = remember(callDuration) {
        val totalSec = (callDuration / 1000).toInt()
        val min = totalSec / 60
        val sec = totalSec % 60
        "%02d:%02d".format(min, sec)
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasPermission = granted }
    )

    LaunchedEffect(characterId) {
        viewModel.setCharacter(characterId)
        character = repository.getCharacterById(characterId)
        hasPermission = true
    }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.destroy()
            mediaPlayer?.release()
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
                    if (viewModel.callState.value == VoiceCallViewModel.CallState.LISTENING) {
                        scope.launch { delay(500); startListening() }
                    }
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        viewModel.onRecognized(text)
                    } else {
                        if (viewModel.callState.value == VoiceCallViewModel.CallState.LISTENING) {
                            scope.launch { delay(300); startListening() }
                        }
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    viewModel.onPartialResult(matches?.firstOrNull() ?: "")
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.CHINESE.toString())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() { speechRecognizer?.stopListening() }

    fun playTtsAudio(text: String) {
        if (isMuted) { viewModel.onSpeechFinished(); return }
        scope.launch {
            val file = repository.generateSpeech(text)
            if (file != null && file.exists()) {
                try {
                    mediaPlayer?.release()
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        prepare(); start()
                        setOnCompletionListener { it.release(); file.delete(); viewModel.onSpeechFinished() }
                    }
                } catch (e: Exception) { file.delete(); viewModel.onSpeechFinished() }
            } else { viewModel.onSpeechFinished() }
        }
    }

    LaunchedEffect(callState) {
        when (callState) {
            VoiceCallViewModel.CallState.THINKING -> {
                var attempts = 0
                while (attempts < 100) {
                    delay(500)
                    val messages = repository.getMessages(characterId).first()
                    val lastAssistant = messages.lastOrNull { it.role == "assistant" }
                    if (lastAssistant != null && lastAssistant.content.isNotBlank()) {
                        viewModel.onAiResponse(lastAssistant.content)
                        playTtsAudio(lastAssistant.content)
                        break
                    }
                    attempts++
                }
                if (attempts >= 100) viewModel.onSpeechFinished()
            }
            VoiceCallViewModel.CallState.LISTENING -> { if (hasPermission) startListening() }
            else -> {}
        }
    }

    LaunchedEffect(Unit) { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }

    val bgPath = character?.chatBackgroundUrl ?: mainViewModel.chatBackgroundPath.value

    // Animations
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )
    val rmsScale by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rms"
    )

    val statusColor = when (callState) {
        VoiceCallViewModel.CallState.IDLE -> Color(0xFF78909C)
        VoiceCallViewModel.CallState.LISTENING -> Color(0xFF42A5F5)
        VoiceCallViewModel.CallState.THINKING -> Color(0xFFFFCA28)
        VoiceCallViewModel.CallState.SPEAKING -> Color(0xFF66BB6A)
    }

    val statusText = when (callState) {
        VoiceCallViewModel.CallState.IDLE -> "准备就绪"
        VoiceCallViewModel.CallState.LISTENING -> "聆听中..."
        VoiceCallViewModel.CallState.THINKING -> "思考中..."
        VoiceCallViewModel.CallState.SPEAKING -> "说话中..."
    }

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0D1B2A),
                            Color(0xFF1B2838),
                            Color(0xFF0D2137),
                            Color(0xFF0A1628)
                        )
                    )
                )
        ) {
            // Background image
            if (bgPath != null) {
                val bgModel = remember(bgPath) { if (bgPath.startsWith("/")) File(bgPath) else bgPath }
                AsyncImage(
                    model = bgModel, contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop, alpha = 0.12f
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
            }

            // Ambient glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (callState != VoiceCallViewModel.CallState.IDLE) {
                    drawCircle(
                        color = statusColor.copy(alpha = 0.06f),
                        radius = size.minDimension * 0.6f,
                        center = center.copy(y = center.y * 0.5f)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    IconButton(onClick = {
                        stopListening(); viewModel.endCall(); onBack()
                    }, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = character?.name ?: "语音通话",
                            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                        if (callStartTime > 0) {
                            Text(
                                text = durationText,
                                color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Character avatar with effects
                Box(contentAlignment = Alignment.Center) {
                    if (callState != VoiceCallViewModel.CallState.IDLE) {
                        Box(
                            modifier = Modifier
                                .size(148.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = pulseAlpha * 0.5f))
                        )
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(1f + (pulseScale - 1f) * 0.5f)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = pulseAlpha * 0.3f))
                        )
                    }

                    if (callState == VoiceCallViewModel.CallState.SPEAKING) {
                        Canvas(modifier = Modifier.size(170.dp)) {
                            for (i in 0..4) {
                                val radius = 65.dp.toPx() + i * 12.dp.toPx()
                                val alpha = (0.25f - i * 0.05f).coerceAtLeast(0.03f)
                                drawCircle(
                                    color = statusColor.copy(alpha = alpha),
                                    radius = radius + (waveOffset / 360f * 8.dp.toPx()),
                                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    if (callState == VoiceCallViewModel.CallState.LISTENING) {
                        Canvas(modifier = Modifier.size(140.dp)) {
                            for (i in 0..2) {
                                val baseRadius = 70.dp.toPx() + i * 8.dp.toPx()
                                val alpha = (0.15f - i * 0.04f).coerceAtLeast(0.03f)
                                drawCircle(
                                    color = statusColor.copy(alpha = alpha * rmsScale),
                                    radius = baseRadius * (0.9f + 0.1f * rmsScale),
                                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.size(110.dp),
                        shape = CircleShape,
                        color = Color(0xFF2A2A4A),
                        shadowElevation = if (callState != VoiceCallViewModel.CallState.IDLE) 16.dp else 6.dp
                    ) {
                        if (character?.avatarUrl != null) {
                            val avModel = remember(character!!.avatarUrl) {
                                val url = character!!.avatarUrl!!
                                if (url.startsWith("/")) File(url) else url
                            }
                            AsyncImage(
                                model = avModel, contentDescription = character?.name,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    character?.name?.take(1) ?: "?",
                                    color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Status indicator
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = statusText, color = statusColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Subtitle area
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (subtitle.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = subtitle, color = Color.White, fontSize = 16.sp,
                                    lineHeight = 24.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                                )
                            }
                        }

                        val recentMessages = callHistory.takeLast(3)
                        recentMessages.forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (msg.role == "user") Color(0xFF42A5F5).copy(alpha = 0.12f)
                                        else Color.White.copy(alpha = 0.06f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (msg.role == "user") Icons.Default.Person else Icons.Default.SmartToy,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.4f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = msg.content.take(60) + if (msg.content.length > 60) "..." else "",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 13.sp, maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(54.dp).clickable { viewModel.toggleMute() },
                            shape = CircleShape,
                            color = if (isMuted) Color(0xFFE53935).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f),
                            shadowElevation = if (isMuted) 4.dp else 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = "静音",
                                    tint = if (isMuted) Color(0xFFEF5350) else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("静音", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    }

                    // Main call button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val buttonGradient = when (callState) {
                            VoiceCallViewModel.CallState.IDLE -> Brush.linearGradient(listOf(Color(0xFF42A5F5), Color(0xFF1976D2)))
                            VoiceCallViewModel.CallState.LISTENING -> Brush.linearGradient(listOf(Color(0xFFEF5350), Color(0xFFD32F2F)))
                            VoiceCallViewModel.CallState.THINKING -> Brush.linearGradient(listOf(Color(0xFFFFCA28), Color(0xFFFFB300)))
                            VoiceCallViewModel.CallState.SPEAKING -> Brush.linearGradient(listOf(Color(0xFF66BB6A), Color(0xFF43A047)))
                        }

                        Surface(
                            modifier = Modifier.size(74.dp).clickable {
                                when (callState) {
                                    VoiceCallViewModel.CallState.IDLE -> startListening()
                                    VoiceCallViewModel.CallState.LISTENING -> { stopListening(); viewModel.endCall() }
                                    else -> {}
                                }
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            shadowElevation = 12.dp
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(buttonGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    when (callState) {
                                        VoiceCallViewModel.CallState.IDLE -> Icons.Default.Phone
                                        else -> Icons.Default.CallEnd
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            when (callState) {
                                VoiceCallViewModel.CallState.IDLE -> "开始通话"
                                VoiceCallViewModel.CallState.LISTENING -> "结束通话"
                                else -> "请稍候"
                            },
                            color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp
                        )
                    }

                    // Speaker button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Speaker, contentDescription = "扬声器", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("扬声器", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
