package com.example.ALin.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.theme.themePresets
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberCenterScreen(
    mainViewModel: MainViewModel,
    viewModel: UserViewModel,
    onBack: () -> Unit,
    onMenuClick: () -> Unit = {}
) {
    val vipStatus by viewModel.vipStatus.collectAsState()
    val pointsInfo by viewModel.pointsInfo.collectAsState()
    val checkinStatus by viewModel.checkinStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showRedeemDialog by remember { mutableStateOf(false) }
    var redeemCode by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val isVip = (vipStatus?.vipLevel ?: 0) > 0

    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )

    LaunchedEffect(Unit) {
        viewModel.message.collect {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        "会员中心",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onMenuClick, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                item {
                    VipCard(
                        level = vipStatus?.vipLevel ?: 0,
                        name = vipStatus?.vipName ?: "普通用户",
                        expiry = vipStatus?.expireTime ?: "永不过期",
                        pulseScale = pulseScale
                    )
                }

                item {
                    val currentPoints = pointsInfo?.totalPoints ?: 0
                    val nextLevelPoints = when(vipStatus?.vipLevel ?: 0) {
                        0 -> 500
                        1 -> 1500
                        2 -> 3000
                        3 -> 6000
                        4 -> 10000
                        else -> 20000
                    }
                    val progress = (currentPoints.toFloat() / nextLevelPoints).coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("等级成长", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text("${currentPoints} / ${nextLevelPoints}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "再获得 ${nextLevelPoints - currentPoints} 积分即可升级至下一级会员",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoCard(
                            modifier = Modifier.weight(1f),
                            title = "当前积分",
                            value = pointsInfo?.totalPoints?.toString() ?: "0",
                            icon = Icons.Default.MonetizationOn,
                            color = Color(0xFFFFB300)
                        )
                        InfoCard(
                            modifier = Modifier.weight(1f),
                            title = "连续签到",
                            value = "${checkinStatus?.streak ?: 0} 天",
                            icon = Icons.Default.EventAvailable,
                            color = Color(0xFF4CAF50),
                            onClick = { if (checkinStatus?.checkedToday == false) viewModel.checkin() }
                        )
                    }
                }

                item {
                    Text(
                        "每日任务",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        ListItem(
                            headlineContent = { Text("每日签到") },
                            supportingContent = { Text(if (checkinStatus?.checkedToday == true) "今日已签到" else "签到领积分") },
                            leadingContent = { Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50)) },
                            trailingContent = {
                                Button(
                                    onClick = { viewModel.checkin() },
                                    enabled = checkinStatus?.checkedToday == false && !isLoading,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (checkinStatus?.checkedToday == true) "已签到" else "签到")
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("积分充值") },
                            supportingContent = { Text("获取更多点数") },
                            leadingContent = { Icon(Icons.Default.AddCard, null, tint = Color(0xFFFFB300)) },
                            trailingContent = { Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.clickable {
                                viewModel.getRechargeUrl { url ->
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("兑换码") },
                            supportingContent = { Text("输入兑换码激活 VIP 或积分") },
                            leadingContent = { Icon(Icons.Default.Redeem, null, tint = MaterialTheme.colorScheme.tertiary) },
                            trailingContent = { Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.clickable { showRedeemDialog = true }
                        )
                    }
                }

                item {
                    Text(
                        "会员特权",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PrivilegeItem("聊天记录云端同步", true, isVip)
                        PrivilegeItem("无限聊天次数", true, isVip)
                        PrivilegeItem("专属流光气泡", false, isVip)
                        PrivilegeItem("多种粒子动效", false, isVip)
                        PrivilegeItem("自定义启动页", false, isVip)
                        PrivilegeItem("语音回复功能", false, isVip)
                    }
                }

                item {
                    var isThemeExpanded by remember { mutableStateOf(false) }
                    val currentThemeId = mainViewModel.themeId.value
                    
                    com.example.ALin.ui.components.ExpandableSettingCard(
                        icon = Icons.Default.Palette,
                        title = "主题风格定制",
                        isExpanded = isThemeExpanded,
                        onClick = { isThemeExpanded = !isThemeExpanded }
                    ) {
                        ThemeSelectorSection(
                            currentThemeId = currentThemeId,
                            isVip = isVip,
                            onThemeSelected = { mainViewModel.setThemeId(it) }
                        )
                    }
                }

                if (isVip) {
                    item {
                        VipExclusiveSettings(
                            viewModel = viewModel,
                            mainViewModel = mainViewModel,
                            isLoading = isLoading,
                            onDeleteCloudChat = { showDeleteConfirmDialog = true }
                        )
                    }
                } else {
                    item { NonVipPromotionCard() }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            if (showRedeemDialog) {
                AlertDialog(
                    onDismissRequest = { showRedeemDialog = false },
                    title = { Text("使用兑换码") },
                    text = {
                        TextField(
                            value = redeemCode,
                            onValueChange = { redeemCode = it },
                            placeholder = { Text("输入兑换码") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.redeemCode(redeemCode)
                            showRedeemDialog = false
                            redeemCode = ""
                        }) { Text("确定") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRedeemDialog = false }) { Text("取消") }
                    }
                )
            }

            if (showDeleteConfirmDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirmDialog = false },
                    title = { Text("确认删除云端记录？") },
                    text = { Text("这将永久删除您在云端存储的所有聊天记录，本地记录不受影响。此操作不可逆！") },
                    confirmButton = {
                        TextButton(
                            onClick = { viewModel.deleteCloudChat(); showDeleteConfirmDialog = false },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                        ) { Text("确定删除") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("取消") }
                    }
                )
            }
        }
    }
}

@Composable
fun VipCard(level: Int, name: String, expiry: String, pulseScale: Float = 1f) {
    val actualLevel = when {
        level >= 5 || name.contains("黑金") || name.contains("Black") -> 5
        level == 4 || name.contains("钻石") || name.contains("Diamond") -> 4
        level == 3 || name.contains("白金") || name.contains("Platinum") -> 3
        level == 2 || name.contains("金卡") || name.contains("Gold") -> 2
        level == 1 || name.contains("银卡") || name.contains("Silver") -> 1
        level > 0 -> level.coerceIn(1, 5)
        else -> 0
    }

    val (gradient, textColor, subTextColor, badgeColor) = when (actualLevel) {
        1 -> listOf(
            Brush.linearGradient(listOf(Color(0xFFE0E0E0), Color(0xFFF5F5F5), Color(0xFFBDBDBD))),
            Color(0xFF424242), Color(0xFF616161), Color.White.copy(alpha = 0.6f)
        )
        2 -> listOf(
            Brush.linearGradient(listOf(Color(0xFFFFDF00), Color(0xFFFFE57F), Color(0xFFD4AF37))),
            Color(0xFF5C4033), Color(0xFF8B6508), Color.White.copy(alpha = 0.5f)
        )
        3 -> listOf(
            Brush.linearGradient(listOf(Color(0xFFE4E9F2), Color(0xFFF8FAFC), Color(0xFF94A3B8))),
            Color(0xFF1E293B), Color(0xFF334155), Color.White.copy(alpha = 0.7f)
        )
        4 -> listOf(
            Brush.linearGradient(listOf(Color(0xFFE0F7FA), Color(0xFFB2EBF2), Color(0xFF80DEEA))),
            Color(0xFF006064), Color(0xFF00838F), Color.White.copy(alpha = 0.6f)
        )
        5 -> listOf(
            Brush.linearGradient(
                colors = listOf(Color(0xFF2C2C2C), Color(0xFF1A1A1A), Color(0xFF000000)),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            Color(0xFFFFD700),
            Color(0xFFDAA520),
            Color(0xFFFFD700).copy(alpha = 0.15f)
        )
        else -> listOf(
            Brush.linearGradient(listOf(Color(0xFFE3F2FD), Color(0xFFBBDEFB))),
            Color(0xFF1565C0), Color(0xFF1976D2), Color.White.copy(alpha = 0.5f)
        )
    }

    val infiniteTransition = rememberInfiniteTransition()
    val badgeScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(185.dp)
            .scale(if (actualLevel > 0) pulseScale else 1f),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (actualLevel > 0) 12.dp else 4.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(gradient as Brush)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = Color.White.copy(alpha = 0.05f), radius = size.width * 0.4f, center = Offset(size.width, 0f))
                drawCircle(color = Color.White.copy(alpha = 0.03f), radius = size.width * 0.3f, center = Offset(size.width * 0.8f, size.height))
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name.ifBlank { "普通用户" },
                        color = textColor as Color,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        color = (textColor as Color).copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (actualLevel > 0) "尊贵 VIP" else "开通 VIP",
                            color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (actualLevel > 0) "尊享专属特权服务中" else "解锁云同步与无限聊天特权",
                    color = subTextColor as Color, fontSize = 14.sp, fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = if (actualLevel > 0) "有效期至: $expiry" else "获取兑换码体验",
                    color = subTextColor, fontSize = 12.sp
                )
            }

            Icon(
                imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = badgeColor as Color,
                modifier = Modifier.size(130.dp).align(Alignment.BottomEnd).offset(x = 20.dp, y = 30.dp).scale(if (actualLevel > 0) badgeScale else 1f)
            )
        }
    }
}

@Composable
fun NonVipPromotionCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3))))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.StarBorder, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("开通 VIP 会员", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF57C00))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "解锁聊天记录云端双向同步、朋友圈备份、自定义启动页背景、专属流光气泡以及粒子动效等高级特权。",
                style = MaterialTheme.typography.bodySmall, color = Color(0xFFE65100), textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun VipExclusiveSettings(
    viewModel: UserViewModel,
    mainViewModel: MainViewModel,
    isLoading: Boolean,
    onDeleteCloudChat: () -> Unit = {}
) {
    val isRealtimeBackup by viewModel.isRealtimeBackup.collectAsState()
    val isAutoBackup by viewModel.isAutoBackup.collectAsState()

    val bubbleStyle by mainViewModel.bubbleStyle
    val enableParticles by mainViewModel.enableParticles

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val localPath = com.example.ALin.utils.ImageUtils.saveImageToInternalStorage(context, uri)
                if (localPath != null) mainViewModel.setSplashBackground(localPath)
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(24.dp), spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.Cloud,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "数据云端双向同步",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        ListItem(
            headlineContent = { Text("聊天记录自动备份") }, supportingContent = { Text("退出应用时静默备份最新消息") },
            leadingContent = { Icon(Icons.Default.CloudSync, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) },
            trailingContent = { Switch(checked = isAutoBackup, onCheckedChange = { viewModel.setAutoBackup(it) }) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            tonalElevation = 1.dp
        )

        ListItem(
            headlineContent = { Text("VIP 消息实时备份") }, supportingContent = { Text("发送或接收消息时立即上云") },
            leadingContent = { Icon(Icons.Default.SecurityUpdateGood, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.tertiary) },
            trailingContent = { Switch(checked = isRealtimeBackup, onCheckedChange = { viewModel.setRealtimeBackup(it) }) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            tonalElevation = 1.dp
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.uploadChat() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), enabled = !isLoading) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("增量备份聊天")
            }
            OutlinedButton(onClick = { viewModel.downloadChat() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), enabled = !isLoading) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("拉取聊天记录")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.uploadMoments() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary), enabled = !isLoading) {
                Text("备份动态")
            }
            OutlinedButton(onClick = { viewModel.downloadMoments() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), enabled = !isLoading) {
                Text("恢复动态")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "尊享个性化装扮",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        ListItem(
            headlineContent = { Text("自定义启动页背景") }, supportingContent = { Text(if (mainViewModel.splashBackgroundPath.value != null) "已设置自定义图片" else "默认品牌纯色背景") },
            leadingContent = { Icon(Icons.Default.AutoFixHigh, null, modifier = Modifier.size(20.dp)) }, trailingContent = { Icon(Icons.Default.ChevronRight, null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent), modifier = Modifier.clickable { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )

        val bubbleStyles = listOf("经典薄荷绿 (默认)", "粉蓝流光 (VIP)", "赛博霓虹 (VIP)", "黑金尊享 (VIP)", "薰衣草紫 (VIP)", "极光绿 (VIP)")
        ListItem(
            headlineContent = { Text("专属气泡样式") },
            supportingContent = { Text("当前：${bubbleStyles.getOrElse(bubbleStyle) { "经典薄荷绿" }}") },
            leadingContent = { Icon(Icons.Default.Palette, null, modifier = Modifier.size(20.dp)) },
            trailingContent = { Icon(Icons.Default.ChevronRight, null) },
            modifier = Modifier.clickable {
                mainViewModel.setBubbleStyle((bubbleStyle + 1) % bubbleStyles.size)
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )

        FeatureToggleItem(
            title = "满屏粒子动效", desc = "聊天气泡上方漂浮微光粒子",
            icon = Icons.Default.AutoAwesome, checked = enableParticles, onCheckedChange = { mainViewModel.setParticles(it) }
        )

        if (enableParticles) {
            val particleEffectType by mainViewModel.particleEffectType
            val effectNames = listOf("经典漂浮", "星光闪烁", "樱花飘落", "爱心漂浮", "气泡上升")
            val effectIcons = listOf(Icons.Default.AutoAwesome, Icons.Default.Star, Icons.Default.LocalFlorist, Icons.Default.Favorite, Icons.Default.BubbleChart)
            ListItem(
                headlineContent = { Text("粒子风格") },
                supportingContent = { Text("当前：${effectNames.getOrElse(particleEffectType) { "经典漂浮" }}") },
                leadingContent = { Icon(effectIcons.getOrElse(particleEffectType) { Icons.Default.AutoAwesome }, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.tertiary) },
                trailingContent = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { mainViewModel.setParticleEffectType((particleEffectType + 1) % effectNames.size) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }

        val darkMode = mainViewModel.darkMode.value
        val darkModeOptions = listOf("跟随系统", "浅色模式", "深色模式")
        ListItem(
            headlineContent = { Text("暗黑模式") },
            supportingContent = { Text("当前：${darkModeOptions[darkMode]}") },
            leadingContent = { Icon(Icons.Default.DarkMode, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) },
            trailingContent = { Icon(Icons.Default.ChevronRight, null) },
            modifier = Modifier.clickable { mainViewModel.setDarkMode((darkMode + 1) % 3) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "危险操作",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }
        ListItem(
            headlineContent = { Text("清空云端聊天记录", color = MaterialTheme.colorScheme.error) }, supportingContent = { Text("彻底删除云端存储的所有数据") },
            leadingContent = { Icon(Icons.Default.DeleteForever, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) },
            trailingContent = { Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable(enabled = !isLoading) { onDeleteCloudChat() }
        )
    }
}

@Composable
fun FeatureToggleItem(title: String, desc: String, icon: ImageVector, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) }, supportingContent = { Text(desc) },
        leadingContent = { Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, title: String, value: String, icon: ImageVector, color: Color, onClick: (() -> Unit)? = null) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ThemeSelectorSection(
    currentThemeId: Int,
    isVip: Boolean,
    onThemeSelected: (Int) -> Unit
) {
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val currentPreset = themePresets.getOrNull(currentThemeId) ?: themePresets[0]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(currentPreset.primaryLight, currentPreset.secondaryLight)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        currentPreset.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        currentPreset.nameEn,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp)

            val chunkedThemes = themePresets.chunked(4)
            chunkedThemes.forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowThemes.forEach { preset ->
                        val isSelected = preset.id == currentThemeId
                        val isLocked = preset.isVipOnly && !isVip
                        val clickable = !isLocked

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = clickable) { onThemeSelected(preset.id) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .shadow(
                                        if (isSelected) 6.dp else 1.dp,
                                        CircleShape
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                preset.primaryLight,
                                                if (isLocked) Color.Gray.copy(alpha = 0.3f) else preset.secondaryLight
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLocked) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                preset.name,
                                fontSize = 10.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else if (isLocked) Color.Gray
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                    repeat(4 - rowThemes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun PrivilegeItem(title: String, isFree: Boolean, hasVip: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isFree || hasVip) Icons.Default.CheckCircle else Icons.Default.Lock,
                contentDescription = null,
                tint = if (isFree || hasVip) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium)
        }
        if (!isFree && !hasVip) {
            Surface(
                color = Color(0xFFFFD700).copy(alpha = 0.12f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    "VIP 专属",
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    fontSize = 10.sp, color = Color(0xFFFFB300), fontWeight = FontWeight.Bold
                )
            }
        } else {
            Text("已解锁", fontSize = 11.sp, color = Color(0xFF4CAF50))
        }
    }
}
