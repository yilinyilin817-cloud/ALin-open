package com.example.ALin.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ALin.utils.ImageUtils
import coil.compose.AsyncImage
import com.example.ALin.data.db.MomentCommentEntity
import com.example.ALin.data.db.MomentEntity
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.MomentViewModel
import java.text.SimpleDateFormat
import java.util.*
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentScreen(
    viewModel: MomentViewModel,
    onBack: () -> Unit
) {
    val moments by viewModel.allMoments.collectAsState()
    val characters by viewModel.allCharacters.collectAsState()

    val charactersMap = remember(characters) { characters.associateBy { it.id } }
    val activeCharacter = remember(characters) { characters.find { it.isActive } ?: characters.firstOrNull() }

    val mainViewModel: MainViewModel = viewModel()
    val userAvatarPath = mainViewModel.userAvatarPath.value

    var showUserPostDialog by remember { mutableStateOf(false) }
    var userPostContent by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    var isGenerating by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                item {
                    MomentHeader(
                        mainViewModel = mainViewModel,
                        onUpdateBackground = { url -> mainViewModel.setMomentsBackground(url) },
                        onBack = onBack,
                        onPostClick = { showUserPostDialog = true },
                        onAiClick = {
                            if (activeCharacter != null && !isGenerating) {
                                isGenerating = true
                                viewModel.generateMoment(activeCharacter.id)
                            }
                        },
                        isGenerating = isGenerating
                    )
                }

                items(moments, key = { it.id }) { moment ->
                    val characterName = if (moment.characterId == -1L) "我" else charactersMap[moment.characterId]?.name ?: "未知"
                    val characterAvatar = if (moment.characterId == -1L) userAvatarPath else charactersMap[moment.characterId]?.avatarUrl

                    val commentsFlow = remember(moment.id) { viewModel.getComments(moment.id) }
                    val comments by commentsFlow.collectAsState(initial = emptyList())

                    MomentItem(
                        moment = moment,
                        characterName = characterName,
                        characterAvatar = characterAvatar,
                        comments = comments,
                        charactersMap = charactersMap,
                        userAvatarPath = userAvatarPath,
                        onLike = { viewModel.toggleLike(moment.id) },
                        onComment = { viewModel.addComment(moment.id, it) },
                        onDelete = { viewModel.deleteMoment(moment.id) }
                    )
                }

                if (moments.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "暂无动态",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "点击右上角发布你的第一条朋友圈",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }

        if (showUserPostDialog) {
            AlertDialog(
                onDismissRequest = { showUserPostDialog = false },
                title = { Text("发布朋友圈", fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = userPostContent,
                        onValueChange = { userPostContent = it },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        placeholder = { Text("这一刻的想法...") },
                        shape = RoundedCornerShape(16.dp)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (userPostContent.isNotBlank()) {
                                viewModel.postUserMoment(userPostContent)
                                userPostContent = ""
                                showUserPostDialog = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("发布") }
                },
                dismissButton = {
                    TextButton(onClick = { showUserPostDialog = false }) { Text("取消") }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }

        LaunchedEffect(moments.size) {
            isGenerating = false
        }
    }
}

@Composable
fun MomentHeader(
    mainViewModel: MainViewModel,
    onUpdateBackground: (String) -> Unit,
    onBack: () -> Unit,
    onPostClick: () -> Unit,
    onAiClick: () -> Unit,
    isGenerating: Boolean
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val path = ImageUtils.saveImageToInternalStorage(context, uri)
            if (path != null) onUpdateBackground(path)
        }
    }

    val bgPath = mainViewModel.momentsBackgroundPath.value
    val userAvatarPath = mainViewModel.userAvatarPath.value

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp)
    ) {
        val bgModel = remember(bgPath) {
            if (bgPath != null && bgPath.startsWith("/")) File(bgPath)
            else (bgPath ?: "https://pic1.zhimg.com/v2-59e55768e7343b9187313645050f2256_r.jpg")
        }

        AsyncImage(
            model = bgModel,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .clickable {
                    launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .align(Alignment.TopStart)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent)
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .align(Alignment.BottomStart)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.3f))
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .align(Alignment.TopStart),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onPostClick) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "发布朋友圈",
                    tint = Color.White
                )
            }
            IconButton(
                onClick = onAiClick,
                enabled = !isGenerating
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = "让AI发朋友圈",
                        tint = Color.White
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "我",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(top = 14.dp, end = 16.dp)
            )

            Surface(
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (userAvatarPath != null) {
                        val avatarModel = remember(userAvatarPath) {
                            if (userAvatarPath.startsWith("/")) File(userAvatarPath) else userAvatarPath
                        }
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = "User Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MomentItem(
    moment: MomentEntity,
    characterName: String,
    characterAvatar: String?,
    comments: List<MomentCommentEntity>,
    charactersMap: Map<Long, com.example.ALin.data.db.CharacterEntity>,
    userAvatarPath: String?,
    onLike: () -> Unit,
    onComment: (String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var showCommentInput by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var showActionPopup by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("提示", fontWeight = FontWeight.Bold) },
            text = { Text("确定删除这条动态吗？") },
            confirmButton = {
                TextButton(
                    onClick = { onDelete?.invoke(); showDeleteConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        color = Color.White,
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { showActionPopup = false },
                    onLongClick = { if (onDelete != null) showDeleteConfirm = true }
                )
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (!characterAvatar.isNullOrBlank()) {
                    val model = remember(characterAvatar) {
                        if (characterAvatar.startsWith("/")) File(characterAvatar) else characterAvatar
                    }
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        characterName.take(1),
                        modifier = Modifier.align(Alignment.Center),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = characterName,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = moment.content,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Color(0xFF181818)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(moment.timestamp)),
                        color = Color(0xFFB1B1B1),
                        fontSize = 12.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedVisibility(
                            visible = showActionPopup,
                            enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                            exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFF4C4C4C), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onLike(); showActionPopup = false }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (moment.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        null,
                                        tint = if (moment.isLiked) Color(0xFFFF4081) else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (moment.isLiked) "取消" else "赞", color = Color.White, fontSize = 13.sp)
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(14.dp)
                                        .background(Color.DarkGray)
                                )

                                Row(
                                    modifier = Modifier
                                        .clickable { showCommentInput = true; showActionPopup = false }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ChatBubbleOutline, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("评论", color = Color.White, fontSize = 13.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = { showActionPopup = !showActionPopup },
                            modifier = Modifier.size(width = 34.dp, height = 22.dp),
                            color = Color(0xFFF2F2F2),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.MoreHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (moment.isLiked || comments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF7F7F8)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp)
                        ) {
                            if (moment.isLiked) {
                                Row(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.FavoriteBorder,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "我",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (moment.isLiked && comments.isNotEmpty()) {
                                HorizontalDivider(
                                    color = Color(0xFFE8E8E8),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            comments.forEach { comment ->
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    val commentAvatarUrl = if (comment.characterId != null) {
                                        charactersMap[comment.characterId]?.avatarUrl
                                    } else {
                                        userAvatarPath
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFFE8E8E8))
                                    ) {
                                        if (!commentAvatarUrl.isNullOrBlank()) {
                                            val avModel = remember(commentAvatarUrl) {
                                                if (commentAvatarUrl.startsWith("/")) File(commentAvatarUrl) else commentAvatarUrl
                                            }
                                            AsyncImage(
                                                model = avModel,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Text(
                                                comment.userName.take(1),
                                                modifier = Modifier.align(Alignment.Center),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = comment.userName,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = comment.content,
                                            fontSize = 13.sp,
                                            color = Color(0xFF333333),
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showCommentInput,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("写评论...", fontSize = 13.sp) },
                            maxLines = 3,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                if (commentText.isNotBlank()) {
                                    onComment(commentText)
                                    commentText = ""
                                    showCommentInput = false
                                }
                            },
                            enabled = commentText.isNotBlank(),
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "发送",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
