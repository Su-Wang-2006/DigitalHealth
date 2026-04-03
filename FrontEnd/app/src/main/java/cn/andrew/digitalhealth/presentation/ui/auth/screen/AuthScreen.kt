package cn.andrew.digitalhealth.presentation.ui.auth.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.foundation.text.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.AuthViewModel

// 全局颜色样式定义
val primaryBlue = Color(0xFF5D8BF4)
val skyBlue = Color(0xFF3B7DFF)
val pureSkyBlue = SolidColor(Color(0xFF3B7DFF))
val HeadColor = listOf(Color(0xFFE3F2FD), Color.White)

// 登录界面布局函数
@Composable
fun LoginPage(onLoginSuccess: () -> Unit, onGoToRegister: () -> Unit) {
    val authViewModel: AuthViewModel = hiltViewModel()

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        HeadDecoration() //顶部装饰组件

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).offset(y = (-30).dp)) {
            Text(
                text = "账号/密码登录", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = Color.Black, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 30.dp)
            )

            AuthInputItem( // 账号输入栏
                onValueChange = { authViewModel.phone = it },
                text = authViewModel.phone, hint = "请输入手机号",
                icon = Icons.Default.PhoneIphone
            )

            Spacer(Modifier.height(16.dp))

            AuthInputItem( // 密码输入栏
                onValueChange = { authViewModel.password = it },
                text = authViewModel.password, hint = "请输入密码",
                icon = Icons.Default.Lock, isPassword = true
            )

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = {
                    authViewModel.performLogin {
                        onLoginSuccess()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = skyBlue),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text("登录", fontSize = 18.sp, color = Color.White)
            }

            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    text = "立即注册", color = Color.Gray, fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        // 关键步骤 1：创建一个交互源（必须手动传入）
                        interactionSource = remember { MutableInteractionSource() },
                        // 关键步骤 2：将视觉指示器（阴影/波纹）设为 null
                        indication = null
                    ) {
                        onGoToRegister()
                    }
                )

                Text(" | ", color = Color.LightGray, fontSize = 14.sp)

                Text(
                    text = "忘记密码", color = Color.Gray, fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        // 关键步骤 1：创建一个交互源（必须手动传入）
                        interactionSource = remember { MutableInteractionSource() },
                        // 关键步骤 2：将视觉指示器（阴影/波纹）设为 null
                        indication = null
                    ) {
                        onGoToRegister()
                    }
                )
            }
        }
    }
}

// 注册界面布局函数
@Composable
fun RegisterScreen(onRegisterSuccess: () -> Unit, onBack: () -> Unit) {
    val authViewModel: AuthViewModel = hiltViewModel()

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        HeadDecoration() //顶部装饰组件

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).offset(y = (-30).dp)) {
            Text(
                text = "注册账号", fontSize = 22.sp, color = Color.Black,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 30.dp)
            )

            AuthInputItem( // 账号输入栏
                onValueChange = { authViewModel.phone = it },
                text = authViewModel.phone, hint = "请输入手机号",
                icon = Icons.Default.PhoneIphone
            )

            Spacer(Modifier.height(16.dp))

            AuthInputItem( // 密码输入栏
                onValueChange = { authViewModel.password = it },
                text = authViewModel.password, hint = "请输入密码",
                icon = Icons.Default.Lock, isPassword = true
            )

            Spacer(Modifier.height(16.dp))

            AuthInputItem( // 密码确认栏
                onValueChange = { authViewModel.confirmPassword = it },
                text = authViewModel.confirmPassword, hint = "请再次输入密码",
                icon = Icons.Default.Shield, isPassword = true
            )

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = {
                    authViewModel.performRegister {
                        onRegisterSuccess()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = skyBlue),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text("同意并继续", fontSize = 18.sp, color = Color.White)
            }

            Spacer(Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("已有账号？", color = Color.Gray, fontSize = 14.sp)

                Text(
                    text = "前往登录", color = skyBlue, fontSize = 14.sp,
                    modifier = Modifier.clickable(
                        // 关键步骤 1：创建一个交互源（必须手动传入）
                        interactionSource = remember { MutableInteractionSource() },
                        // 关键步骤 2：将视觉指示器（阴影/波纹）设为 null
                        indication = null
                    ) {
                        onBack()
                    }
                )
            }
        }
    }
}

// 登录注册界面顶部装饰组件
@Composable
fun HeadDecoration() {
    Box(
        modifier = Modifier.fillMaxWidth().height(280.dp)
            .background(Brush.verticalGradient(HeadColor))
    ) {
        // Canvas 顶部装饰背景层
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = primaryBlue.copy(alpha = 0.08f), radius = 420f,
                center = Offset(size.width * 0.92f, size.height * 0.35f)
            )

            drawCircle(
                color = primaryBlue.copy(alpha = 0.12f), radius = 180f,
                center = Offset(size.width * 0.82f, size.height * 0.75f)
            )

            drawCircle(
                color = primaryBlue.copy(alpha = 0.05f), radius = 60f,
                center = Offset(size.width * 0.15f, size.height * 0.2f)
            )
        }

        // 顶部文字内容层
        Column(
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = 32.dp, top = 40.dp)
        ) {
            Text(
                text = "HELLO,", fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Black.copy(alpha = 0.8f)
            )

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "欢迎使用", fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black.copy(alpha = 0.8f)
                )

                Spacer(Modifier.width(8.dp))

                Surface(
                    color = Color(0xFF5D8BF4),
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "数康智汇", color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// 自定义输入框组件
@Composable
fun AuthInputItem(
    onValueChange: (String) -> Unit, // 回调函数 计算修改后的字符串
    text: String, hint: String, // text 指当前值，hint 指默认值
    icon: ImageVector, isPassword: Boolean = false,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        color = Color(0xFFF5F7FA),
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧图标
            Icon(icon, null,
                tint = Color.Gray, modifier = Modifier.size(20.dp))

            Spacer(Modifier.width(12.dp))

            // 右侧输入区域
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                // 当没有文字时显示提示词
                if (text.isEmpty()) { Text(hint, color = Color.LightGray, fontSize = 15.sp) }

                BasicTextField( // 文本输入组件
                    value = text, singleLine = true, onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(), cursorBrush = pureSkyBlue,
                    textStyle = TextStyle(fontSize = 15.sp, color = Color.Black),
                    visualTransformation = if (isPassword && !passwordVisible) // 密码隐藏逻辑
                        PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Phone
                    )
                )
            }

            if (isPassword) { // 密码隐藏开关
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible)
                            Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null, tint = Color.LightGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

