package com.example.ALin.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.viewmodels.UserViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun LoginScreen(
    viewModel: UserViewModel,
    onNavigateToRegister: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.message.collectLatest {
            snackbarHostState.showSnackbar(it)
        }
    }

    // 渐变流动动画 - 多维度驱动，更加连贯自然
    val infiniteTransition = rememberInfiniteTransition(label = "loginBg")
    // 水平方向缓慢漂移
    val bgOffsetX by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 500f,
        animationSpec = infiniteRepeatable(tween(8000, easing = CubicBezierEasing(0.4f, 0.0f, 0.6f, 1.0f)), RepeatMode.Reverse),
        label = "bgOffsetX"
    )
    // 垂直方向独立漂移，速度不同产生自然感
    val bgOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 300f,
        animationSpec = infiniteRepeatable(tween(10000, easing = CubicBezierEasing(0.35f, 0.0f, 0.65f, 1.0f)), RepeatMode.Reverse),
        label = "bgOffsetY"
    )
    // 色相微调，让渐变色彩也缓慢变化
    val hueShift by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "hueShift"
    )

    // 三组渐变色交替融合
    val colorA = Color(0xFF667EEA)
    val colorB = Color(0xFF764BA2)
    val colorC = Color(0xFFF093FB)
    val colorD = Color(0xFF6B73FF)
    val gradientColors = listOf(
        lerp(colorA, colorD, hueShift),
        lerp(colorB, colorC, hueShift * 0.6f),
        lerp(colorC, colorA, hueShift * 0.4f)
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // 渐变背景
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(
                colors = gradientColors,
                start = Offset(bgOffsetX, bgOffsetY),
                end = Offset(bgOffsetX + 500f, bgOffsetY + 900f)
            )
        ))

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Logo
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("ALin", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)

                Spacer(modifier = Modifier.height(48.dp))

                // 表单卡片
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("欢迎回来", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(24.dp))

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("用户名") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = Color(0xFF667EEA)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF667EEA),
                                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                focusedContainerColor = Color(0xFFF8F9FF),
                                unfocusedContainerColor = Color(0xFFF8F9FF)
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("密码") },
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = Color(0xFF667EEA)) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null, tint = Color.Gray)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF667EEA),
                                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                focusedContainerColor = Color(0xFFF8F9FF),
                                unfocusedContainerColor = Color(0xFFF8F9FF)
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 忘记密码
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Text(
                                "忘记密码？",
                                fontSize = 13.sp,
                                color = Color(0xFF667EEA),
                                modifier = Modifier.clickable { /* TODO */ }
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // 登录按钮
                        val btnScale by animateFloatAsState(
                            targetValue = if (isLoading) 0.95f else 1f,
                            animationSpec = spring(dampingRatio = 0.5f), label = "btnScale"
                        )
                        Button(
                            onClick = { viewModel.login(username, password) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .scale(btnScale),
                            enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(0xFF667EEA), Color(0xFF764BA2))),
                                        RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("登 录", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 分隔线
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray.copy(alpha = 0.5f))
                            Text("  或  ", fontSize = 12.sp, color = Color.LightGray)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray.copy(alpha = 0.5f))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        TextButton(onClick = onNavigateToRegister) {
                            Text("没有账号？", color = Color.LightGray)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("立即注册", color = Color(0xFF667EEA), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(
    viewModel: UserViewModel,
    onBackToLogin: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.message.collectLatest {
            snackbarHostState.showSnackbar(it)
        }
    }

    // 注册页渐变动画 - 与登录页风格一致，但使用不同色系
    val infiniteTransition = rememberInfiniteTransition(label = "regBg")
    val bgOffsetX by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 500f,
        animationSpec = infiniteRepeatable(tween(8000, easing = CubicBezierEasing(0.4f, 0.0f, 0.6f, 1.0f)), RepeatMode.Reverse),
        label = "bgOffsetX"
    )
    val bgOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 300f,
        animationSpec = infiniteRepeatable(tween(10000, easing = CubicBezierEasing(0.35f, 0.0f, 0.65f, 1.0f)), RepeatMode.Reverse),
        label = "bgOffsetY"
    )
    val hueShift by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "hueShift"
    )

    val colorA = Color(0xFF764BA2)
    val colorB = Color(0xFF667EEA)
    val colorC = Color(0xFF50E3C2)
    val colorD = Color(0xFF43E8D8)
    val gradientColors = listOf(
        lerp(colorA, colorD, hueShift),
        lerp(colorB, colorC, hueShift * 0.6f),
        androidx.compose.ui.graphics.lerp(colorC, colorA, hueShift * 0.4f)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(
                colors = gradientColors,
                start = Offset(bgOffsetX, bgOffsetY),
                end = Offset(bgOffsetX + 500f, bgOffsetY + 900f)
            )
        ))

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.WorkspacePremium, null, tint = Color.White, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("ALin", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                Text("创建新账号", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)

                Spacer(modifier = Modifier.height(40.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("注册", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(24.dp))

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF764BA2),
                            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                            focusedContainerColor = Color(0xFFF8F5FF),
                            unfocusedContainerColor = Color(0xFFF8F5FF)
                        )
                        val fieldShape = RoundedCornerShape(16.dp)

                        OutlinedTextField(
                            value = username, onValueChange = { username = it },
                            label = { Text("用户名") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = Color(0xFF764BA2)) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            shape = fieldShape, colors = fieldColors
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = email, onValueChange = { email = it },
                            label = { Text("邮箱") },
                            leadingIcon = { Icon(Icons.Default.Email, null, tint = Color(0xFF764BA2)) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            shape = fieldShape, colors = fieldColors
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = password, onValueChange = { password = it },
                            label = { Text("密码") },
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = Color(0xFF764BA2)) },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            shape = fieldShape, colors = fieldColors
                        )
                        Spacer(modifier = Modifier.height(28.dp))

                        Button(
                            onClick = { viewModel.register(username, password, email) },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            enabled = !isLoading && username.isNotBlank() && password.isNotBlank() && email.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.horizontalGradient(listOf(Color(0xFF764BA2), Color(0xFF667EEA))),
                                    RoundedCornerShape(16.dp)
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("注 册", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = onBackToLogin) {
                            Text("已有账号？", color = Color.LightGray)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("返回登录", color = Color(0xFF764BA2), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
