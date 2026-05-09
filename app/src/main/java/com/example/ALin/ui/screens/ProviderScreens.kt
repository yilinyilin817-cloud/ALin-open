package com.example.ALin.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ALin.R
import com.example.ALin.data.db.AIModelEntity
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.ProviderEntity
import com.example.ALin.ui.components.ExpandableSettingCard
import com.example.ALin.ui.components.SettingItem
import com.example.ALin.ui.viewmodels.CharacterViewModel
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.ProviderViewModel
import com.example.ALin.utils.ImageUtils
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderListScreen(
    mainViewModel: MainViewModel,
    viewModel: ProviderViewModel,
    characterViewModel: CharacterViewModel,
    ttsProviderViewModel: com.example.ALin.ui.viewmodels.TtsProviderViewModel,
    onAddProvider: () -> Unit,
    onEditProvider: (ProviderEntity) -> Unit,
    onManageCharacters: () -> Unit,
    onMenuClick: () -> Unit
) {
    val providers by viewModel.allProviders.collectAsState()
    val characters by characterViewModel.allCharacters.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var expandedSection by remember { mutableStateOf<String?>(null) }
    var showCharacterDialog by remember { mutableStateOf<CharacterEntity?>(null) }
    var isAddingCharacter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is ProviderViewModel.UiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.nav_settings), // 设置
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.desc_menu))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

                // LLM Models Section
                item {
                    val isExpanded = expandedSection == "llm"
                    val provider = providers.firstOrNull()
                    ExpandableSettingCard(
                        icon = Icons.Default.ChatBubbleOutline,
                        title = stringResource(R.string.label_llm_model),
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "llm" }
                    ) {
                        LlmProviderDetail(
                            provider = provider,
                            models = if (provider != null) {
                                viewModel.getModelsByProvider(provider.id).collectAsState(initial = emptyList<AIModelEntity>()).value
                            } else emptyList(),
                            onUpdate = { viewModel.saveProvider(it) },
                            onSync = { viewModel.syncModels(it) },
                            onTest = { viewModel.testProvider(it) },
                            onAdd = onAddProvider
                        )
                    }
                }

                // AI Character Management Section
                item {
                    val isExpanded = expandedSection == "characters"
                    ExpandableSettingCard(
                        icon = Icons.Default.AccountCircle,
                        title = "AI 角色管理",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "characters" }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("预置角色：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            // Default assistant
                            val assistant = characters.find { it.id == 1L }
                            if (assistant != null) {
                                CharacterRow(
                                    assistant,
                                    onEdit = { showCharacterDialog = assistant },
                                    onDelete = {},
                                    onSelect = { characterViewModel.selectCharacter(assistant) }
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("我的自定义角色：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            characters.filter { it.id != 1L }.forEach { char ->
                                CharacterRow(
                                    char,
                                    onEdit = { showCharacterDialog = char },
                                    onDelete = { characterViewModel.deleteCharacter(char) },
                                    onSelect = { characterViewModel.selectCharacter(char) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            OutlinedButton(
                                onClick = { isAddingCharacter = true },
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Default.Add, null)
                                Text(" 新增 AI 角色")
                            }
                        }
                    }
                }

                // Companion Behavior Section
                item {
                    val isExpanded = expandedSection == "behavior"
                    val assistant = characters.find { it.id == 1L }

                    ExpandableSettingCard(
                        icon = Icons.Default.Favorite,
                        title = "伴侣行为设置",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "behavior" }
                    ) {
                        if (assistant != null) {
                            CompanionBehaviorSettings(
                                character = assistant,
                                onUpdate = { characterViewModel.saveCharacter(it) }
                            )
                        } else {
                            Box(Modifier.padding(16.dp)) { Text("未找到默认助手", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }

                // TTS 语音服务配置
                item {
                    val isExpanded = expandedSection == "tts"
                    ExpandableSettingCard(
                        icon = Icons.Default.RecordVoiceOver,
                        title = "语音服务配置",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "tts" }
                    ) {
                        TtsProviderSettings(
                            viewModel = ttsProviderViewModel
                        )
                    }
                }

                item { SettingItem(Icons.Default.Visibility, "视觉与表情包识别服务") }

                // 界面显示个性化 Section
                item {
                    val isExpanded = expandedSection == "personalization"
                    ExpandableSettingCard(
                        icon = Icons.Default.Palette,
                        title = "界面显示个性化",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "personalization" }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            // 消息字体大小
                            var fSize by remember { mutableFloatStateOf(mainViewModel.fontSize.value) }
                            Column {
                                Text("聊天消息字体大小: ${fSize.toInt()}sp", style = MaterialTheme.typography.bodyMedium)
                                Slider(
                                    value = fSize,
                                    onValueChange = { fSize = it },
                                    onValueChangeFinished = { mainViewModel.setFontSize(fSize) },
                                    valueRange = 12f..24f,
                                    steps = 11
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            // 增加透明度设置 Slider
                            var transparency by remember { mutableFloatStateOf(mainViewModel.chatBackgroundOpacity.value) }
                            Column {
                                Text("全局聊天背景透明度: ${(transparency * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                                Slider(
                                    value = transparency,
                                    onValueChange = { transparency = it },
                                    onValueChangeFinished = {
                                        mainViewModel.setChatBackgroundOpacity(transparency)
                                    },
                                    valueRange = 0.1f..1f,
                                    steps = 19
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            // 使用重用的 ImageSettingRow 组件处理图片选择，存入持久化 Path
                            ImageSettingRow(
                                title = "自定义用户头像",
                                subtitle = "修改你在应用中显示的头像",
                                icon = Icons.Default.Face,
                                currentImagePath = mainViewModel.userAvatarPath.value,
                                onImagePicked = { path -> mainViewModel.setUserAvatar(path) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ImageSettingRow(
                                title = "全局聊天背景",
                                subtitle = "为聊天界面设置专属背景图(角色无特定背景时生效)",
                                icon = Icons.Default.Wallpaper,
                                currentImagePath = mainViewModel.chatBackgroundPath.value,
                                onImagePicked = { path -> mainViewModel.setChatBackground(path) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ImageSettingRow(
                                title = "朋友圈背景",
                                subtitle = "设置你的专属朋友圈封面",
                                icon = Icons.Default.Image,
                                currentImagePath = mainViewModel.momentsBackgroundPath.value,
                                onImagePicked = { path -> mainViewModel.setMomentsBackground(path) }
                            )
            }
        }

        if (isAddingCharacter) {
            AddEditCharacterDialog(
                character = null,
                onDismiss = { isAddingCharacter = false },
                onSave = { characterViewModel.saveCharacter(it); isAddingCharacter = false }
            )
        }

        if (showCharacterDialog != null) {
            AddEditCharacterDialog(
                character = showCharacterDialog,
                onDismiss = { showCharacterDialog = null },
                onSave = { characterViewModel.saveCharacter(it); showCharacterDialog = null }
            )
        }
    }
}

// 通用的图片设置组件，支持拷贝至沙盒以解决权限丢失问题
@Composable
fun ImageSettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    currentImagePath: String?, // 接收本地沙盒绝对路径
    context: Context = LocalContext.current,
    onImagePicked: (String?) -> Unit
) {
    // 准备图片选择器
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                // 保存到应用内部存储并获取路径，防止重启后 Uri 失效
                val localPath = ImageUtils.saveImageToInternalStorage(context, uri)
                onImagePicked(localPath)
            }
        }
    )

    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            if (currentImagePath != null) {
                // 显示图片预览 (Coil 支持直接加载 String 路径)
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(currentImagePath)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(icon, contentDescription = null)
            }
        },
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable {
            // 触发系统图片选择器，仅限图片
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProviderScreen(
    viewModel: ProviderViewModel,
    provider: ProviderEntity?,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(provider?.name ?: "") }
    var baseUrl by remember { mutableStateOf(provider?.baseUrl ?: "") }
    var apiKey by remember { mutableStateOf(provider?.apiKey ?: "") }
    var isActive by remember { mutableStateOf(provider?.isActive ?: true) }
    var autoSync by remember { mutableStateOf(provider?.autoSync ?: true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (provider == null) "添加服务商" else "编辑服务商") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("名称 (例如: DeepSeek, OpenAI)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("https://api.example.com/v1") }
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { isActive = !isActive }
            ) {
                Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                Text("启用此服务商")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { autoSync = !autoSync }
            ) {
                Checkbox(checked = autoSync, onCheckedChange = { autoSync = it })
                Text("自动同步模型列表")
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val newProvider = provider?.copy(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        isActive = isActive,
                        autoSync = autoSync
                    ) ?: ProviderEntity(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        isActive = isActive,
                        autoSync = autoSync
                    )
                    viewModel.saveProvider(newProvider)
                    onSave()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && baseUrl.isNotBlank() && apiKey.isNotBlank()
            ) {
                Text("保存")
            }
        }
    }
}

@Composable
fun TtsProviderSettings(
    viewModel: com.example.ALin.ui.viewmodels.TtsProviderViewModel
) {
    val providers by viewModel.allTtsProviders.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<com.example.ALin.data.db.TtsProviderEntity?>(null) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        providers.forEach { provider ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (provider.isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                provider.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                "模型: ${provider.modelId} | 声音: ${provider.voiceId}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "URL: ${provider.baseUrl}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Row {
                            IconButton(onClick = { editingProvider = provider }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Edit, "编辑", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.deleteTtsProvider(provider) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Delete, "删除", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Test button
        if (providers.any { it.isActive }) {
            val activeProvider = providers.firstOrNull { it.isActive }
            Button(
                onClick = {
                    if (activeProvider != null) {
                        viewModel.testTts(activeProvider) { success, msg ->
                            testResult = Pair(success, msg)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Default.VolumeUp, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("试听语音")
            }
        }

        testResult?.let { (success, msg) ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (success) Color(0xFF4CAF50).copy(alpha = 0.1f) else Color(0xFFE53935).copy(alpha = 0.1f)
            ) {
                Text(
                    msg,
                    modifier = Modifier.padding(12.dp),
                    color = if (success) Color(0xFF4CAF50) else Color(0xFFE53935),
                    fontSize = 13.sp
                )
            }
        }

        OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("添加 TTS 服务商")
        }
    }

    if (showAddDialog || editingProvider != null) {
        TtsProviderEditDialog(
            provider = editingProvider,
            viewModel = viewModel,
            onDismiss = { showAddDialog = false; editingProvider = null },
            onSave = { provider ->
                viewModel.saveTtsProvider(provider)
                showAddDialog = false
                editingProvider = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsProviderEditDialog(
    provider: com.example.ALin.data.db.TtsProviderEntity?,
    viewModel: com.example.ALin.ui.viewmodels.TtsProviderViewModel,
    onDismiss: () -> Unit,
    onSave: (com.example.ALin.data.db.TtsProviderEntity) -> Unit
) {
    var name by remember { mutableStateOf(provider?.name ?: "OpenAI TTS") }
    var baseUrl by remember { mutableStateOf(provider?.baseUrl ?: "https://api.openai.com/v1/") }
    var apiKey by remember { mutableStateOf(provider?.apiKey ?: "") }
    var modelId by remember { mutableStateOf(provider?.modelId ?: "tts-1") }
    var voiceId by remember { mutableStateOf(provider?.voiceId ?: "alloy") }
    var speed by remember { mutableFloatStateOf(provider?.speed?.toFloat() ?: 1.0f) }
    var isActive by remember { mutableStateOf(provider?.isActive ?: true) }
    var voiceExpanded by remember { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    val syncStatus by viewModel.syncStatus.collectAsState()
    val availableVoices = if (provider != null) viewModel.getAvailableVoices(provider) else emptyList()
    val availableModels = if (provider != null) viewModel.getAvailableModels(provider) else emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (provider == null) "添加 TTS 服务商" else "编辑 TTS 服务商", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    placeholder = { Text("OpenAI TTS / Azure TTS") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("API URL") },
                    placeholder = { Text("https://api.openai.com/v1/") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                // Model selector with dropdown
                if (provider != null && availableModels.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = modelExpanded,
                        onExpandedChange = { modelExpanded = !modelExpanded }
                    ) {
                        OutlinedTextField(
                            value = availableModels.find { it.first == modelId }?.second ?: modelId,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("模型 ID") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = modelExpanded,
                            onDismissRequest = { modelExpanded = false }
                        ) {
                            availableModels.forEach { (id, modelName) ->
                                DropdownMenuItem(
                                    text = { Text(modelName) },
                                    onClick = { modelId = id; modelExpanded = false }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = modelId,
                        onValueChange = { modelId = it },
                        label = { Text("模型 ID") },
                        placeholder = { Text("tts-1 / tts-1-hd") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                // Voice selector with sync button
                if (provider != null && availableVoices.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = voiceExpanded,
                        onExpandedChange = { voiceExpanded = !voiceExpanded }
                    ) {
                        OutlinedTextField(
                            value = availableVoices.find { it.first == voiceId }?.second ?: voiceId,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("声音 ID") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = voiceExpanded,
                            onDismissRequest = { voiceExpanded = false }
                        ) {
                            availableVoices.forEach { (id, voiceName) ->
                                DropdownMenuItem(
                                    text = { Text("$voiceName ($id)") },
                                    onClick = { voiceId = id; voiceExpanded = false }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = voiceId,
                        onValueChange = { voiceId = it },
                        label = { Text("声音 ID") },
                        placeholder = { Text("alloy / echo / fable / onyx / nova / shimmer") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Sync voices button
                if (provider != null && apiKey.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val current = provider.copy(
                                    name = name, baseUrl = baseUrl, apiKey = apiKey,
                                    modelId = modelId, voiceId = voiceId, speed = speed.toDouble(), isActive = isActive
                                )
                                viewModel.syncVoices(current)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("获取语音")
                        }
                        OutlinedButton(
                            onClick = {
                                val current = provider.copy(
                                    name = name, baseUrl = baseUrl, apiKey = apiKey,
                                    modelId = modelId, voiceId = voiceId, speed = speed.toDouble(), isActive = isActive
                                )
                                viewModel.syncModels(current)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CloudSync, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("获取模型")
                        }
                        Button(
                            onClick = {
                                val current = provider.copy(
                                    name = name, baseUrl = baseUrl, apiKey = apiKey,
                                    modelId = modelId, voiceId = voiceId, speed = speed.toDouble(), isActive = isActive
                                )
                                viewModel.syncAll(current)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Autorenew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("全部同步")
                        }
                    }
                    if (syncStatus.isNotBlank()) {
                        Text(syncStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Column {
                    Text("语速: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.25f..4.0f,
                        steps = 14
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isActive = !isActive }
                ) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("设为当前使用的 TTS 服务")
                }

                // Audio style tag help
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("音频标签说明", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "在角色设置中配置语音风格后，系统会自动在文本开头添加风格标签，如：(温柔)你好呀~",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "支持风格: 开心/悲伤/温柔/高冷/磁性/沙哑/甜美/东北话/四川话/粤语/唱歌 等",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "可在文本中插入 [笑] [叹气] [深呼吸] [语速加快] [低声] 等音频标签",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = provider?.copy(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        modelId = modelId,
                        voiceId = voiceId,
                        speed = speed.toDouble(),
                        isActive = isActive
                    ) ?: com.example.ALin.data.db.TtsProviderEntity(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        modelId = modelId,
                        voiceId = voiceId,
                        speed = speed.toDouble(),
                        isActive = isActive
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank() && baseUrl.isNotBlank() && apiKey.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LlmProviderDetail(
    provider: ProviderEntity?,
    models: List<AIModelEntity>,
    onUpdate: (ProviderEntity) -> Unit,
    onSync: (ProviderEntity) -> Unit,
    onTest: (Long) -> Unit,
    onAdd: () -> Unit
) {
    var name by remember(provider) { mutableStateOf(provider?.name ?: "") }
    var baseUrl by remember(provider) { mutableStateOf(provider?.baseUrl ?: "") }
    var apiKey by remember(provider) { mutableStateOf(provider?.apiKey ?: "") }
    var autoSync by remember(provider) { mutableStateOf(provider?.autoSync ?: true) }
    var selectedModelId by remember(provider) { mutableStateOf(provider?.selectedModelId ?: "") }

    var expanded by remember { mutableStateOf(false) }

    val currentProvider = (provider ?: ProviderEntity(name = name.ifBlank { "Default" }, baseUrl = baseUrl, apiKey = apiKey)).copy(
        name = name,
        baseUrl = baseUrl,
        apiKey = apiKey,
        autoSync = autoSync,
        selectedModelId = selectedModelId
    )

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            leadingIcon = { Icon(Icons.Default.Domain, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            placeholder = { Text("服务商名称") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("API URL") },
            leadingIcon = { Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        var showApiKey by remember { mutableStateOf(false) }

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            placeholder = { Text("API Key") },
            leadingIcon = { Icon(Icons.Default.Key, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                IconButton(onClick = { showApiKey = !showApiKey }) {
                    Icon(
                        if (showApiKey) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            visualTransformation = if (showApiKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Sync, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.label_auto_sync), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.hint_auto_sync), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(checked = autoSync, onCheckedChange = { autoSync = it })
        }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedModelId.ifBlank { "请先同步模型" },
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.label_model_id_title)) },
                leadingIcon = { Icon(Icons.Default.SmartToy, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                if (models.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("暂无模型，请手动同步") },
                        onClick = { expanded = false }
                    )
                } else {
                    models.forEach { model ->
                        DropdownMenuItem(
                            text = { Text(model.modelId) },
                            onClick = {
                                selectedModelId = model.modelId
                                onUpdate(currentProvider.copy(selectedModelId = model.modelId))
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onSync(currentProvider) },
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.btn_manual_sync), fontSize = 13.sp)
            }

            Button(
                onClick = { onUpdate(currentProvider) },
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("保存配置", fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun CompanionBehaviorSettings(
    character: CharacterEntity,
    onUpdate: (CharacterEntity) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.MailOutline, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("多段式气泡回复", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Text("长回复自动拆分，像真人聊天", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = character.enableMultiBubble,
                onCheckedChange = { onUpdate(character.copy(enableMultiBubble = it)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.NotificationsNone, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("后台随机查岗", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Text("伴侣会主动发起聊天 or 通话", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = character.enableRandomCheckIn,
                onCheckedChange = { onUpdate(character.copy(enableRandomCheckIn = it)) }
            )
        }

        Text(
            "免打扰时间段（防半夜查岗）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TimeAdjustmentRow("开始时间", character.quietModeStart) {
                onUpdate(character.copy(quietModeStart = it))
            }
            TimeAdjustmentRow("结束时间", character.quietModeEnd) {
                onUpdate(character.copy(quietModeEnd = it))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeAdjustmentRow(label: String, time: String, onTimeChange: (String) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().clickable { showDialog = true },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = time,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clickable { showDialog = true },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )
        val hour = time.split(":").firstOrNull()?.toFloatOrNull() ?: 0f
        val progress = hour / 24f
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.1f, 1f))
                .height(8.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(12) {
                Box(modifier = Modifier.size(4.dp).background(MaterialTheme.colorScheme.surface, CircleShape))
            }
        }
    }

    if (showDialog) {
        val currentHour = time.split(":").firstOrNull()?.toIntOrNull() ?: 0
        val currentMinute = time.split(":").getOrNull(1)?.toIntOrNull() ?: 0

        val timePickerState = rememberTimePickerState(
            initialHour = currentHour,
            initialMinute = currentMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val newTime = String.format(Locale.getDefault(), "%02d:%02d", timePickerState.hour, timePickerState.minute)
                    onTimeChange(newTime)
                    showDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("取消") }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}