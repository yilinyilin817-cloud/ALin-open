package com.example.ALin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.viewmodels.CharacterViewModel
import com.example.ALin.utils.ImageUtils

@Composable
fun CharacterRow(
    character: CharacterEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .clickable { onSelect() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CharacterAvatar(character.avatarUrl, size = 52.dp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                character.name, 
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                character.personality, 
                style = MaterialTheme.typography.bodyMedium, 
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (character.id != 1L) {
                IconButton(onClick = onEdit) { 
                    Icon(Icons.Default.Edit, null, tint = Color.Gray.copy(alpha = 0.8f), modifier = Modifier.size(22.dp)) 
                }
                IconButton(onClick = onDelete) { 
                    Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(22.dp)) 
                }
            }
            
            Spacer(modifier = Modifier.width(4.dp))
            
            if (character.isActive) {
                Icon(
                    Icons.Default.CheckCircle, 
                    null, 
                    tint = MaterialTheme.colorScheme.primary, 
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    Icons.Default.RadioButtonUnchecked, 
                    null, 
                    tint = Color.LightGray, 
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun CharacterAvatar(avatarUrl: String?, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            val model = remember(avatarUrl) {
                if (avatarUrl.startsWith("/")) {
                    java.io.File(avatarUrl)
                } else {
                    avatarUrl
                }
            }
            AsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            // Default emoji for assistant/new chars
            Text("😊", fontSize = (size.value * 0.6f).sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCharacterDialog(
    character: CharacterEntity?,
    onDismiss: () -> Unit,
    onSave: (CharacterEntity) -> Unit
) {
    var name by remember { mutableStateOf(character?.name ?: "") }
    var personality by remember { mutableStateOf(character?.personality ?: "") }
    var avatarUri by remember { mutableStateOf<Uri?>(character?.avatarUrl?.let { Uri.parse(it) }) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            avatarUri = uri
        }
    }

    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (character == null) "新增 AI 角色" else "修改 AI 角色",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(24.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CharacterAvatar(avatarUri?.toString(), size = 64.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        if (character == null) "上传图片" else "换头像",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { 
                            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("角色名称") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = personality,
                    onValueChange = { personality = it },
                    placeholder = { Text("行为设定") },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(
                        onClick = {
                            val currentUri = avatarUri
                            val finalAvatarUrl = if (currentUri != null && currentUri.scheme == "content") {
                                ImageUtils.saveImageToInternalStorage(context, currentUri) ?: character?.avatarUrl
                            } else {
                                currentUri?.toString() ?: character?.avatarUrl
                            }
                            
                            onSave(
                                (character ?: CharacterEntity(name = "", personality = "", systemPrompt = "")).copy(
                                    name = name,
                                    personality = personality,
                                    systemPrompt = personality,
                                    avatarUrl = finalAvatarUrl
                                )
                            )
                        },
                        enabled = name.isNotBlank() && personality.isNotBlank()
                    ) {
                        Text(if (character == null) "添加" else "保存修改")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterListScreen(
    viewModel: CharacterViewModel,
    onAddCharacter: () -> Unit,
    onEditCharacter: (CharacterEntity) -> Unit,
    onChat: (CharacterEntity) -> Unit,
    onBack: () -> Unit
) {
    val characters by viewModel.allCharacters.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("AI 角色管理", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 8.dp)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCharacter) {
                Icon(Icons.Default.Add, contentDescription = "新增角色")
            }
        }
    ) { innerPadding ->
        if (characters.isEmpty()) {
            com.example.ALin.ui.components.EmptyStateView(
                icon = Icons.Default.Person,
                title = "还没有角色",
                description = "创建你的第一个 AI 角色，开始有趣的对话吧",
                buttonText = "创建角色",
                onButtonClick = onAddCharacter,
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(characters) { character ->
                    CharacterRow(
                        character = character,
                        onEdit = { onEditCharacter(character) },
                        onDelete = { viewModel.deleteCharacter(character) },
                        onSelect = { viewModel.selectCharacter(character) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCharacterScreen(
    viewModel: CharacterViewModel,
    character: CharacterEntity?,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(character?.name ?: "") }
    var personality by remember { mutableStateOf(character?.personality ?: "") }
    var avatarUri by remember { mutableStateOf<Uri?>(character?.avatarUrl?.let { Uri.parse(it) }) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            avatarUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(if (character == null) "新增 AI 角色" else "编辑 AI 角色", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 8.dp)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CharacterAvatar(avatarUri?.toString(), size = 80.dp)
                Spacer(modifier = Modifier.width(24.dp))
                Button(onClick = {
                    launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Text(if (character == null) "上传图片" else "更换头像")
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("角色名称") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = personality,
                onValueChange = { personality = it },
                label = { Text("行为设定") },
                modifier = Modifier.fillMaxWidth().height(150.dp),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val currentUri = avatarUri
                    val finalAvatarUrl = if (currentUri != null && currentUri.scheme == "content") {
                        ImageUtils.saveImageToInternalStorage(context, currentUri) ?: character?.avatarUrl
                    } else {
                        currentUri?.toString() ?: character?.avatarUrl
                    }

                    viewModel.saveCharacter(
                        (character ?: CharacterEntity(name = "", personality = "", systemPrompt = "")).copy(
                            name = name,
                            personality = personality,
                            systemPrompt = personality,
                            avatarUrl = finalAvatarUrl
                        )
                    )
                    onSave()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = name.isNotBlank() && personality.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("保存", fontSize = 18.sp)
            }
        }
    }
}
