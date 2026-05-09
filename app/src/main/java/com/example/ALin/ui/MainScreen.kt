package com.example.ALin.ui

import android.app.Application
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.AdminPanelSettings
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
import com.example.ALin.ui.screens.AddEditCharacterScreen
import com.example.ALin.ui.screens.AddEditProviderScreen
import com.example.ALin.ui.screens.CharacterListScreen
import com.example.ALin.ui.screens.ChatScreen
import com.example.ALin.ui.screens.LoginScreen
import com.example.ALin.ui.screens.MemberCenterScreen
import com.example.ALin.ui.screens.MomentScreen
import com.example.ALin.ui.screens.ProviderListScreen
import com.example.ALin.ui.screens.RegisterScreen
import com.example.ALin.ui.screens.VoiceCallScreen
import com.example.ALin.ui.viewmodels.CharacterViewModel
import com.example.ALin.ui.viewmodels.ChatViewModel
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.MomentViewModel
import com.example.ALin.ui.viewmodels.ProviderViewModel
import com.example.ALin.ui.viewmodels.TtsProviderViewModel
import com.example.ALin.ui.viewmodels.UserViewModel
import com.example.ALin.ui.viewmodels.VoiceCallViewModel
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

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // 【新增】：全局获取键盘控制器
    val keyboardController = LocalSoftwareKeyboardController.current

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(currentRoute) {
        if (drawerState.isOpen) {
            drawerState.close()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            if (isLoggedIn && currentRoute != "splash") {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(100.dp)
                        .padding(vertical = 16.dp, horizontal = 8.dp),
                    shape = RoundedCornerShape(28.dp),
                    tonalElevation = 4.dp,
                    shadowElevation = 16.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface,
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                            )
                        )
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                            Spacer(modifier = Modifier.height(24.dp))

                            // 角色头像 + 名称
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .shadow(8.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
                                    .clickable {
                                        scope.launch { drawerState.close() }
                                        navController.navigate("member_center") {
                                            popUpTo("chat_home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.WorkspacePremium, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("ALin", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary)

                            Spacer(modifier = Modifier.height(40.dp))

                            SideBarItem(
                                icon = Icons.Default.Home, label = stringResource(R.string.nav_home), selected = currentRoute == "chat_home",
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("chat_home") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                }
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            SideBarItem(
                                icon = Icons.Default.Explore, label = "朋友圈", selected = currentRoute == "moments",
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("moments") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                }
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            SideBarItem(
                                icon = Icons.Default.Settings, label = "设置", selected = currentRoute == "provider_list",
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate("provider_list") { popUpTo("chat_home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                }
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            // VIP 徽章
                            if (isVip) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFFD700).copy(alpha = 0.12f),
                                    modifier = Modifier.padding(horizontal = 8.dp).fillMaxWidth()
                                ) {
                                    Text("VIP", modifier = Modifier.padding(vertical = 4.dp),
                                        textAlign = TextAlign.Center,
                                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFB300))
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            SideBarItem(
                                icon = Icons.Default.ExitToApp, label = "登出", selected = false,
                                onClick = { scope.launch { drawerState.close(); userViewModel.logout() } }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = if (isLoggedIn) "splash" else "login",
                modifier = Modifier
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                composable("splash") {
                    LaunchedEffect(Unit) {
                        delay(1800)
                        navController.navigate("chat_home") { popUpTo("splash") { inclusive = true } }
                    }

                    // 动画状态
                    var logoVisible by remember { mutableStateOf(false) }
                    var subtitleVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        logoVisible = true
                        delay(400)
                        subtitleVisible = true
                    }
                    val logoScale by animateFloatAsState(
                        targetValue = if (logoVisible) 1f else 0.3f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "logoScale"
                    )
                    val logoAlpha by animateFloatAsState(
                        targetValue = if (logoVisible) 1f else 0f,
                        animationSpec = tween(600), label = "logoAlpha"
                    )
                    val subtitleAlpha by animateFloatAsState(
                        targetValue = if (subtitleVisible) 1f else 0f,
                        animationSpec = tween(500), label = "subtitleAlpha"
                    )
                    val offsetY by animateFloatAsState(
                        targetValue = if (logoVisible) 0f else 60f,
                        animationSpec = spring(dampingRatio = 0.6f), label = "offsetY"
                    )

                    // 渐变流动背景
                    val infiniteBg = rememberInfiniteTransition(label = "bgFlow")
                    val bgOffset by infiniteBg.animateFloat(
                        initialValue = 0f, targetValue = 800f,
                        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = "bgOffset"
                    )

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (isVip && splashPath != null) {
                            val model = if (splashPath.startsWith("/")) File(splashPath) else splashPath
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
                                contentDescription = "Splash Background",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF4A90E2), Color(0xFF50E3C2), Color(0xFF4A90E2)),
                                    start = Offset(bgOffset, 0f),
                                    end = Offset(bgOffset + 500f, 800f)
                                )
                            ))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer {
                                translationY = offsetY
                            }) {
                            Text(
                                text = "ALin",
                                color = Color.White.copy(alpha = logoAlpha),
                                fontSize = 64.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                modifier = Modifier.scale(logoScale)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "AI Companion",
                                color = Color.White.copy(alpha = subtitleAlpha * 0.8f),
                                fontSize = 16.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                composable("login") { LoginScreen(viewModel = userViewModel, onNavigateToRegister = { navController.navigate("register") }) }
                composable("register") { RegisterScreen(viewModel = userViewModel, onBackToLogin = { navController.popBackStack() }) }

                composable("chat_home") {
                    val activeCharacter by characterViewModel.allCharacters.collectAsState()
                    val targetCharacter = activeCharacter.find { it.isActive } ?: activeCharacter.firstOrNull()

                    ChatScreen(
                        viewModel = chatViewModel,
                        mainViewModel = mainViewModel,
                        userViewModel = userViewModel,
                        characterId = targetCharacter?.id ?: 1L,
                        isHomeScreen = true,
                        onMenuClick = {
                            keyboardController?.hide()
                            scope.launch { drawerState.open() }
                        },
                        onBack = { }
                    )
                }

                composable("moments") { MomentScreen(viewModel = momentViewModel, onBack = { navController.popBackStack() }) }
                composable("member_center") { MemberCenterScreen(mainViewModel = mainViewModel, viewModel = userViewModel, onBack = { navController.popBackStack() }, onMenuClick = { scope.launch { drawerState.open() } }) }
                composable("provider_list") { ProviderListScreen(mainViewModel = mainViewModel, viewModel = providerViewModel, characterViewModel = characterViewModel, ttsProviderViewModel = ttsProviderViewModel, onAddProvider = { navController.navigate("add_provider") }, onEditProvider = { provider -> navController.navigate("edit_provider/${provider.id}") }, onManageCharacters = { navController.navigate("character_list") }, onMenuClick = { scope.launch { drawerState.open() } }) }
                composable("character_list") { CharacterListScreen(viewModel = characterViewModel, onAddCharacter = { navController.navigate("add_character") }, onEditCharacter = { character -> navController.navigate("edit_character/${character.id}") }, onChat = { character -> navController.navigate("chat/${character.id}") }, onBack = { navController.popBackStack() }) }

                composable("chat/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    ChatScreen(
                        viewModel = chatViewModel,
                        mainViewModel = mainViewModel,
                        userViewModel = userViewModel,
                        characterId = characterId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("voice_call/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    VoiceCallScreen(
                        characterId = characterId,
                        repository = repository,
                        mainViewModel = mainViewModel,
                        viewModel = voiceCallViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("edit_character/{characterId}", arguments = listOf(navArgument("characterId") { type = NavType.LongType })) { backStackEntry ->
                    val characterId = backStackEntry.arguments?.getLong("characterId") ?: 0L
                    val characterList by characterViewModel.allCharacters.collectAsState()
                    val character = characterList.find { it.id == characterId }
                    AddEditCharacterScreen(viewModel = characterViewModel, character = character, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() })
                }
                composable("add_character") { AddEditCharacterScreen(viewModel = characterViewModel, character = null, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() }) }
                composable("edit_provider/{providerId}", arguments = listOf(navArgument("providerId") { type = NavType.LongType })) { backStackEntry ->
                    val providerId = backStackEntry.arguments?.getLong("providerId") ?: 0L
                    val providerList by providerViewModel.allProviders.collectAsState()
                    val provider = providerList.find { it.id == providerId }
                    AddEditProviderScreen(viewModel = providerViewModel, provider = provider, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() })
                }
                composable("add_provider") { AddEditProviderScreen(viewModel = providerViewModel, provider = null, onSave = { navController.popBackStack() }, onBack = { navController.popBackStack() }) }
            }
        }
    }
}

@Composable
fun SideBarItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else Color.Transparent
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(containerColor)) {
            Icon(imageVector = icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(28.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = contentColor, modifier = Modifier.padding(top = 6.dp))
    }
}