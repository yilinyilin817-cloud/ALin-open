package com.example.ALin.ui

import android.app.Application
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ALin.AlinApplication
import com.example.ALin.R
import com.example.ALin.ui.screens.*
import com.example.ALin.ui.viewmodels.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repository = (context.applicationContext as AlinApplication).repository

    val providerViewModel: ProviderViewModel = viewModel(factory = ProviderViewModel.Factory(context.applicationContext as Application, repository))
    val characterViewModel: CharacterViewModel = viewModel(factory = CharacterViewModel.Factory(repository))
    val chatViewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory(repository))
    val momentViewModel: MomentViewModel = viewModel(factory = MomentViewModel.Factory(repository))
    val userViewModel: UserViewModel = viewModel(factory = UserViewModel.Factory(repository))
    val ttsProviderViewModel: TtsProviderViewModel = viewModel(factory = TtsProviderViewModel.Factory(repository))
    val voiceCallViewModel: VoiceCallViewModel = viewModel(factory = VoiceCallViewModel.Factory(repository))

    val mainViewModel: MainViewModel = viewModel()

    val isLoggedIn by userViewModel.isLoggedIn.collectAsState()
    val vipStatus by userViewModel.vipStatus.collectAsState()
    val splashPath = mainViewModel.splashBackgroundPath.value

    val isVip = (vipStatus?.vipLevel ?: 0) > 0 ||
            listOf("银", "金", "钻", "黑", "白金").any { vipStatus?.vipName?.contains(it) == true }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            navController.navigate("splash") { popUpTo("login") { inclusive = true } }
        } else {
            navController.navigate("login") { popUpTo(0) { inclusive = true } }
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val keyboardController = LocalSoftwareKeyboardController.current

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(240.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 背景装饰
                    Box(modifier = Modifier.fillMaxWidth().height(140.dp).background(
                        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), Color.Transparent))
                    ))

                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp)) {
                        Spacer(modifier = Modifier.height(24.dp))
                        // User Profile & Logo Integrated Area
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("member_center") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shadowElevation = 4.dp
                            ) {
                                val avatarPath = mainViewModel.userAvatarPath.value
                                if (avatarPath != null) {
                                    val model = if (avatarPath.startsWith("/")) File(avatarPath) else avatarPath
                                    AsyncImage(model = model, contentDescription = "Avatar", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else {
                                    Icon(Icons.Default.Person, null, modifier = Modifier.padding(12.dp))
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(userViewModel.username.collectAsState().value, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Spacer(Modifier.width(8.dp))
                                    // Logo integration near username
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.WorkspacePremium, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                                
                                if (isVip) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(color = Color(0xFFFFD700).copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                        Text("尊贵会员", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp, color = Color(0xFFFFB300), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            
                            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        SideBarItem(icon = Icons.Default.Home, label = "首页", selected = currentRoute == "chat_home", onClick = { scope.launch { drawerState.close() }; navController.navigate("chat_home") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true } })
                        Spacer(modifier = Modifier.height(24.dp))
                        SideBarItem(icon = Icons.Default.Explore, label = "朋友圈", selected = currentRoute == "moments", onClick = { scope.launch { drawerState.open() }; navController.navigate("moments") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true } })
                        Spacer(modifier = Modifier.height(24.dp))
                        SideBarItem(icon = Icons.Default.Settings, label = "设置", selected = currentRoute == "provider_list", onClick = { scope.launch { drawerState.close() }; navController.navigate("provider_list") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true } })

                        Spacer(modifier = Modifier.weight(1f))

                        if (isVip) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFD700).copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = 8.dp).fillMaxWidth()) {
                                Text("VIP", modifier = Modifier.padding(vertical = 4.dp), textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFB300))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        SideBarItem(icon = Icons.Default.ExitToApp, label = "登出", selected = false, onClick = { scope.launch { drawerState.close(); userViewModel.logout() } })
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = if (isLoggedIn) "splash" else "login",
                    modifier = Modifier.padding(innerPadding).background(MaterialTheme.colorScheme.background)
                ) {
                    composable("splash") {
                        LaunchedEffect(Unit) { delay(1800); navController.navigate("chat_home") { popUpTo("splash") { inclusive = true } } }
                        var logoVisible by remember { mutableStateOf(false) }
                        var subtitleVisible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { logoVisible = true; delay(400); subtitleVisible = true }
                        val logoScale by animateFloatAsState(targetValue = if (logoVisible) 1f else 0.3f, animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "")
                        val logoAlpha by animateFloatAsState(targetValue = if (logoVisible) 1f else 0f, animationSpec = tween(600), label = "")
                        val subtitleAlpha by animateFloatAsState(targetValue = if (subtitleVisible) 1f else 0f, animationSpec = tween(500), label = "")
                        val offsetY by animateFloatAsState(targetValue = if (logoVisible) 0f else 60f, animationSpec = spring(dampingRatio = 0.6f), label = "")
                        val infiniteBg = rememberInfiniteTransition(label = "")
                        val bgOffset by infiniteBg.animateFloat(initialValue = 0f, targetValue = 800f, animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = "")
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (isVip && splashPath != null) {
                                val model = if (splashPath.startsWith("/")) File(splashPath) else splashPath
                                AsyncImage(model = ImageRequest.Builder(context).data(model).crossfade(true).build(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                            } else {
                                Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(colors = listOf(Color(0xFF4A90E2), Color(0xFF50E3C2), Color(0xFF4A90E2)), start = Offset(bgOffset, 0f), end = Offset(bgOffset + 500f, 800f))))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { translationY = offsetY }) {
                                Text(text = "ALin", color = Color.White.copy(alpha = logoAlpha), fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp, modifier = Modifier.scale(logoScale))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "AI Companion", color = Color.White.copy(alpha = subtitleAlpha * 0.8f), fontSize = 16.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    composable("login") { LoginScreen(viewModel = userViewModel, onNavigateToRegister = { navController.navigate("register") }) }
                    composable("register") { RegisterScreen(viewModel = userViewModel, onBackToLogin = { navController.popBackStack() }) }
                    composable("chat_home") {
                        val activeChar = characterViewModel.allCharacters.collectAsState().value.find { it.isActive }
                        ChatScreen(
                            viewModel = chatViewModel,
                            mainViewModel = mainViewModel,
                            userViewModel = userViewModel,
                            voiceCallViewModel = voiceCallViewModel,
                            characterId = activeChar?.id ?: 1L,
                            isHomeScreen = true,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onBack = {}
                        )
                    }
                    composable("moments") { MomentScreen(viewModel = momentViewModel, onBack = { navController.popBackStack() }) }
                    composable("member_center") { MemberCenterScreen(mainViewModel = mainViewModel, viewModel = userViewModel, onBack = { navController.popBackStack() }, onMenuClick = { scope.launch { drawerState.open() } }) }
                    composable("provider_list") { ProviderListScreen(mainViewModel = mainViewModel, viewModel = providerViewModel, characterViewModel = characterViewModel, ttsProviderViewModel = ttsProviderViewModel, onAddProvider = { navController.navigate("add_provider") }, onEditProvider = {}, onManageCharacters = { navController.navigate("character_list") }, onMenuClick = { scope.launch { drawerState.open() } }) }
                    composable("character_list") { CharacterListScreen(viewModel = characterViewModel, onAddCharacter = {}, onEditCharacter = {}, onChat = { char -> characterViewModel.selectCharacter(char); navController.navigate("chat_home") }, onBack = { navController.popBackStack() }) }
                    composable("voice_call/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                        VoiceCallScreen(characterId = entry.arguments?.getLong("id") ?: 0L, repository = repository, mainViewModel = mainViewModel, viewModel = voiceCallViewModel, onBack = { navController.popBackStack() })
                    }
                }

                // Dynamic Island
                val callState by voiceCallViewModel.callState.collectAsState()
                val character by voiceCallViewModel.currentCharacter.collectAsState()

                if (callState != VoiceCallViewModel.CallState.IDLE && currentRoute != "voice_call/{id}") {
                    DynamicIsland(
                        character = character,
                        callState = callState,
                        onClick = { character?.let { navController.navigate("voice_call/${it.id}") } },
                        onHangUp = { voiceCallViewModel.endCall() }
                    )
                }
            }
        }
    }
}

@Composable
fun SideBarItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
            Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun DynamicIsland(
    character: com.example.ALin.data.db.CharacterEntity?,
    callState: VoiceCallViewModel.CallState,
    onClick: () -> Unit,
    onHangUp: () -> Unit
) {
    val statusColor = when (callState) {
        VoiceCallViewModel.CallState.LISTENING -> Color(0xFF42A5F5)
        VoiceCallViewModel.CallState.THINKING -> Color(0xFFFFCA28)
        VoiceCallViewModel.CallState.SPEAKING -> Color(0xFF66BB6A)
        else -> Color.Gray
    }

    Box(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        Surface(
            modifier = Modifier
                .widthIn(min = 200.dp, max = 340.dp)
                .height(44.dp)
                .clickable { onClick() }
                .shadow(12.dp, RoundedCornerShape(22.dp)),
            color = Color.Black,
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Character Avatar
                Surface(modifier = Modifier.size(28.dp), shape = CircleShape) {
                    val avatarUrl = character?.avatarUrl
                    if (avatarUrl != null) {
                        val model = if (avatarUrl.startsWith("/")) File(avatarUrl) else avatarUrl
                        AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop)
                    } else {
                        Box(modifier = Modifier.background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                            Text(character?.name?.take(1) ?: "?", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(character?.name ?: "通话中", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            when(callState) {
                                VoiceCallViewModel.CallState.LISTENING -> "聆听中"
                                VoiceCallViewModel.CallState.THINKING -> "思考中"
                                VoiceCallViewModel.CallState.SPEAKING -> "说话中"
                                else -> "已挂断"
                            },
                            color = statusColor, fontSize = 10.sp
                        )
                    }
                }
                IconButton(onClick = onHangUp, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.CallEnd, null, tint = Color(0xFFEF5350), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
